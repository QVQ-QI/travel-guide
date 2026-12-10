#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
从 information_schema 读取 travel_guide 库的真实结构，生成 Markdown 素材：
  - schema-tables.md   逐表字段清单
  - schema-keys.md     外键与索引清单
这样设计文档里的表结构和数据库完全一致，不会出现"文档与实际不符"。
"""
import subprocess
import os

MYSQL = r"C:\Program Files\MySQL\MySQL Server 26.10\bin\mysql.exe"
DB = "travel_guide"
HERE = os.path.dirname(os.path.abspath(__file__))


def q(sql):
    """执行 SQL，按 TSV 返回二维数组。"""
    out = subprocess.run(
        [MYSQL, "-uroot", "-p123456", "--default-character-set=utf8mb4",
         "--batch", "--raw", DB, "-e", sql],
        capture_output=True,
    )
    text = out.stdout.decode("utf-8", errors="replace")
    # splitlines 会一并处理 Windows 的 \r\n，避免 \r 残留进 Markdown 表格
    lines = [l for l in text.splitlines() if l.strip() != ""]
    if not lines:
        return []
    return [l.split("\t") for l in lines[1:]]


# 表中文名与所属业务域
TABLE_META = {
    "user":         ("用户", "用户权限域", "平台注册用户，含普通用户与管理员"),
    "role":         ("角色", "用户权限域", "RBAC 角色定义，role_code 区分 USER / ADMIN"),
    "user_role":    ("用户角色关联", "用户权限域", "用户与角色的多对多中间表"),
    "destination":  ("目的地", "资源域", "旅游目的地（城市级），如杭州、成都"),
    "scenic_spot":  ("景点", "资源域", "目的地下的具体景点"),
    "spot_image":   ("景点图片", "资源域", "景点图集"),
    "product":      ("票种产品", "资源域", "景点可售票种，含库存与销量"),
    "category":     ("攻略分类", "内容域", "攻略分类树，parent_id=0 表示根节点"),
    "tag":          ("标签", "内容域", "攻略标签，如亲子、拍照打卡"),
    "guide":        ("旅游攻略", "内容域", "平台核心内容实体"),
    "guide_image":  ("攻略图片", "内容域", "攻略正文图集"),
    "guide_tag":    ("攻略标签关联", "内容域", "攻略与标签的多对多中间表"),
    "comment":      ("评论", "内容域", "攻略评论，parent_id=0 表示顶级评论"),
    "like_record":  ("点赞记录", "内容域", "多态点赞：target_type 区分攻略/景点/评论"),
    "collect_record": ("收藏记录", "内容域", "多态收藏：target_type 区分攻略/景点"),
    "cart_item":    ("购物车", "交易域", "用户购物车，user_id + product_id 唯一"),
    "orders":       ("订单", "交易域", "订单主表，order_no 全局唯一"),
    "order_item":   ("订单明细", "交易域", "订单行项目，保存商品快照"),
    "payment":      ("支付记录", "交易域", "order_id 唯一索引实现支付幂等"),
    "review":       ("票种评价", "交易域", "一条订单明细仅可评价一次，评分直接决定景点均分"),
    "user_follow":  ("关注关系", "用户权限域", "一行 = 一次关注，唯一索引从数据库层防重复关注"),
    "notification": ("站内消息", "用户权限域", "点赞/评论/回复/关注/审核结果/评价回复的统一消息表"),
    "coupon":       ("优惠券模板", "交易域", "发券活动配置：发行量、每人限领、门槛、有效期、适用范围"),
    "user_coupon":  ("用户优惠券", "交易域", "一行 = 持有的一张券；下单占用、取消/退款释放"),
    "refund":       ("退款申请", "交易域", "一笔订单同时只允许一条进行中或已通过的退款记录"),
    "report":       ("举报与申诉", "内容域", "kind 区分举报/申诉，一条治理链路：举报→处置→申诉→恢复"),
}

ORDER = ["user", "role", "user_role", "destination", "scenic_spot", "spot_image",
         "product", "category", "tag", "guide", "guide_image", "guide_tag",
         "comment", "like_record", "collect_record", "review",
         "user_follow", "notification", "report",
         "cart_item", "coupon", "user_coupon", "orders", "order_item", "payment", "refund"]

# 常见字段的中文释义（数据库里没有写注释时兜底，保证文档每行都有说明）
FIELD_NOTE = {
    "id": "主键 ID",
    "username": "登录账号",
    "password": "BCrypt 加密后的密码",
    "nickname": "昵称",
    "avatar": "头像地址",
    "phone": "手机号",
    "email": "邮箱",
    "gender": "性别：0 未知 / 1 男 / 2 女",
    "birthday": "生日",
    "signature": "个性签名",
    "status": "状态",
    "create_time": "创建时间",
    "update_time": "更新时间",
    "last_login_time": "最近登录时间",
    "role_name": "角色名称",
    "role_code": "角色编码",
    "description": "描述",
    "name": "名称",
    "province": "所属省份",
    "city": "所属城市",
    "cover_image": "封面图地址",
    "hot_level": "热度等级（1-5）",
    "address": "详细地址",
    "longitude": "经度",
    "latitude": "纬度",
    "open_time": "开放时间",
    "ticket_price": "门票参考价",
    "rating": "评分（0-5）",
    "view_count": "浏览量",
    "image_url": "图片地址",
    "sort_order": "排序号（升序）",
    "product_type": "票种类型：1 门票 / 2 联票 / 3 讲解 / 4 景区交通",
    "price": "单价",
    "original_price": "原价（用于展示划线价）",
    "stock": "剩余库存",
    "sales": "累计销量（支付成功后累加）",
    "use_rule": "使用说明",
    "category_name": "分类名称",
    "parent_id": "父节点 ID",
    "tag_name": "标签名称",
    "title": "标题",
    "summary": "摘要",
    "content": "正文内容",
    "is_top": "是否置顶",
    "is_essence": "是否加精",
    "like_count": "点赞数",
    "collect_count": "收藏数",
    "comment_count": "评论数",
    "audit_by": "审核人用户 ID",
    "audit_time": "审核时间",
    "audit_remark": "审核意见",
    "target_type": "目标类型（多态关联）",
    "target_id": "目标 ID（多态关联）",
    "quantity": "数量",
    "selected": "是否勾选",
    "order_no": "订单号（业务唯一）",
    "total_amount": "订单总金额",
    "discount_amount": "优惠金额",
    "pay_amount": "实付金额",
    "receiver_name": "出行人姓名",
    "receiver_phone": "联系手机号",
    "travel_date": "出行日期",
    "remark": "备注",
    "close_reason": "关闭原因：USER 用户取消 / TIMEOUT 超时未支付 / ADMIN 管理员关闭",
    "pay_type": "支付方式：1 支付宝 / 2 微信",
    "pay_time": "支付时间",
    "product_name": "商品名称（下单快照）",
    "product_image": "商品图片（下单快照）",
    "subtotal": "小计金额",
    "pay_no": "支付流水号",
    "amount": "支付金额",
    "order_id": "订单 ID",
    "order_item_id": "订单明细 ID（唯一，一条明细仅一次评价）",
    "spot_id": "景点 ID",
    "product_id": "票种 ID",
    "user_id": "用户 ID",
    "review_count": "有效评价数（只统计显示中）",
    "score_service": "服务评分（1-5）",
    "score_value": "性价比评分（1-5）",
    "images": "图片地址，逗号分隔，最多 6 张",
    "anonymous": "是否匿名：0 否 / 1 是",
    "reply": "官方回复内容",
    "reply_time": "官方回复时间",
}


def md_table(headers, rows):
    out = ["| " + " | ".join(headers) + " |"]
    out.append("|" + "|".join(["---"] * len(headers)) + "|")
    for r in rows:
        out.append("| " + " | ".join(str(c).replace("|", "\\|") if c != "" else "—" for c in r) + " |")
    return "\n".join(out)


def main():
    # 表注释
    tcomment = {}
    for name, comment in q(
        "SELECT TABLE_NAME, TABLE_COMMENT FROM information_schema.TABLES "
        f"WHERE TABLE_SCHEMA='{DB}'"):
        tcomment[name] = comment

    # 外键集合（用于标注字段）
    fk = {}
    for row in q(
        "SELECT TABLE_NAME, COLUMN_NAME, REFERENCED_TABLE_NAME, REFERENCED_COLUMN_NAME "
        "FROM information_schema.KEY_COLUMN_USAGE "
        f"WHERE TABLE_SCHEMA='{DB}' AND REFERENCED_TABLE_NAME IS NOT NULL"):
        fk[(row[0], row[1])] = (row[2], row[3])

    # 唯一键集合
    uniq = set()
    for row in q(
        "SELECT TABLE_NAME, COLUMN_NAME FROM information_schema.STATISTICS "
        f"WHERE TABLE_SCHEMA='{DB}' AND NON_UNIQUE=0 AND INDEX_NAME<>'PRIMARY'"):
        uniq.add((row[0], row[1]))

    parts = []
    parts.append("# 表结构明细\n")

    idx = 0
    for t in ORDER:
        idx += 1
        cname, domain, desc = TABLE_META[t]
        parts.append(f"## 表 {idx}：{t}（{cname}）\n")
        parts.append(f"- **业务域**：{domain}")
        parts.append(f"- **表说明**：{desc}")
        parts.append(f"- **数据库注释**：{tcomment.get(t, '')}\n")

        rows = q(
            "SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, IFNULL(COLUMN_DEFAULT,''), "
            "COLUMN_KEY, EXTRA, COLUMN_COMMENT "
            "FROM information_schema.COLUMNS "
            f"WHERE TABLE_SCHEMA='{DB}' AND TABLE_NAME='{t}' ORDER BY ORDINAL_POSITION")

        body = []
        for name, ctype, nullable, default, key, extra, comment in rows:
            keys = []
            if key == "PRI":
                keys.append("PK")
            if (t, name) in fk:
                rt, rc = fk[(t, name)]
                keys.append(f"FK→{rt}.{rc}")
            if (t, name) in uniq:
                keys.append("UK")
            if "auto_increment" in extra:
                keys.append("自增")

            note = (comment or "").strip()
            if not note:
                note = FIELD_NOTE.get(name, "")
            if not note and name.endswith("_id"):
                note = f"关联 {fk[(t, name)][0]} 表" if (t, name) in fk else "关联 ID"
            if not note:
                note = "—"
            body.append([
                name, ctype,
                "是" if nullable == "YES" else "否",
                default if default != "" else ("NULL" if nullable == "YES" else "—"),
                "、".join(keys) if keys else "—",
                note,
            ])

        parts.append(md_table(["字段", "类型", "可空", "默认值", "键", "说明"], body))
        parts.append("")

    with open(os.path.join(HERE, "schema-tables.md"), "w", encoding="utf-8") as f:
        f.write("\n".join(parts))
    print("已生成 schema-tables.md，共", idx, "张表")

    # ---------------- 外键清单 ----------------
    fk_rows = q(
        "SELECT kcu.TABLE_NAME, kcu.COLUMN_NAME, kcu.CONSTRAINT_NAME, "
        "kcu.REFERENCED_TABLE_NAME, kcu.REFERENCED_COLUMN_NAME, rc.DELETE_RULE, rc.UPDATE_RULE "
        "FROM information_schema.KEY_COLUMN_USAGE kcu "
        "JOIN information_schema.REFERENTIAL_CONSTRAINTS rc "
        "  ON rc.CONSTRAINT_NAME=kcu.CONSTRAINT_NAME AND rc.CONSTRAINT_SCHEMA=kcu.TABLE_SCHEMA "
        f"WHERE kcu.TABLE_SCHEMA='{DB}' AND kcu.REFERENCED_TABLE_NAME IS NOT NULL "
        "ORDER BY kcu.TABLE_NAME, kcu.COLUMN_NAME")

    out = ["# 外键清单\n"]
    out.append(md_table(["子表", "外键列", "约束名", "父表", "父表列", "ON DELETE", "ON UPDATE"],
                        fk_rows))
    out.append(f"\n合计 **{len(fk_rows)}** 个物理外键。\n")

    # ---------------- 索引清单 ----------------
    idx_rows = q(
        "SELECT TABLE_NAME, INDEX_NAME, GROUP_CONCAT(COLUMN_NAME ORDER BY SEQ_IN_INDEX) cols, "
        "NON_UNIQUE, INDEX_TYPE FROM information_schema.STATISTICS "
        f"WHERE TABLE_SCHEMA='{DB}' GROUP BY TABLE_NAME, INDEX_NAME, NON_UNIQUE, INDEX_TYPE "
        "ORDER BY TABLE_NAME, INDEX_NAME")
    out.append("\n# 索引清单\n")
    body = []
    for t, name, cols, nonuniq, itype in idx_rows:
        body.append([t, name, cols, "唯一" if nonuniq == "0" else "普通", itype])
    out.append(md_table(["表", "索引名", "列（按顺序）", "类型", "索引方法"], body))
    out.append(f"\n合计 **{len(idx_rows)}** 个索引（含主键）。")

    with open(os.path.join(HERE, "schema-keys.md"), "w", encoding="utf-8") as f:
        f.write("\n".join(out))
    print("已生成 schema-keys.md，外键", len(fk_rows), "个，索引", len(idx_rows), "个")


if __name__ == "__main__":
    main()
