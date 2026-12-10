#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""把自动生成的表结构 / 键清单素材合并进《数据库设计文档.md》。"""
import os
import re

HERE = os.path.dirname(os.path.abspath(__file__))
DOCS = os.path.dirname(HERE)


def read(p):
    with open(p, encoding="utf-8") as f:
        return f.read()


def main():
    doc = read(os.path.join(DOCS, "数据库设计文档.template.md"))
    tables = read(os.path.join(HERE, "schema-tables.md"))
    keys = read(os.path.join(HERE, "schema-keys.md"))

    # 表结构：去掉一级标题；19 张表的"表 N"标题降为三级，避免被当成章级标题进目录
    tables_body = tables.replace("# 表结构明细\n", "", 1).strip()
    tables_body = re.sub(r"^## 表 ", "#### 表 ", tables_body, flags=re.M)

    # 键清单拆成"外键"和"索引"两段
    if "# 索引清单" in keys:
        fk_part, idx_part = keys.split("# 索引清单", 1)
    else:
        fk_part, idx_part = keys, ""
    fk_body = fk_part.replace("# 外键清单", "", 1).strip()
    idx_body = idx_part.strip()

    doc = doc.replace("{{TABLES}}", tables_body)
    doc = doc.replace("{{KEYS}}", fk_body)

    if idx_body:
        # 索引清单末尾的"合计 N 个索引"原本是表后的一句总结，容易单独溢出成孤立页
        # （表格刚好填满一页时，这句话就落到下一页且该页只有一行）。
        # 改为放在附录开头作为导语，表格即为附录的结尾，版面自然收口。
        lead = ""
        m = re.search(r"合计\s*\*{0,2}(\d+)\*{0,2}\s*个索引[^\n]*", idx_body)
        if m:
            lead = f"全库共 **{m.group(1)}** 个索引（含主键），按表名排序列出如下。\n\n"
            idx_body = (idx_body[: m.start()] + idx_body[m.end():]).strip()
        doc = doc.rstrip() + "\n\n---\n\n## 附录 A 索引清单\n\n" + lead + idx_body + "\n"

    out = os.path.join(DOCS, "数据库设计文档.md")
    with open(out, "w", encoding="utf-8") as f:
        f.write(doc)

    print("已合并：", out)
    print("字符数：", len(doc))
    print("剩余占位符：", doc.count("{{"))


if __name__ == "__main__":
    main()
