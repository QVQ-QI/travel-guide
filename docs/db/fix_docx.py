#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
docx 版面后处理：
  · 统一页边距（A4，上下 2.2cm / 左右 2cm，版心 17cm）
  · 表格总宽限制在版心内，避免右侧被裁
  · 图片按最大宽高等比缩放，避免超出版心或跨页
"""
import sys
from docx import Document
from docx.shared import Cm
from docx.oxml.ns import qn
from docx.oxml import OxmlElement

MAX_TABLE_W = Cm(16.6)
MAX_IMG_W = Cm(15.8)
MAX_IMG_H = Cm(16.5)


def main(path):
    doc = Document(path)

    # ---- 页面 ----
    for sec in doc.sections:
        sec.top_margin = Cm(2.2)
        sec.bottom_margin = Cm(2.2)
        sec.left_margin = Cm(2.0)
        sec.right_margin = Cm(2.0)
        sec.header_distance = Cm(1.2)
        sec.footer_distance = Cm(1.2)

    # ---- 表格 ----
    fixed_tables = 0
    for t in doc.tables:
        try:
            widths = [c.width for c in t.rows[0].cells]
            total = sum(w for w in widths if w)
            if not total:
                continue
            # 留 0.5mm 容差：缩放取整会让总宽落在 16.6cm 上下 0.01cm，
            # 没有容差时重复执行会把表格越缩越小
            if total - MAX_TABLE_W > Cm(0.05):
                ratio = MAX_TABLE_W / total
                for row in t.rows:
                    seen = set()
                    for c in row.cells:
                        # 合并单元格会重复返回同一个 _tc，跳过重复处理
                        key = id(c._tc)
                        if key in seen or not c.width:
                            continue
                        seen.add(key)
                        c.width = int(c.width * ratio)
                # 同步 tblW，否则 Word 会按旧的表格宽度渲染
                tblPr = t._tbl.tblPr
                tblW = tblPr.find(qn("w:tblW"))
                if tblW is None:
                    tblW = OxmlElement("w:tblW")
                    tblPr.append(tblW)
                tblW.set(qn("w:type"), "dxa")
                tblW.set(qn("w:w"), str(int(MAX_TABLE_W.twips if hasattr(MAX_TABLE_W, "twips") else MAX_TABLE_W / 635)))
                fixed_tables += 1
        except Exception as e:
            print(f"  跳过表格：{e}", file=sys.stderr)

    # ---- 图片 ----
    fixed_imgs = 0
    for s in doc.inline_shapes:
        w, h = s.width, s.height
        ratio = 1.0
        if h > MAX_IMG_H:
            ratio = min(ratio, MAX_IMG_H / h)
        if w > MAX_IMG_W:
            ratio = min(ratio, MAX_IMG_W / w)
        if ratio < 1.0:
            s.width = int(w * ratio)
            s.height = int(h * ratio)
            fixed_imgs += 1

    polish_pagination(doc)
    toc_lines = compress_toc(doc)
    long_tables = compact_long_tables(doc)
    apx = break_before_appendix(doc)

    doc.save(path)
    print(f"页边距已统一 | 调整表格 {fixed_tables} 个 | 缩放图片 {fixed_imgs} 张 | "
          f"目录条目 {toc_lines} 条 | 紧凑长表 {long_tables} 个 | 附录另起页 {apx} 处")
    print(f"版心宽度：{doc.sections[0].page_width.cm - 4:.2f} cm")


def _is_pseudo_heading(p):
    """识别"伪标题"：通篇加粗的短段落，如「（3）内容域」。

    这类段落由 Markdown 的 **加粗行** 转来，样式仍是正文，Word 不会当作标题，
    排版时容易孤立在页尾。按内容特征把它们当成标题处理。
    """
    text = p.text.strip()
    if not text or len(text) > 30:
        return False
    runs = [r for r in p.runs if r.text.strip()]
    return bool(runs) and all(r.bold for r in runs)


def _has_image(p):
    return bool(p._p.findall(".//" + qn("w:drawing")))


def _has_toc_ref(p):
    """段落里是否带 PAGEREF 域（目录条目的标志）。"""
    return "PAGEREF" in p._p.xml


def break_before_appendix(doc):
    """附录另起一页。

    附录 A 是一张 50 行的索引长表，若紧接正文末尾开始，往往会跨页并在次页
    只剩十来行，形成大片留白的"残页"。附录本就是独立成篇的参考资料，
    单起一页后表格可以完整落在一页内。
    """
    from docx.shared import Pt

    n = 0
    for p in doc.paragraphs:
        st = p.style.name if p.style is not None else ""
        if st.startswith("Heading") and p.text.strip().startswith("附录"):
            p.paragraph_format.page_break_before = True
            n += 1
    return n


def compact_long_tables(doc):
    """长表（≥30 行）改为紧凑排版。

    附录 A 的索引清单有 50 行，默认字号与单元格内边距会让最后几行溢到下一页，
    形成大片留白的"残页"。转换器给每个单元格都写了 tcMar（上下各 3.5pt），
    只改表格级 tblCellMar 不生效，必须逐格清掉，整表才能收进一页。
    """
    from docx.shared import Pt

    n = 0
    for t in doc.tables:
        if len(t.rows) < 30:
            continue
        for row in t.rows:
            for cell in row.cells:
                tcPr = cell._tc.tcPr
                if tcPr is not None:
                    tcMar = tcPr.find(qn("w:tcMar"))
                    if tcMar is not None:
                        for side in ("top", "bottom"):
                            el = tcMar.find(qn("w:" + side))
                            if el is None:
                                el = OxmlElement("w:" + side)
                                tcMar.append(el)
                            el.set(qn("w:w"), "0")
                            el.set(qn("w:type"), "dxa")
                for p in cell.paragraphs:
                    p.paragraph_format.space_before = Pt(0)
                    p.paragraph_format.space_after = Pt(0)
                    p.paragraph_format.line_spacing = Pt(10.5)
                    for r in p.runs:
                        r.font.size = Pt(8.5)
        n += 1
    return n


def compress_toc(doc):
    """压缩目录行距，保证 32 条目录收在一页内。

    HTML 里的 line-height / margin 经转换后不一定生效，目录容易溢到第二页，
    而续页往往只剩五六条，观感很差。这里直接对带 PAGEREF 域的段落设定行距。
    """
    from docx.shared import Pt

    n = 0
    for p in doc.paragraphs:
        if not _has_toc_ref(p):
            continue
        # 章条目的文字 run 是加粗的，节条目不是；域代码 run（fldChar/instrText）没有文字，跳过
        text_runs = [r for r in p.runs if r.text.strip()]
        bold = bool(text_runs) and all(r.bold for r in text_runs)
        pf = p.paragraph_format
        pf.space_before = Pt(0)
        pf.space_after = Pt(0)
        # 章条目 21pt、节条目 16pt，均为固定行距，避免继承正文 1.75 倍行高
        # 数值按"32 条目录铺满约八成版面"校准，同时留出溢页余量
        pf.line_spacing = Pt(21) if bold else Pt(16)
        if not bold:
            for r in text_runs:
                r.font.size = Pt(10)
        n += 1

    # 目录标题与条目之间留一点空隙，但不要太大
    for p in doc.paragraphs:
        if p.text.strip().replace("\u3000", "").strip() == "目录":
            p.paragraph_format.space_after = Pt(10)
            p.paragraph_format.space_before = Pt(0)
            break
    return n


def polish_pagination(doc):
    """分页优化：标题不与正文分离、表格跨页重复表头且行不断裂。"""
    keep = 0
    for p in doc.paragraphs:
        st = p.style.name if p.style is not None else ""
        if st.startswith("Heading") or _is_pseudo_heading(p) or _has_image(p):
            p.paragraph_format.keep_with_next = True
            keep += 1

    header_rows = 0
    for t in doc.tables:
        # 首行作为标题行，跨页时重复
        tr = t.rows[0]._tr
        trPr = tr.get_or_add_trPr()
        if trPr.find(qn("w:tblHeader")) is None:
            el = OxmlElement("w:tblHeader")
            el.set(qn("w:val"), "true")
            trPr.append(el)
            header_rows += 1
        # 表头与第一行数据保持同页，避免页尾只剩一条空表头
        for cell in t.rows[0].cells:
            for p in cell.paragraphs:
                p.paragraph_format.keep_with_next = True
        # 所有行不允许跨页断裂
        for row in t.rows:
            rp = row._tr.get_or_add_trPr()
            if rp.find(qn("w:cantSplit")) is None:
                rp.append(OxmlElement("w:cantSplit"))
    print(f"标题保持与下段同页 {keep} 个 | 表格重复表头 {header_rows} 个")


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else r"D:\travel-guide\docs\数据库设计文档.docx")
