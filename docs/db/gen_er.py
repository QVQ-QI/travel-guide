#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
旅游攻略分享平台 - E-R 图生成器
不依赖第三方绘图库，直接输出 SVG（矢量，可无损放大，适合放进毕业论文）。

用法：
    python gen_er.py            # 生成全局 ER 图 + 4 张分域图
输出目录：docs/db/
"""

import os

# ----------------------------------------------------------------------------
# 主题（与项目设计系统一致）
# ----------------------------------------------------------------------------
DOMAIN = {
    "user":    {"name": "用户权限域", "main": "#2F5FD0", "soft": "#EDF2FE"},
    "content": {"name": "内容域",     "main": "#D9612F", "soft": "#FDF0EA"},
    "resource":{"name": "资源域",     "main": "#226B52", "soft": "#EAF4EF"},
    "trade":   {"name": "交易域",     "main": "#6D4AC4", "soft": "#F1ECFB"},
}

FONT = "Microsoft YaHei, PingFang SC, Source Han Sans SC, sans-serif"
MONO = "Consolas, Cascadia Mono, monospace"
SYM = "#2E3D4E"        # 关系符号（1 / 鸦爪）颜色，用深色与卡片边框区分

CARD_W = 300
HEAD_H = 46
ROW_H = 24
PAD_BOTTOM = 12
COL_GAP = 104
BUS_TOP = 34          # 顶部总线上边界
BUS_ROW = 15          # 总线每条线间距


class Field:
    def __init__(self, name, ftype, key=None, ref=None, note=None):
        self.name = name
        self.ftype = ftype
        self.key = key       # PK / FK / UK / None
        self.ref = ref       # 外键目标 "user.id"
        self.note = note     # 特殊说明，如 "多态"、"0=根"


class Entity:
    def __init__(self, table, cname, domain, fields, col, row, desc=None):
        self.table = table
        self.cname = cname
        self.domain = domain
        self.fields = fields
        self.col = col
        self.row = row
        self.desc = desc
        self.x = 0
        self.y = 0

    @property
    def h(self):
        return HEAD_H + len(self.fields) * ROW_H + PAD_BOTTOM

    @property
    def cx(self):
        return self.x + CARD_W / 2


# ----------------------------------------------------------------------------
# 19 张表的字段定义（只列主键、外键与关键业务字段，完整结构见设计文档）
# ----------------------------------------------------------------------------
def build_entities():
    E = []

    # ===== 列 0：用户权限域 =====
    E.append(Entity("user", "用户", "user", [
        Field("id", "BIGINT", "PK"),
        Field("username", "VARCHAR(50)", "UK"),
        Field("password", "VARCHAR(128)"),
        Field("nickname", "VARCHAR(50)"),
        Field("phone", "VARCHAR(20)", "UK"),
        Field("status", "TINYINT"),
        Field("last_login_time", "DATETIME"),
    ], 0, 0))

    E.append(Entity("role", "角色", "user", [
        Field("id", "BIGINT", "PK"),
        Field("role_name", "VARCHAR(50)"),
        Field("role_code", "VARCHAR(30)", "UK"),
        Field("status", "TINYINT"),
    ], 0, 1))

    E.append(Entity("user_role", "用户角色关联", "user", [
        Field("id", "BIGINT", "PK"),
        Field("user_id", "BIGINT", "FK", "user.id"),
        Field("role_id", "BIGINT", "FK", "role.id"),
    ], 0, 2))

    # ===== 列 1：资源域 =====
    E.append(Entity("destination", "目的地", "resource", [
        Field("id", "BIGINT", "PK"),
        Field("name", "VARCHAR(50)"),
        Field("province", "VARCHAR(30)"),
        Field("city", "VARCHAR(30)"),
        Field("hot_level", "INT"),
    ], 1, 0))

    E.append(Entity("scenic_spot", "景点", "resource", [
        Field("id", "BIGINT", "PK"),
        Field("destination_id", "BIGINT", "FK", "destination.id"),
        Field("name", "VARCHAR(50)"),
        Field("address", "VARCHAR(200)"),
        Field("ticket_price", "DECIMAL(10,2)"),
        Field("rating", "DECIMAL(3,1)"),
    ], 1, 1))

    E.append(Entity("spot_image", "景点图片", "resource", [
        Field("id", "BIGINT", "PK"),
        Field("spot_id", "BIGINT", "FK", "scenic_spot.id"),
        Field("image_url", "VARCHAR(255)"),
    ], 1, 2))

    E.append(Entity("product", "票种产品", "resource", [
        Field("id", "BIGINT", "PK"),
        Field("spot_id", "BIGINT", "FK", "scenic_spot.id"),
        Field("name", "VARCHAR(100)"),
        Field("price", "DECIMAL(10,2)"),
        Field("stock", "INT"),
        Field("sales", "INT"),
    ], 1, 3))

    # ===== 列 2：内容域（攻略主体） =====
    E.append(Entity("category", "攻略分类", "content", [
        Field("id", "BIGINT", "PK"),
        Field("category_name", "VARCHAR(50)"),
        Field("parent_id", "BIGINT", None, None, "0=根"),
    ], 2, 0))

    E.append(Entity("tag", "标签", "content", [
        Field("id", "BIGINT", "PK"),
        Field("tag_name", "VARCHAR(50)", "UK"),
    ], 2, 1))

    E.append(Entity("guide", "旅游攻略", "content", [
        Field("id", "BIGINT", "PK"),
        Field("user_id", "BIGINT", "FK", "user.id"),
        Field("category_id", "BIGINT", "FK", "category.id"),
        Field("destination_id", "BIGINT", "FK", "destination.id"),
        Field("title", "VARCHAR(120)"),
        Field("status", "TINYINT"),
        Field("view_count", "INT"),
        Field("audit_by", "BIGINT", "FK", "user.id"),
    ], 2, 2))

    E.append(Entity("guide_image", "攻略图片", "content", [
        Field("id", "BIGINT", "PK"),
        Field("guide_id", "BIGINT", "FK", "guide.id"),
        Field("image_url", "VARCHAR(255)"),
    ], 2, 3))

    E.append(Entity("guide_tag", "攻略标签关联", "content", [
        Field("id", "BIGINT", "PK"),
        Field("guide_id", "BIGINT", "FK", "guide.id"),
        Field("tag_id", "BIGINT", "FK", "tag.id"),
    ], 2, 4))

    # ===== 列 3：内容域（互动） =====
    E.append(Entity("comment", "评论", "content", [
        Field("id", "BIGINT", "PK"),
        Field("guide_id", "BIGINT", "FK", "guide.id"),
        Field("user_id", "BIGINT", "FK", "user.id"),
        Field("parent_id", "BIGINT", None, None, "0=顶级"),
        Field("content", "VARCHAR(500)"),
    ], 3, 0))

    E.append(Entity("like_record", "点赞记录", "content", [
        Field("id", "BIGINT", "PK"),
        Field("user_id", "BIGINT", "FK", "user.id"),
        Field("target_type", "TINYINT", None, None, "多态"),
        Field("target_id", "BIGINT", None, None, "多态"),
    ], 3, 1))

    E.append(Entity("collect_record", "收藏记录", "content", [
        Field("id", "BIGINT", "PK"),
        Field("user_id", "BIGINT", "FK", "user.id"),
        Field("target_type", "TINYINT", None, None, "多态"),
        Field("target_id", "BIGINT", None, None, "多态"),
    ], 3, 2))

    # ===== 列 4：交易域 =====
    E.append(Entity("cart_item", "购物车", "trade", [
        Field("id", "BIGINT", "PK"),
        Field("user_id", "BIGINT", "FK", "user.id"),
        Field("product_id", "BIGINT", "FK", "product.id"),
        Field("quantity", "INT"),
    ], 4, 0))

    E.append(Entity("orders", "订单", "trade", [
        Field("id", "BIGINT", "PK"),
        Field("order_no", "VARCHAR(32)", "UK"),
        Field("user_id", "BIGINT", "FK", "user.id"),
        Field("total_amount", "DECIMAL(12,2)"),
        Field("status", "TINYINT"),
    ], 4, 1))

    E.append(Entity("order_item", "订单明细", "trade", [
        Field("id", "BIGINT", "PK"),
        Field("order_id", "BIGINT", "FK", "orders.id"),
        Field("product_id", "BIGINT", "FK", "product.id"),
        Field("product_name", "VARCHAR(100)"),
        Field("price", "DECIMAL(10,2)"),
        Field("quantity", "INT"),
    ], 4, 2))

    E.append(Entity("payment", "支付记录", "trade", [
        Field("id", "BIGINT", "PK"),
        Field("order_id", "BIGINT", "FK", "orders.id", "UK，幂等"),
        Field("pay_no", "VARCHAR(32)", "UK"),
        Field("amount", "DECIMAL(12,2)"),
        Field("status", "TINYINT"),
    ], 4, 3))

    return E


# ----------------------------------------------------------------------------
# 关系：跨 2 列以上走顶部总线；同列/相邻列就近连接
# ----------------------------------------------------------------------------
RELATIONS = [
    # (子表, 子列, 父表, 父列, 关系说明, 是否付费关系核心)
    ("user_role", "user_id", "user", "id", "N:1"),
    ("user_role", "role_id", "role", "id", "N:1"),
    ("guide", "user_id", "user", "id", "N:1"),
    ("guide", "category_id", "category", "id", "N:1"),
    ("guide", "destination_id", "destination", "id", "N:1"),
    ("guide", "audit_by", "user", "id", "N:1"),
    ("guide_image", "guide_id", "guide", "id", "N:1"),
    ("guide_tag", "guide_id", "guide", "id", "N:1"),
    ("guide_tag", "tag_id", "tag", "id", "N:1"),
    ("comment", "guide_id", "guide", "id", "N:1"),
    ("comment", "user_id", "user", "id", "N:1"),
    ("like_record", "user_id", "user", "id", "N:1"),
    ("collect_record", "user_id", "user", "id", "N:1"),
    ("scenic_spot", "destination_id", "destination", "id", "N:1"),
    ("spot_image", "spot_id", "scenic_spot", "id", "N:1"),
    ("product", "spot_id", "scenic_spot", "id", "N:1"),
    ("cart_item", "user_id", "user", "id", "N:1"),
    ("cart_item", "product_id", "product", "id", "N:1"),
    ("orders", "user_id", "user", "id", "N:1"),
    ("order_item", "order_id", "orders", "id", "N:1"),
    ("order_item", "product_id", "product", "id", "N:1"),
    ("payment", "order_id", "orders", "id", "1:1"),
]


def layout(entities):
    """按列排布，计算每张卡的绝对坐标。"""
    max_col = max(e.col for e in entities)
    col_top = {}
    for e in entities:
        start = col_top.get(e.col, 0)
        e.y = start
        col_top[e.col] = start + e.h + 34
    for e in entities:
        e.x = e.col * (CARD_W + COL_GAP)

    width = max_col * (CARD_W + COL_GAP) + CARD_W
    height = max(e.y + e.h for e in entities)
    return width, height


def esc(s):
    return (s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
             .replace('"', "&quot;"))


def render_card(e):
    d = DOMAIN[e.domain]
    out = []
    out.append(f'<g class="entity">')
    # 阴影 + 卡片
    out.append(f'<rect x="{e.x}" y="{e.y}" width="{CARD_W}" height="{e.h}" rx="7" '
               f'fill="#FFFFFF" stroke="{d["main"]}" stroke-width="1.6" '
               f'filter="url(#shadow)"/>')
    # 标题栏（顶部圆角用 clipPath 处理）
    cid = f"clip_{e.table}"
    out.append(f'<clipPath id="{cid}"><rect x="{e.x}" y="{e.y}" width="{CARD_W}" '
               f'height="{HEAD_H}" rx="7"/></clipPath>')
    out.append(f'<rect x="{e.x}" y="{e.y}" width="{CARD_W}" height="{HEAD_H}" '
               f'fill="{d["main"]}" clip-path="url(#{cid})"/>')
    out.append(f'<text x="{e.x + 12}" y="{e.y + 20}" fill="#FFFFFF" font-size="13.5" '
               f'font-weight="600" font-family="{FONT}">{esc(e.cname)}</text>')
    out.append(f'<text x="{e.x + 12}" y="{e.y + 36}" fill="#FFFFFF" opacity="0.82" '
               f'font-size="10.5" font-family="{MONO}">{e.table}</text>')

    # 字段
    for i, f in enumerate(e.fields):
        y = e.y + HEAD_H + i * ROW_H
        if i % 2 == 0:
            out.append(f'<rect x="{e.x + 1}" y="{y}" width="{CARD_W - 2}" height="{ROW_H}" '
                       f'fill="{d["soft"]}" opacity="0.55"/>')
        # KEY 徽章
        if f.key:
            color = {"PK": "#B8860B", "FK": "#2F5FD0", "UK": "#7A5AA8"}[f.key]
            bg = {"PK": "#FFF4D6", "FK": "#E6EEFF", "UK": "#F0EAFB"}[f.key]
            out.append(f'<rect x="{e.x + 8}" y="{y + 4}" width="20" height="15" rx="3" '
                       f'fill="{bg}" stroke="{color}" stroke-width="0.7"/>')
            out.append(f'<text x="{e.x + 18}" y="{y + 15}" fill="{color}" font-size="8.5" '
                       f'font-weight="700" text-anchor="middle" font-family="{MONO}">{f.key}</text>')
        else:
            out.append(f'<circle cx="{e.x + 18}" cy="{y + 12}" r="2.2" fill="#C9D3E0"/>')

        # 字段名
        name_color = "#1B2A3A" if f.key == "PK" else "#2C3E50"
        out.append(f'<text x="{e.x + 34}" y="{y + 16}" fill="{name_color}" font-size="11.5" '
                   f'font-family="{MONO}">{esc(f.name)}</text>')
        # 右侧类型（有外键引用时省略，避免与引用标注挤在一起）
        if not f.ref:
            rx = e.x + CARD_W - 10
            out.append(f'<text x="{rx}" y="{y + 16}" fill="#8595A8" font-size="9.5" '
                       f'text-anchor="end" font-family="{MONO}">{esc(f.ftype)}</text>')
        # 引用与备注：紧贴字段名后
        extras = []
        if f.ref:
            extras.append(f'→ {f.ref}')
        if f.note:
            extras.append(f.note)
        if extras:
            out.append(f'<text x="{e.x + 34 + len(f.name) * 6.6 + 8}" y="{y + 16}" '
                       f'fill="{"#6D4AC4" if f.ref else "#B07A2A"}" font-size="9" '
                       f'font-family="{FONT}" opacity="0.9">{esc("  ".join(extras))}</text>')
    out.append('</g>')
    return "\n".join(out)


def anchor_left(e, field_name):
    """左边锚点：按字段行定位，保证线从对应字段的高度进出。"""
    for i, f in enumerate(e.fields):
        if f.name == field_name:
            return e.x, e.y + HEAD_H + i * ROW_H + ROW_H / 2
    return e.x, e.y + e.h / 2


def anchor_right(e, field_name):
    x, y = anchor_left(e, field_name)
    return e.x + CARD_W, y


def anchor_top(e, dx=0.0):
    return e.cx + dx, e.y


def crow_foot(x, y, direction="left", color="#4A5A6A", scale=1.0):
    """鸦爪符号（多端）。direction 表示线是从哪个方向进入卡片的。"""
    s = 5.2 * scale
    if direction == "left":      # 线从右侧来，进入卡片左边
        p1, p2 = (x, y - s), (x, y + s)
        return (f'<path d="M{x - 10},{y} L{p1[0]},{p1[1]} M{x - 10},{y} L{x},{y} '
                f'M{x - 10},{y} L{p2[0]},{p2[1]} M{x - 10},{p1[1]} L{x - 10},{p2[1]}" '
                f'stroke="{color}" stroke-width="1.2" fill="none"/>')
    elif direction == "right":   # 线从左侧来，进入卡片右边
        p1, p2 = (x, y - s), (x, y + s)
        return (f'<path d="M{x + 10},{y} L{p1[0]},{p1[1]} M{x + 10},{y} L{x},{y} '
                f'M{x + 10},{y} L{p2[0]},{p2[1]} M{x + 10},{p1[1]} L{x + 10},{p2[1]}" '
                f'stroke="{color}" stroke-width="1.2" fill="none"/>')
    else:                        # 线从下方来，进入卡片顶部
        p1, p2 = (x - s, y), (x + s, y)
        return (f'<path d="M{x},{y - 10} L{p1[0]},{p1[1]} M{x},{y - 10} L{x},{y} '
                f'M{x},{y - 10} L{p2[0]},{p2[1]} M{p1[0]},{p1[1]} L{p2[0]},{p2[1]}" '
                f'stroke="{color}" stroke-width="1.2" fill="none"/>')


def one_mark(x, y, vertical=True, color="#4A5A6A"):
    """1 端：与线垂直的短杠（垂直连线时画横杠，水平连线时画竖杠）。"""
    if vertical:
        return f'<line x1="{x - 4}" y1="{y}" x2="{x + 4}" y2="{y}" stroke="{color}" stroke-width="1.7"/>'
    return f'<line x1="{x}" y1="{y - 4}" x2="{x}" y2="{y + 4}" stroke="{color}" stroke-width="1.7"/>'


def render_relations(entities, bus_base_y, relations=None):
    relations = RELATIONS if relations is None else relations
    by_table = {e.table: e for e in entities}
    drawn = []
    bus_slots = []

    # 先分类
    for src_t, src_f, dst_t, dst_f, kind in relations:
        s, d = by_table[src_t], by_table[dst_t]
        span = abs(s.col - d.col)
        if span >= 2:
            bus_slots.append((s, src_f, d, dst_f, kind))

    # 顶部总线：每条线一个 y
    bus_y = {}
    for i, (s, src_f, d, dst_f, kind) in enumerate(bus_slots):
        bus_y[(s.table, src_f, d.table, dst_f)] = bus_base_y + i * BUS_ROW

    # ---- 同列 / 相邻列 ----
    lane_seq, dst_hit = {}, {}
    for src_t, src_f, dst_t, dst_f, kind in relations:
        s, d = by_table[src_t], by_table[dst_t]
        span = abs(s.col - d.col)
        color = DOMAIN[s.domain]["main"]
        if span >= 2:
            continue

        # 同列关系一律从卡片左边出线（走列左侧通道）；
        # 跨到左侧列用左边、跨到右侧列用右边
        if s.col == d.col:
            sx, sy = anchor_left(s, src_f)
        elif s.col > d.col:
            sx, sy = anchor_left(s, src_f)
        else:
            sx, sy = anchor_right(s, src_f)
        ty_dst = None
        for i, f in enumerate(d.fields):
            if f.name == dst_f:
                ty_dst = d.y + HEAD_H + i * ROW_H + ROW_H / 2
                break
        if ty_dst is None:
            ty_dst = d.y + d.h / 2

        # 多个外键指向同一字段时（如 guide_image / guide_tag 都指向 guide.id），
        # 目标端纵向微错位，避免鸦爪叠在一起
        hit = dst_hit.get((d.table, dst_f), 0)
        dst_hit[(d.table, dst_f)] = hit + 1
        ty_dst += [0, 3.6, -3.6, 7.0][hit % 4]

        if s.col == d.col:
            seq = lane_seq.get(("same", s.col), 0)
            lane_seq[("same", s.col)] = seq + 1
            lane = s.x - 20 - (seq % 4) * 8
            tx = d.x
            d_path = f'M{sx},{sy} H{lane} V{ty_dst} H{tx}'
            drawn.append(f'<path d="{d_path}" fill="none" stroke="{color}" '
                         f'stroke-width="1.45" opacity="0.85"/>')
            drawn.append(crow_foot(sx - 3, sy, "left", SYM, 1.1))   # 子表端：多
            drawn.append(one_mark(tx - 3, ty_dst, False, SYM))      # 父表端：1
        else:
            seq = lane_seq.get(("adj", s.col), 0)
            lane_seq[("adj", s.col)] = seq + 1
            if s.col > d.col:
                lane = s.x - 32 - (seq % 4) * 8
                tx = d.x + CARD_W
                src_dir = "left"
            else:
                lane = s.x + CARD_W + 32 + (seq % 4) * 8
                tx = d.x
                src_dir = "right"
            d_path = f'M{sx},{sy} H{lane} V{ty_dst} H{tx}'
            drawn.append(f'<path d="{d_path}" fill="none" stroke="{color}" '
                         f'stroke-width="1.45" opacity="0.85"/>')
            drawn.append(crow_foot(sx + (3 if src_dir == "right" else -3), sy, src_dir, SYM, 1.1))
            drawn.append(one_mark(tx - 3 if src_dir == "left" else tx + 3, ty_dst, False, SYM))

    # ---- 跨列：顶部总线 ----
    # 同一张表可能被多条线引用（如 user 被 6 张表引用），
    # 进出锚点在卡片顶边内均匀错开，避免多线汇聚成一点。
    src_seq, dst_seq = {}, {}
    for idx, (s, src_f, d, dst_f, kind) in enumerate(bus_slots):
        color = DOMAIN[s.domain]["main"]
        key = (s.table, src_f, d.table, dst_f)
        y_bus = bus_y[key]

        si = src_seq.get(s.table, 0); src_seq[s.table] = si + 1
        di = dst_seq.get(d.table, 0); dst_seq[d.table] = di + 1
        sx = s.x + 48 + min(si, 7) * 26
        tx = d.x + 48 + min(di, 7) * 26
        sy = s.y
        ty = d.y

        path = f'M{sx},{sy - 10} V{y_bus} H{tx} V{ty}'
        # 同一域的多条总线用实线/虚线交替，避免同色并行线糊成一条
        dash = ' stroke-dasharray="6 4"' if idx % 2 else ''
        drawn.append(f'<path d="{path}" fill="none" stroke="{color}" stroke-width="1.35" '
                     f'opacity="0.72"{dash}/>')
        drawn.append(crow_foot(sx, sy - 3, "top", SYM, 1.1))   # 子表端：多
        drawn.append(one_mark(tx, ty - 3, True, SYM))          # 父表端：1

    return "\n".join(drawn)


def render_legend(width, y, extra=None, compact=False):
    items = [
        ("PK", "#B8860B", "#FFF4D6", "主键 Primary Key"),
        ("FK", "#2F5FD0", "#E6EEFF", "物理外键 Foreign Key"),
        ("UK", "#7A5AA8", "#F0EAFB", "唯一约束 Unique Key"),
    ]
    out = [f'<g transform="translate(24,{y})">']
    x = 0
    for code, color, bg, label in items:
        out.append(f'<rect x="{x}" y="0" width="26" height="18" rx="3" fill="{bg}" '
                   f'stroke="{color}" stroke-width="0.8"/>')
        out.append(f'<text x="{x + 13}" y="13" fill="{color}" font-size="10" font-weight="700" '
                   f'text-anchor="middle" font-family="{MONO}">{code}</text>')
        out.append(f'<text x="{x + 32}" y="13" fill="#4A5A6A" font-size="11" '
                   f'font-family="{FONT}">{label}</text>')
        x += 32 + len(label) * 10 + 24

    if compact:
        # 窄图（分域图）只保留符号图例，说明放到图注里，避免超出画布
        out.append('</g>')
        return "\n".join(out)

    # 关系符号
    out.append(f'<line x1="{x}" y1="9" x2="{x + 34}" y2="9" stroke="#4A5A6A" stroke-width="1.3"/>')
    out.append(one_mark(x, 9, False))
    out.append(crow_foot(x + 34, 9, "right", "#4A5A6A", 0.9))
    out.append(f'<text x="{x + 42}" y="13" fill="#4A5A6A" font-size="11" '
               f'font-family="{FONT}">1 : N 关系（鸦爪指向多端）</text>')
    x += 220
    if extra:
        out.append(f'<text x="{x}" y="13" fill="#B07A2A" font-size="11" '
                   f'font-family="{FONT}">{extra}</text>')
    out.append('</g>')
    return "\n".join(out)


def render_domain_bands(entities, height, top_pad):
    """按列画域色块背景；同一业务域跨多列时标题只出现一次。"""
    cols = {}
    for e in entities:
        cols.setdefault(e.col, e)
    shown = set()
    out = []
    for col, sample in sorted(cols.items()):
        d = DOMAIN[sample.domain]
        x = sample.x - 22          # 跟随实体卡片已平移后的坐标
        out.append(f'<rect x="{x}" y="{top_pad}" width="{CARD_W + 44}" height="{height}" '
                   f'rx="10" fill="{d["soft"]}" opacity="0.42"/>')
        if sample.domain not in shown:
            shown.add(sample.domain)
            label = d["name"] if sample.domain != "content" else "内容域（攻略 / 互动）"
            out.append(f'<text x="{x + 14}" y="{top_pad + 22}" fill="{d["main"]}" font-size="12.5" '
                       f'font-weight="700" font-family="{FONT}" opacity="0.95">{label}</text>')
    return "\n".join(out)


def generate_svg(entities, relations, title, subtitle, out_path,
                 show_bands=True, show_legend=True, bus=True, legend_extra=None):
    width, height = layout(entities)

    margin_left = 64
    margin_right = 28
    margin_top = 244 if bus else 100
    margin_bottom = 86

    # 平移所有实体到画布内
    min_x = min(e.x for e in entities)
    for e in entities:
        e.x = e.x - min_x + margin_left
        e.y = e.y + margin_top

    width = width + margin_left + margin_right
    # 保证标题/副标题不会被右边缘裁切（中文按 1 字宽、西文按 0.56 字宽估算）
    def _tw(s, size):
        return sum(size if ord(c) > 127 else size * 0.56 for c in s)
    width = max(width,
                margin_left + _tw(subtitle, 12) + margin_right,
                margin_left + _tw(title, 21) + margin_right)
    width = int(width) + 1
    bottom = max(e.y + e.h for e in entities)
    height = int(bottom + margin_bottom) + 1

    # 顶部总线起始 y
    bus_base = 92

    parts = []
    parts.append(f'<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="{height}" '
                 f'viewBox="0 0 {width} {height}" font-family="{FONT}">')
    parts.append('''<defs>
  <filter id="shadow" x="-20%" y="-20%" width="140%" height="150%">
    <feDropShadow dx="0" dy="2.5" stdDeviation="3.2" flood-color="#0F2233" flood-opacity="0.10"/>
  </filter>
</defs>''')
    parts.append(f'<rect width="{width}" height="{height}" fill="#FFFFFF"/>')

    # 标题
    parts.append(f'<text x="{margin_left}" y="42" fill="#16271F" font-size="21" font-weight="700" '
                 f'font-family="{FONT}">{esc(title)}</text>')
    parts.append(f'<text x="{margin_left}" y="64" fill="#6B7C8F" font-size="12" '
                 f'font-family="{FONT}">{esc(subtitle)}</text>')
    parts.append(f'<line x1="{margin_left}" y1="78" x2="{width - margin_right}" y2="78" '
                 f'stroke="#E3EAF2" stroke-width="1"/>')

    if show_bands:
        parts.append(render_domain_bands(entities, bottom - margin_top + 26, margin_top - 34))

    # 关系线（先画，压在卡片下）
    if relations:
        parts.append(render_relations(entities, bus_base, relations))

    # 卡片
    for e in sorted(entities, key=lambda x: (x.col, x.y)):
        parts.append(render_card(e))

    if show_legend:
        parts.append(render_legend(width, height - 46, legend_extra, compact=not bus))

    parts.append('</svg>')
    svg = "\n".join(parts)
    with open(out_path, "w", encoding="utf-8") as f:
        f.write(svg)
    return out_path, width, height


def main():
    here = os.path.dirname(os.path.abspath(__file__))

    # ---------- 全局 E-R 图 ----------
    ents = build_entities()
    p, w, h = generate_svg(
        ents, RELATIONS,
        "旅游攻略分享平台 数据库 E-R 图（全局）",
        "19 张表 · 4 个业务域 · 22 个物理外键约束",
        os.path.join(here, "er-global.svg"),
        legend_extra="说明：like_record / collect_record 的 target_id 为多态关联，不建物理外键；parent_id 以 0 表示根节点。",
    )
    print(f"全局图：{p}  ({w}x{h})")

    # ---------- 分域图 ----------
    # 分域图按 A4 竖版页面排版，宽高比接近 2:1 才能在纸面上放得开，
    # 因此这里为每个域单独指定列号（全局图仍用 build_entities 里的 5 列布局）。
    SUB_COL = {
        "user": {"user": 0, "role": 1, "user_role": 1},
        "content": {"category": 0, "tag": 0,
                    "guide": 1, "guide_image": 1, "guide_tag": 1,
                    "comment": 2, "like_record": 2, "collect_record": 2},
        "resource": {"destination": 0, "scenic_spot": 0,
                     "spot_image": 1, "product": 1},
        "trade": {"cart_item": 0, "orders": 0,
                  "order_item": 1, "payment": 1},
    }
    domains = {
        "user": ("用户权限域 E-R 图", "user / role / user_role · 基于 RBAC 的最小权限模型"),
        "content": ("内容域 E-R 图", "guide 为中心：分类、标签、图片、评论、点赞、收藏"),
        "resource": ("资源域 E-R 图", "destination → scenic_spot → product 三级资源模型"),
        "trade": ("交易域 E-R 图", "购物车 → 订单 → 明细 → 支付，order_id 唯一索引实现支付幂等"),
    }
    for key, (t, sub) in domains.items():
        sub_ents = [e for e in build_entities() if e.domain == key]
        mapping = SUB_COL[key]
        for e in sub_ents:
            e.col = mapping.get(e.table, 0)
        tables = {e.table for e in sub_ents}
        rels = [r for r in RELATIONS if r[0] in tables and r[2] in tables]
        p, w, h = generate_svg(
            sub_ents, rels,
            t, sub,
            os.path.join(here, f"er-{key}.svg"),
            show_bands=False, show_legend=True, bus=False,
        )
        print(f"{t}：{p}  ({w}x{h})")


if __name__ == "__main__":
    main()
