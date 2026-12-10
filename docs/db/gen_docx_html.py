#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
把《数据库设计文档.md》转成符合 workbuddy-docx 规范的 HTML（供 html-to-doc 转 .docx）。

设计要点：
  · 封面 + 目录 + 正文三个顶层 section，页码从正文起重排
  · CSS 变量集中在 :root，元素样式一律 var(--*)
  · md 的 ## / ### / #### 映射为 h1 / h2 / h3
  · 表格统一 thead + tbody，表头深绿底白字、隔行浅底
  · 图片转绝对路径，包在 <p> 内居中，带图注
  · 代码块用单列 table 承载（docx 无 <pre> 语义）
"""
import os
import re
import html as H

HERE = os.path.dirname(os.path.abspath(__file__))
DOCS = os.path.dirname(HERE)
MD = os.path.join(DOCS, "数据库设计文档.md")
OUT_DIR = os.path.join(DOCS, "..", "output", "db-design-20261118", "stage2")
OUT_DIR = os.path.abspath(OUT_DIR)

DOC_TITLE = "旅游攻略分享平台数据库设计文档"
DOC_SUBTITLE = "基于 Spring Boot + Vue 的旅游攻略分享平台"
DOC_META = "MySQL 26.10 · InnoDB · utf8mb4 · 19 张表 / 22 个物理外键"
DOC_DATE = "2026 年 11 月"


def inline(text):
    """行内格式：先转义，再处理 code / bold / 链接。"""
    # 保护行内代码
    codes = []

    def keep_code(m):
        codes.append(m.group(1))
        return f"\x00C{len(codes) - 1}\x00"

    text = re.sub(r"`([^`]+)`", keep_code, text)
    text = H.escape(text)
    text = re.sub(r"\*\*([^*]+)\*\*", r"<strong>\1</strong>", text)
    text = re.sub(r"\[([^\]]+)\]\(([^)]+)\)", r"\1（\2）", text)
    # 还原行内代码
    for i, c in enumerate(codes):
        text = text.replace(f"\x00C{i}\x00",
                            f'<span style="font-family:var(--ff-mono);color:var(--color-code)">{H.escape(c)}</span>')
    return text


def is_table_sep(line):
    return bool(re.match(r"^\|[\s:\-|]+\|$", line.strip()))


def parse_table(lines, i):
    """解析从 i 开始的表格，返回 (html, next_index)。"""
    header = [c.strip() for c in lines[i].strip().strip("|").split("|")]
    i += 1
    if i < len(lines) and is_table_sep(lines[i]):
        i += 1
    rows = []
    while i < len(lines) and lines[i].strip().startswith("|"):
        cells = [c.strip() for c in lines[i].strip().strip("|").split("|")]
        rows.append(cells)
        i += 1

    out = ['<table class="data-table">']
    out.append("<thead><tr>")
    for c in header:
        out.append(f'<th style="font-family:var(--ff-heading);font-size:var(--fs-table);'
                   f'font-weight:var(--fw-bold);color:var(--color-th-text);'
                   f'background:var(--color-th-bg);text-align:center;'
                   f'padding:var(--spacing-cell);border:0.5pt solid var(--color-th-border)">{inline(c)}</th>')
    out.append("</tr></thead><tbody>")
    for ri, r in enumerate(rows):
        bg = "var(--color-zebra)" if ri % 2 == 1 else "var(--color-white)"
        out.append("<tr>")
        for ci, c in enumerate(r):
            align = "left" if ci in (0, len(r) - 1) else "center"
            out.append(f'<td style="font-family:var(--ff-body);font-size:var(--fs-table);'
                       f'color:var(--color-text);background:{bg};text-align:{align};'
                       f'padding:var(--spacing-cell);border:0.5pt solid var(--color-border);'
                       f'word-break:break-all">{inline(c)}</td>')
        out.append("</tr>")
    out.append("</tbody></table>")
    return "\n".join(out), i


def parse_code(lines, i):
    """解析 ``` 代码块，用单列 table 承载。"""
    i += 1
    body = []
    while i < len(lines) and not lines[i].strip().startswith("```"):
        body.append(lines[i])
        i += 1
    i += 1  # 跳过结束 ```

    out = ['<table class="code-block"><tbody><tr><td style="background:var(--color-code-bg);'
           'border:0.5pt solid var(--color-border);padding:var(--spacing-code)">']
    for line in body:
        txt = H.escape(line) if line.strip() else "&nbsp;"
        out.append(f'<p style="font-family:var(--ff-mono);font-size:var(--fs-code);'
                   f'color:var(--color-code);text-align:left;text-indent:0;'
                   f'margin:0;line-height:var(--lh-code)">{txt}</p>')
    out.append("</td></tr></tbody></table>")
    return "\n".join(out), i


def img_width(path):
    name = os.path.basename(path)
    if name.startswith("er-global"):
        return 680
    return 560


def parse_image(line, fig_no):
    m = re.match(r"!\[([^\]]*)\]\(([^)]+)\)", line.strip())
    if not m:
        return None
    alt, src = m.group(1), m.group(2)
    abs_src = os.path.abspath(os.path.join(DOCS, src)).replace("\\", "/")
    w = img_width(abs_src)
    return (f'<figure>\n'
            f'<p style="text-align:center;text-indent:0;margin:var(--spacing-block) 0 4pt 0">'
            f'<img src="{abs_src}" alt="{H.escape(alt)}" width="{w}"/></p>\n'
            f'<figcaption><p style="font-family:var(--ff-heading);font-size:var(--fs-caption);'
            f'color:var(--color-muted);text-align:center;text-indent:0;margin:0">'
            f'图 {fig_no}  {H.escape(alt)}</p></figcaption>\n'
            f'</figure>')


def main():
    with open(MD, encoding="utf-8") as f:
        md = f.read()

    lines = md.splitlines()
    body_parts = []
    toc = []          # (level, id, text)
    h1 = h2 = h3 = 0
    fig_no = 0
    i = 0
    first_h1_done = False

    while i < len(lines):
        raw = lines[i]
        line = raw.rstrip()
        s = line.strip()

        # 空行
        if not s:
            i += 1
            continue

        # 水平线（忽略）
        if s == "---":
            i += 1
            continue

        # 代码块
        if s.startswith("```"):
            block, i = parse_code(lines, i)
            body_parts.append(block)
            continue

        # 图片
        if s.startswith("!["):
            fig_no += 1
            block = parse_image(s, fig_no)
            if block:
                body_parts.append(block)
            i += 1
            continue

        # 表格
        if s.startswith("|") and i + 1 < len(lines) and is_table_sep(lines[i + 1]):
            block, i = parse_table(lines, i)
            body_parts.append(block)
            continue

        # 标题
        m = re.match(r"^(#{1,4})\s+(.*)$", s)
        if m:
            level = len(m.group(1))
            text = m.group(2).strip()
            if level == 1:
                # 文档大标题：由封面承载，正文跳过
                i += 1
                continue
            if level == 2:
                h1 += 1
                h2 = 0
                h3 = 0
                sid = f"section-{h1}"
                toc.append((1, sid, text))
                style = (f'font-family:var(--ff-heading);font-size:var(--fs-h1);'
                         f'font-weight:var(--fw-bold);color:var(--color-primary);'
                         f'text-align:left;text-indent:0;'
                         f'margin:var(--spacing-section) 0 var(--spacing-h1-bottom) 0;'
                         f'padding-bottom:6pt;border-bottom:1.6pt solid var(--color-primary)')
                body_parts.append(f'<h1 id="{sid}" style="{style}">{inline(text)}</h1>')
            elif level == 3:
                h2 += 1
                h3 = 0
                sid = f"section-{h1}-{h2}"
                toc.append((2, sid, text))
                style = (f'font-family:var(--ff-heading);font-size:var(--fs-h2);'
                         f'font-weight:var(--fw-bold);color:var(--color-text);'
                         f'text-align:left;text-indent:0;'
                         f'margin:var(--spacing-h2-top) 0 var(--spacing-h2-bottom) 0')
                body_parts.append(f'<h2 id="{sid}" style="{style}">{inline(text)}</h2>')
            else:
                h3 += 1
                sid = f"section-{h1}-{h2}-{h3}"
                style = (f'font-family:var(--ff-heading);font-size:var(--fs-h3);'
                         f'font-weight:var(--fw-bold);color:var(--color-h3);'
                         f'text-align:left;text-indent:0;'
                         f'margin:var(--spacing-h3-top) 0 var(--spacing-h3-bottom) 0')
                body_parts.append(f'<h3 id="{sid}" style="{style}">{inline(text)}</h3>')
            i += 1
            continue

        # 引用块
        if s.startswith(">"):
            quote = s.lstrip(">").strip()
            style = (f'font-family:var(--ff-body);font-size:var(--fs-body);color:var(--color-text);'
                     f'text-align:justify;text-indent:0;background:var(--color-callout-bg);'
                     f'border-left:3pt solid var(--color-primary);padding:6pt 10pt;'
                     f'margin:var(--spacing-block) 0;line-height:var(--lh-body)')
            body_parts.append(f'<p style="{style}">&nbsp;&nbsp;{inline(quote)}</p>')
            i += 1
            continue

        # 无序列表
        if re.match(r"^[-*]\s+", s):
            items = []
            while i < len(lines):
                if lines[i].strip() == "":
                    # 列表项之间允许空行（Markdown 的 loose list）：
                    # 若空行之后仍是同类列表项，则视为同一列表继续，否则结束
                    j = i
                    while j < len(lines) and lines[j].strip() == "":
                        j += 1
                    if j < len(lines) and re.match(r"^[-*]\s+", lines[j].strip()):
                        i = j
                        continue
                    break
                if not re.match(r"^[-*]\s+", lines[i].strip()):
                    break
                items.append(re.sub(r"^[-*]\s+", "", lines[i].strip()))
                i += 1
            out = ['<ul style="margin:var(--spacing-block) 0;padding-left:2em">']
            for it in items:
                out.append(f'<li style="font-family:var(--ff-body);font-size:var(--fs-body);'
                           f'color:var(--color-text);text-align:justify;text-indent:0;'
                           f'margin:0 0 4pt 0;line-height:var(--lh-body)">{inline(it)}</li>')
            out.append("</ul>")
            body_parts.append("\n".join(out))
            continue

        # 有序列表
        if re.match(r"^\d+\.\s+", s):
            items = []
            while i < len(lines):
                if lines[i].strip() == "":
                    # 同上：空行后若仍是有序列表项，则合并为一个列表，避免编号重新从 1 开始
                    j = i
                    while j < len(lines) and lines[j].strip() == "":
                        j += 1
                    if j < len(lines) and re.match(r"^\d+\.\s+", lines[j].strip()):
                        i = j
                        continue
                    break
                if not re.match(r"^\d+\.\s+", lines[i].strip()):
                    break
                items.append(re.sub(r"^\d+\.\s+", "", lines[i].strip()))
                i += 1
            out = ['<ol style="margin:var(--spacing-block) 0;padding-left:2em">']
            for it in items:
                out.append(f'<li style="font-family:var(--ff-body);font-size:var(--fs-body);'
                           f'color:var(--color-text);text-align:justify;text-indent:0;'
                           f'margin:0 0 4pt 0;line-height:var(--lh-body)">{inline(it)}</li>')
            out.append("</ol>")
            body_parts.append("\n".join(out))
            continue

        # 普通段落
        style = (f'font-family:var(--ff-body);font-size:var(--fs-body);color:var(--color-text);'
                 f'text-align:justify;text-indent:2em;margin:var(--spacing-paragraph) 0;'
                 f'line-height:var(--lh-body)')
        body_parts.append(f'<p style="{style}">{inline(s)}</p>')
        i += 1

    # ---------- 目录 ----------
    toc_items = []
    for lv, sid, text in toc:
        if lv == 1:
            toc_items.append([sid, text, []])
        else:
            if not toc_items:
                toc_items.append(["", "", []])
            toc_items[-1][2].append((sid, text))

    toc_html = ['<nav class="doc-toc" aria-label="文档目录">',
                '<p class="toc-title" style="font-family:var(--ff-heading);'
                'font-size:var(--fs-toc-title);font-weight:var(--fw-bold);'
                'color:var(--color-primary);text-align:center;text-indent:0;'
                'margin:0 0 var(--spacing-block) 0">目　录</p>',
                '<ol class="toc-list">']
    for sid, text, subs in toc_items:
        if not sid:
            continue
        toc_html.append(f'<li style="font-family:var(--ff-body);font-size:var(--fs-toc);'
                        f'color:var(--color-text);margin:2.4pt 0;text-indent:0;line-height:1.35">'
                        f'<a href="#{sid}" style="color:var(--color-text);font-weight:var(--fw-bold)">'
                        f'{H.escape(text)}</a>')
        if subs:
            toc_html.append('<ol style="margin:1.2pt 0 1.2pt 1.6em;padding-left:0">')
            for ssid, stext in subs:
                toc_html.append(f'<li style="font-family:var(--ff-body);font-size:var(--fs-toc-sub);'
                                f'color:var(--color-muted);margin:0.8pt 0;text-indent:0;line-height:1.25">'
                                f'<a href="#{ssid}" style="color:var(--color-muted)">'
                                f'{H.escape(stext)}</a></li>')
            toc_html.append("</ol>")
        toc_html.append("</li>")
    toc_html.append("</ol></nav>")

    # ---------- 封面 ----------
    cover = f'''<section role="cover">
<p style="text-align:center;text-indent:0;margin:150pt 0 0 0;font-family:var(--ff-heading);font-size:var(--fs-cover-kicker);color:var(--color-muted);letter-spacing:4pt">毕 业 设 计</p>
<p style="text-align:center;text-indent:0;margin:26pt 0 0 0;font-family:var(--ff-heading);font-size:var(--fs-cover-title);font-weight:var(--fw-bold);color:var(--color-primary);line-height:1.35">旅游攻略分享平台</p>
<p style="text-align:center;text-indent:0;margin:10pt 0 0 0;font-family:var(--ff-heading);font-size:var(--fs-cover-sub);font-weight:var(--fw-bold);color:var(--color-text)">数据库设计文档</p>
<p style="text-align:center;text-indent:0;margin:120pt 0 0 0;font-family:var(--ff-body);font-size:var(--fs-cover-meta);color:var(--color-muted)">{DOC_META}</p>
<p style="text-align:center;text-indent:0;margin:8pt 0 0 0;font-family:var(--ff-body);font-size:var(--fs-cover-meta);color:var(--color-muted)">{DOC_SUBTITLE}</p>
<p style="text-align:center;text-indent:0;margin:60pt 0 0 0;font-family:var(--ff-body);font-size:var(--fs-cover-meta);color:var(--color-text)">{DOC_DATE}</p>
</section>'''

    css = '''
:root {
  --ff-heading: "Microsoft YaHei";
  --ff-body: "SimSun";
  --ff-mono: "Consolas";
  --fs-body: 12pt;
  --fs-h1: 17pt;
  --fs-h2: 14pt;
  --fs-h3: 12.5pt;
  --fs-table: 9.5pt;
  --fs-code: 9pt;
  --fs-caption: 10pt;
  --fs-toc-title: 18pt;
  --fs-toc: 11pt;
  --fs-toc-sub: 9.8pt;
  --fs-cover-kicker: 14pt;
  --fs-cover-title: 30pt;
  --fs-cover-sub: 20pt;
  --fs-cover-meta: 11pt;
  --lh-body: 1.75;
  --lh-code: 1.45;
  --fw-bold: 700;
  --color-primary: #226B52;
  --color-text: #1B2A3A;
  --color-muted: #5D6D7E;
  --color-h3: #2C4A3C;
  --color-border: #CBD8D2;
  --color-th-bg: #226B52;
  --color-th-text: #FFFFFF;
  --color-th-border: #1B5540;
  --color-zebra: #F4F8F6;
  --color-white: #FFFFFF;
  --color-code: #34495E;
  --color-code-bg: #F5F7F9;
  --color-callout-bg: #EDF4F0;
  --spacing-paragraph: 0.55em;
  --spacing-section: 20pt;
  --spacing-h1-bottom: 10pt;
  --spacing-h2-top: 14pt;
  --spacing-h2-bottom: 6pt;
  --spacing-h3-top: 10pt;
  --spacing-h3-bottom: 4pt;
  --spacing-block: 10pt;
  --spacing-cell: 3.5pt 5pt;
  --spacing-code: 8pt 10pt;
  --page-content-width: 16cm;
  --margin-page: 2.4cm 2cm;
}
@page {
  margin: var(--margin-page);
  @bottom-center { content: counter(page); }
}
@page cover {
  @bottom-center { content: none; }
}
section[role="cover"] { page: cover; }
body {
  max-width: var(--page-content-width);
  margin: 0 auto;
  font-family: var(--ff-body);
  color: var(--color-text);
}
.toc-list, .toc-list ol, .toc-list ul { list-style: none; padding-left: 0; }
a { text-decoration: none; }
table { border-collapse: collapse; width: 100%; margin: var(--spacing-block) 0; }
'''

    html_doc = f'''<!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="utf-8">
<title>{DOC_TITLE}</title>
<meta name="docx-page-size" content="A4">
<style>{css}</style>
</head>
<body>
{cover}
<section role="cover">
{chr(10).join(toc_html)}
</section>
<section role="body" data-page-restart="1">
{chr(10).join(body_parts)}
</section>
</body>
</html>'''

    os.makedirs(OUT_DIR, exist_ok=True)
    out = os.path.join(OUT_DIR, "formatted-数据库设计文档.html")
    with open(out, "w", encoding="utf-8") as f:
        f.write(html_doc)

    print("已生成:", out)
    print("章节数:", len(toc), "| 图片:", fig_no, "| HTML 字符数:", len(html_doc))


if __name__ == "__main__":
    main()
