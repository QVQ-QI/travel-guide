# 表结构明细

## 表 1：user（用户）

- **业务域**：用户权限域
- **表说明**：平台注册用户，含普通用户与管理员
- **数据库注释**：用户表

| 字段 | 类型 | 可空 | 默认值 | 键 | 说明 |
|---|---|---|---|---|---|
| id | bigint | 否 | — | PK、自增 | 主键 ID |
| username | varchar(50) | 否 | — | UK | 登录账号 |
| password | varchar(128) | 否 | — | — | BCrypt 加密密码 |
| nickname | varchar(50) | 是 | NULL | — | 昵称 |
| avatar | varchar(255) | 是 | NULL | — | 头像地址 |
| phone | varchar(20) | 是 | NULL | UK | 手机号 |
| email | varchar(100) | 是 | NULL | UK | 邮箱 |
| gender | tinyint | 是 | 0 | — | 0未知 1男 2女 |
| birthday | date | 是 | NULL | — | 生日 |
| signature | varchar(200) | 是 | NULL | — | 个性签名 |
| follower_count | int | 否 | 0 | — | 粉丝数 |
| following_count | int | 否 | 0 | — | 关注数 |
| status | tinyint | 否 | 1 | — | 0禁用 1正常 |
| create_time | datetime | 否 | CURRENT_TIMESTAMP | — | 创建时间 |
| update_time | datetime | 是 | NULL | — | 更新时间 |
| last_login_time | datetime | 是 | NULL | — | 最近登录时间 |

## 表 2：role（角色）

- **业务域**：用户权限域
- **表说明**：RBAC 角色定义，role_code 区分 USER / ADMIN
- **数据库注释**：角色表

| 字段 | 类型 | 可空 | 默认值 | 键 | 说明 |
|---|---|---|---|---|---|
| id | bigint | 否 | — | PK、自增 | 主键 ID |
| role_name | varchar(50) | 否 | — | — | 角色名称 |
| role_code | varchar(30) | 否 | — | UK | 角色编码 USER/ADMIN |
| description | varchar(200) | 是 | NULL | — | 描述 |
| status | tinyint | 否 | 1 | — | 状态 |

## 表 3：user_role（用户角色关联）

- **业务域**：用户权限域
- **表说明**：用户与角色的多对多中间表
- **数据库注释**：用户角色关联

| 字段 | 类型 | 可空 | 默认值 | 键 | 说明 |
|---|---|---|---|---|---|
| id | bigint | 否 | — | PK、自增 | 主键 ID |
| user_id | bigint | 否 | — | FK→user.id、UK | 用户 ID |
| role_id | bigint | 否 | — | FK→role.id、UK | 关联 role 表 |

## 表 4：destination（目的地）

- **业务域**：资源域
- **表说明**：旅游目的地（城市级），如杭州、成都
- **数据库注释**：目的地表

| 字段 | 类型 | 可空 | 默认值 | 键 | 说明 |
|---|---|---|---|---|---|
| id | bigint | 否 | — | PK、自增 | 主键 ID |
| name | varchar(50) | 否 | — | — | 名称 |
| province | varchar(30) | 是 | NULL | — | 所属省份 |
| city | varchar(30) | 是 | NULL | — | 所属城市 |
| description | text | 是 | NULL | — | 描述 |
| cover_image | varchar(255) | 是 | NULL | — | 封面图地址 |
| hot_level | int | 否 | 0 | — | 热度等级（1-5） |
| status | tinyint | 否 | 1 | — | 状态 |

## 表 5：scenic_spot（景点）

- **业务域**：资源域
- **表说明**：目的地下的具体景点
- **数据库注释**：景点表

| 字段 | 类型 | 可空 | 默认值 | 键 | 说明 |
|---|---|---|---|---|---|
| id | bigint | 否 | — | PK、自增 | 主键 ID |
| destination_id | bigint | 否 | — | FK→destination.id | 关联 destination 表 |
| name | varchar(50) | 否 | — | — | 名称 |
| description | text | 是 | NULL | — | 描述 |
| cover_image | varchar(255) | 是 | NULL | — | 封面图地址 |
| address | varchar(200) | 是 | NULL | — | 详细地址 |
| longitude | decimal(10,6) | 是 | NULL | — | 经度 |
| latitude | decimal(10,6) | 是 | NULL | — | 纬度 |
| open_time | varchar(100) | 是 | NULL | — | 开放时间 |
| ticket_price | decimal(10,2) | 是 | NULL | — | 门票参考价 |
| rating | decimal(3,1) | 是 | 5.0 | — | 评分（0-5） |
| review_count | int | 否 | 0 | — | 评价数 |
| view_count | int | 否 | 0 | — | 浏览量 |
| status | tinyint | 否 | 1 | — | 0下架 1上架 |

## 表 6：spot_image（景点图片）

- **业务域**：资源域
- **表说明**：景点图集
- **数据库注释**：景点图片

| 字段 | 类型 | 可空 | 默认值 | 键 | 说明 |
|---|---|---|---|---|---|
| id | bigint | 否 | — | PK、自增 | 主键 ID |
| spot_id | bigint | 否 | — | FK→scenic_spot.id | 景点 ID |
| image_url | varchar(255) | 否 | — | — | 图片地址 |
| sort_order | int | 否 | 0 | — | 排序号（升序） |

## 表 7：product（票种产品）

- **业务域**：资源域
- **表说明**：景点可售票种，含库存与销量
- **数据库注释**：票种产品表

| 字段 | 类型 | 可空 | 默认值 | 键 | 说明 |
|---|---|---|---|---|---|
| id | bigint | 否 | — | PK、自增 | 主键 ID |
| product_type | tinyint | 否 | — | — | 1门票 2联票 3讲解 4景区交通 |
| name | varchar(100) | 否 | — | — | 名称 |
| spot_id | bigint | 是 | NULL | FK→scenic_spot.id | 景点 ID |
| description | text | 是 | NULL | — | 描述 |
| cover_image | varchar(255) | 是 | NULL | — | 封面图地址 |
| price | decimal(10,2) | 否 | — | — | 单价 |
| original_price | decimal(10,2) | 是 | NULL | — | 原价（用于展示划线价） |
| stock | int | 否 | 0 | — | 剩余库存 |
| sales | int | 否 | 0 | — | 累计销量（支付成功后累加） |
| use_rule | varchar(300) | 是 | NULL | — | 使用说明 |
| status | tinyint | 否 | 1 | — | 0下架 1上架 |
| create_time | datetime | 否 | CURRENT_TIMESTAMP | — | 创建时间 |

## 表 8：category（攻略分类）

- **业务域**：内容域
- **表说明**：攻略分类树，parent_id=0 表示根节点
- **数据库注释**：攻略分类

| 字段 | 类型 | 可空 | 默认值 | 键 | 说明 |
|---|---|---|---|---|---|
| id | bigint | 否 | — | PK、自增 | 主键 ID |
| category_name | varchar(50) | 否 | — | — | 分类名称 |
| parent_id | bigint | 否 | 0 | — | 父节点 ID |
| sort_order | int | 否 | 0 | — | 排序号（升序） |
| status | tinyint | 否 | 1 | — | 状态 |

## 表 9：tag（标签）

- **业务域**：内容域
- **表说明**：攻略标签，如亲子、拍照打卡
- **数据库注释**：标签表

| 字段 | 类型 | 可空 | 默认值 | 键 | 说明 |
|---|---|---|---|---|---|
| id | bigint | 否 | — | PK、自增 | 主键 ID |
| tag_name | varchar(50) | 否 | — | UK | 标签名称 |
| status | tinyint | 否 | 1 | — | 状态 |

## 表 10：guide（旅游攻略）

- **业务域**：内容域
- **表说明**：平台核心内容实体
- **数据库注释**：攻略表

| 字段 | 类型 | 可空 | 默认值 | 键 | 说明 |
|---|---|---|---|---|---|
| id | bigint | 否 | — | PK、自增 | 主键 ID |
| user_id | bigint | 否 | — | FK→user.id | 用户 ID |
| category_id | bigint | 是 | NULL | FK→category.id | 关联 category 表 |
| destination_id | bigint | 是 | NULL | FK→destination.id | 关联 destination 表 |
| title | varchar(120) | 否 | — | — | 标题 |
| summary | varchar(300) | 是 | NULL | — | 摘要 |
| content | longtext | 否 | — | — | 正文内容 |
| cover_image | varchar(255) | 是 | NULL | — | 封面图地址 |
| status | tinyint | 否 | 1 | — | 0草稿 1待审 2通过 3驳回 4下架 |
| is_top | tinyint | 否 | 0 | — | 是否置顶 |
| is_essence | tinyint | 否 | 0 | — | 是否加精 |
| view_count | int | 否 | 0 | — | 浏览量 |
| like_count | int | 否 | 0 | — | 点赞数 |
| collect_count | int | 否 | 0 | — | 收藏数 |
| comment_count | int | 否 | 0 | — | 评论数 |
| audit_by | bigint | 是 | NULL | FK→user.id | 审核人用户 ID |
| audit_time | datetime | 是 | NULL | — | 审核时间 |
| audit_remark | varchar(300) | 是 | NULL | — | 审核意见 |
| create_time | datetime | 否 | CURRENT_TIMESTAMP | — | 创建时间 |
| update_time | datetime | 是 | NULL | — | 更新时间 |

## 表 11：guide_image（攻略图片）

- **业务域**：内容域
- **表说明**：攻略正文图集
- **数据库注释**：攻略图片

| 字段 | 类型 | 可空 | 默认值 | 键 | 说明 |
|---|---|---|---|---|---|
| id | bigint | 否 | — | PK、自增 | 主键 ID |
| guide_id | bigint | 否 | — | FK→guide.id | 关联 guide 表 |
| image_url | varchar(255) | 否 | — | — | 图片地址 |
| sort_order | int | 否 | 0 | — | 排序号（升序） |

## 表 12：guide_tag（攻略标签关联）

- **业务域**：内容域
- **表说明**：攻略与标签的多对多中间表
- **数据库注释**：攻略标签关联

| 字段 | 类型 | 可空 | 默认值 | 键 | 说明 |
|---|---|---|---|---|---|
| id | bigint | 否 | — | PK、自增 | 主键 ID |
| guide_id | bigint | 否 | — | FK→guide.id、UK | 关联 guide 表 |
| tag_id | bigint | 否 | — | FK→tag.id、UK | 关联 tag 表 |

## 表 13：comment（评论）

- **业务域**：内容域
- **表说明**：攻略评论，parent_id=0 表示顶级评论
- **数据库注释**：评论表

| 字段 | 类型 | 可空 | 默认值 | 键 | 说明 |
|---|---|---|---|---|---|
| id | bigint | 否 | — | PK、自增 | 主键 ID |
| guide_id | bigint | 否 | — | FK→guide.id | 关联 guide 表 |
| user_id | bigint | 否 | — | FK→user.id | 用户 ID |
| parent_id | bigint | 否 | 0 | — | 父节点 ID |
| content | varchar(500) | 否 | — | — | 正文内容 |
| like_count | int | 否 | 0 | — | 点赞数 |
| status | tinyint | 否 | 0 | — | 0正常 1删除 |
| create_time | datetime | 否 | CURRENT_TIMESTAMP | — | 创建时间 |

## 表 14：like_record（点赞记录）

- **业务域**：内容域
- **表说明**：多态点赞：target_type 区分攻略/景点/评论
- **数据库注释**：点赞记录

| 字段 | 类型 | 可空 | 默认值 | 键 | 说明 |
|---|---|---|---|---|---|
| id | bigint | 否 | — | PK、自增 | 主键 ID |
| user_id | bigint | 否 | — | FK→user.id、UK | 用户 ID |
| target_type | tinyint | 否 | — | UK | 1攻略 2景点 3评论 |
| target_id | bigint | 否 | — | UK | 目标 ID（多态关联） |
| create_time | datetime | 否 | CURRENT_TIMESTAMP | — | 创建时间 |

## 表 15：collect_record（收藏记录）

- **业务域**：内容域
- **表说明**：多态收藏：target_type 区分攻略/景点
- **数据库注释**：收藏记录

| 字段 | 类型 | 可空 | 默认值 | 键 | 说明 |
|---|---|---|---|---|---|
| id | bigint | 否 | — | PK、自增 | 主键 ID |
| user_id | bigint | 否 | — | FK→user.id、UK | 用户 ID |
| target_type | tinyint | 否 | — | UK | 1攻略 2景点 |
| target_id | bigint | 否 | — | UK | 目标 ID（多态关联） |
| create_time | datetime | 否 | CURRENT_TIMESTAMP | — | 创建时间 |

## 表 16：review（票种评价）

- **业务域**：交易域
- **表说明**：一条订单明细仅可评价一次，评分直接决定景点均分
- **数据库注释**：票种评价

| 字段 | 类型 | 可空 | 默认值 | 键 | 说明 |
|---|---|---|---|---|---|
| id | bigint | 否 | — | PK、自增 | ID |
| order_id | bigint | 否 | — | — | 订单ID |
| order_item_id | bigint | 否 | — | UK | 订单明细ID，唯一，防重复评价 |
| user_id | bigint | 否 | — | — | 用户ID |
| spot_id | bigint | 否 | — | — | 景点ID（冗余，按景点聚合） |
| product_id | bigint | 否 | — | — | 票种ID |
| product_name | varchar(100) | 否 | — | — | 票种名称快照 |
| rating | tinyint | 否 | — | — | 总评 1-5 星 |
| score_service | tinyint | 是 | NULL | — | 服务评分 1-5 |
| score_value | tinyint | 是 | NULL | — | 性价比评分 1-5 |
| content | varchar(1000) | 是 | NULL | — | 评价内容 |
| images | varchar(1200) | 是 | NULL | — | 图片，逗号分隔，最多 6 张 |
| anonymous | tinyint | 否 | 0 | — | 是否匿名：0 否 / 1 是 |
| status | tinyint | 否 | 1 | — | 状态：1 显示 / 2 已隐藏 |
| reply | varchar(500) | 是 | NULL | — | 官方回复 |
| reply_time | datetime | 是 | NULL | — | 回复时间 |
| create_time | datetime | 否 | CURRENT_TIMESTAMP | — | 评价时间 |

## 表 17：user_follow（关注关系）

- **业务域**：用户权限域
- **表说明**：一行 = 一次关注，唯一索引从数据库层防重复关注
- **数据库注释**：用户关注关系

| 字段 | 类型 | 可空 | 默认值 | 键 | 说明 |
|---|---|---|---|---|---|
| id | bigint | 否 | — | PK、自增 | 主键 ID |
| follower_id | bigint | 否 | — | UK | 关注者（粉丝） |
| followee_id | bigint | 否 | — | UK | 被关注者（作者） |
| create_time | datetime | 否 | CURRENT_TIMESTAMP | — | 创建时间 |

## 表 18：notification（站内消息）

- **业务域**：用户权限域
- **表说明**：点赞/评论/回复/关注/审核结果/评价回复的统一消息表
- **数据库注释**：站内消息通知

| 字段 | 类型 | 可空 | 默认值 | 键 | 说明 |
|---|---|---|---|---|---|
| id | bigint | 否 | — | PK、自增 | 主键 ID |
| user_id | bigint | 否 | — | — | 接收者 |
| actor_id | bigint | 是 | NULL | — | 触发者，系统消息为空 |
| type | varchar(20) | 否 | — | — | LIKE 点赞 / COMMENT 评论 / REPLY 回复 / FOLLOW 关注 / AUDIT 审核 / REVIEW 评价回复 |
| title | varchar(100) | 否 | — | — | 消息标题 |
| content | varchar(500) | 是 | NULL | — | 正文内容 |
| target_type | varchar(20) | 是 | NULL | — | GUIDE / SPOT / USER / REVIEW |
| target_id | bigint | 是 | NULL | — | 目标 ID（多态关联） |
| is_read | tinyint | 否 | 0 | — | 0 未读 1 已读 |
| create_time | datetime | 否 | CURRENT_TIMESTAMP | — | 创建时间 |

## 表 19：report（举报与申诉）

- **业务域**：内容域
- **表说明**：kind 区分举报/申诉，一条治理链路：举报→处置→申诉→恢复
- **数据库注释**：举报与申诉

| 字段 | 类型 | 可空 | 默认值 | 键 | 说明 |
|---|---|---|---|---|---|
| id | bigint | 否 | — | PK、自增 | ID |
| kind | tinyint | 否 | 1 | — | 类型：1举报 2申诉 |
| reporter_id | bigint | 否 | — | — | 举报人/申诉人 |
| target_type | varchar(16) | 否 | — | — | 对象类型：GUIDE/COMMENT/USER |
| target_id | bigint | 否 | — | — | 对象ID |
| reason_type | varchar(24) | 否 | — | — | 原因分类：广告营销/内容抄袭/… |
| reason | varchar(500) | 是 | NULL | — | 补充说明 |
| snapshot | varchar(500) | 是 | NULL | — | 提交时的内容快照，对象被删后仍可回看 |
| status | tinyint | 否 | 0 | — | 状态：0待处理 1成立 2驳回 |
| action | varchar(16) | 是 | NULL | — | 处置动作：NONE/HIDE/OFFLINE/DISABLE |
| handle_remark | varchar(300) | 是 | NULL | — | 处理备注（发给举报人/申诉人） |
| handler_id | bigint | 是 | NULL | — | 处理人 |
| handle_time | datetime | 是 | NULL | — | 处理时间 |
| create_time | datetime | 否 | CURRENT_TIMESTAMP | — | 提交时间 |

## 表 20：cart_item（购物车）

- **业务域**：交易域
- **表说明**：用户购物车，user_id + product_id 唯一
- **数据库注释**：购物车

| 字段 | 类型 | 可空 | 默认值 | 键 | 说明 |
|---|---|---|---|---|---|
| id | bigint | 否 | — | PK、自增 | 主键 ID |
| user_id | bigint | 否 | — | FK→user.id、UK | 用户 ID |
| product_id | bigint | 否 | — | FK→product.id、UK | 票种 ID |
| quantity | int | 否 | 1 | — | 数量 |
| selected | tinyint | 否 | 1 | — | 是否勾选 |
| create_time | datetime | 否 | CURRENT_TIMESTAMP | — | 创建时间 |

## 表 21：coupon（优惠券模板）

- **业务域**：交易域
- **表说明**：发券活动配置：发行量、每人限领、门槛、有效期、适用范围
- **数据库注释**：优惠券模板

| 字段 | 类型 | 可空 | 默认值 | 键 | 说明 |
|---|---|---|---|---|---|
| id | bigint | 否 | — | PK、自增 | 主键 ID |
| name | varchar(60) | 否 | — | — | 券名 |
| type | tinyint | 否 | 1 | — | 1满减 2折扣 |
| threshold | decimal(12,2) | 否 | 0.00 | — | 使用门槛，0为无门槛 |
| discount_value | decimal(12,2) | 否 | — | — | 满减金额，或折扣率(0.85 表示 8.5 折) |
| max_discount | decimal(12,2) | 是 | NULL | — | 折扣券最高减免，NULL 不封顶 |
| scope | tinyint | 否 | 0 | — | 0全场 1指定景点 |
| scope_id | bigint | 是 | NULL | — | 指定景点ID |
| total | int | 否 | 0 | — | 发行量，0 表示不限量 |
| taken | int | 否 | 0 | — | 已领取数量 |
| per_user | int | 否 | 1 | — | 每人限领张数 |
| start_time | datetime | 否 | — | — | 可领取开始时间 |
| end_time | datetime | 否 | — | — | 券到期时间 |
| status | tinyint | 否 | 1 | — | 1可领 0停发 |
| remark | varchar(200) | 是 | NULL | — | 使用说明 |
| create_time | datetime | 否 | CURRENT_TIMESTAMP | — | 创建时间 |

## 表 22：user_coupon（用户优惠券）

- **业务域**：交易域
- **表说明**：一行 = 持有的一张券；下单占用、取消/退款释放
- **数据库注释**：用户优惠券

| 字段 | 类型 | 可空 | 默认值 | 键 | 说明 |
|---|---|---|---|---|---|
| id | bigint | 否 | — | PK、自增 | 主键 ID |
| user_id | bigint | 否 | — | — | 用户 ID |
| coupon_id | bigint | 否 | — | — | 关联 ID |
| status | tinyint | 否 | 0 | — | 0未使用 1已使用 2已过期 |
| order_id | bigint | 是 | NULL | — | 抵扣的订单，取消/退款时解绑 |
| receive_time | datetime | 否 | — | — | 领取时间 |
| use_time | datetime | 是 | NULL | — | 使用时间 |
| expire_time | datetime | 否 | — | — | 到期时间，冗余自模板 |

## 表 23：orders（订单）

- **业务域**：交易域
- **表说明**：订单主表，order_no 全局唯一
- **数据库注释**：订单表

| 字段 | 类型 | 可空 | 默认值 | 键 | 说明 |
|---|---|---|---|---|---|
| id | bigint | 否 | — | PK、自增 | 主键 ID |
| order_no | varchar(32) | 否 | — | UK | 订单号（业务唯一） |
| user_id | bigint | 否 | — | FK→user.id | 用户 ID |
| total_amount | decimal(12,2) | 否 | — | — | 订单总金额 |
| discount_amount | decimal(12,2) | 否 | 0.00 | — | 优惠金额 |
| coupon_id | bigint | 是 | NULL | — | 使用的用户券ID |
| pay_amount | decimal(12,2) | 否 | — | — | 实付金额 |
| status | tinyint | 否 | 0 | — | 0待支付 1已支付 2已取消 3已使用 4已退款 |
| close_reason | varchar(20) | 是 | NULL | — | 关闭原因 USER/TIMEOUT/ADMIN |
| receiver_name | varchar(50) | 是 | NULL | — | 出行人姓名 |
| receiver_phone | varchar(20) | 是 | NULL | — | 联系手机号 |
| travel_date | date | 是 | NULL | — | 出行日期 |
| remark | varchar(300) | 是 | NULL | — | 备注 |
| pay_type | tinyint | 是 | NULL | — | 1支付宝 2微信 |
| pay_time | datetime | 是 | NULL | — | 支付时间 |
| create_time | datetime | 否 | CURRENT_TIMESTAMP | — | 创建时间 |
| update_time | datetime | 是 | NULL | — | 更新时间 |

## 表 24：order_item（订单明细）

- **业务域**：交易域
- **表说明**：订单行项目，保存商品快照
- **数据库注释**：订单明细

| 字段 | 类型 | 可空 | 默认值 | 键 | 说明 |
|---|---|---|---|---|---|
| id | bigint | 否 | — | PK、自增 | 主键 ID |
| order_id | bigint | 否 | — | FK→orders.id | 订单 ID |
| product_id | bigint | 否 | — | FK→product.id | 票种 ID |
| product_name | varchar(100) | 否 | — | — | 商品快照 |
| product_image | varchar(255) | 是 | NULL | — | 商品图片（下单快照） |
| price | decimal(10,2) | 否 | — | — | 下单时单价快照 |
| quantity | int | 否 | — | — | 数量 |
| subtotal | decimal(12,2) | 否 | — | — | 小计金额 |

## 表 25：payment（支付记录）

- **业务域**：交易域
- **表说明**：order_id 唯一索引实现支付幂等
- **数据库注释**：支付记录（order_id唯一实现幂等）

| 字段 | 类型 | 可空 | 默认值 | 键 | 说明 |
|---|---|---|---|---|---|
| id | bigint | 否 | — | PK、自增 | 主键 ID |
| order_id | bigint | 否 | — | FK→orders.id、UK | 订单 ID |
| pay_no | varchar(32) | 否 | — | UK | 支付流水号 |
| amount | decimal(12,2) | 否 | — | — | 支付金额 |
| pay_type | tinyint | 是 | 1 | — | 1支付宝 2微信 |
| status | tinyint | 否 | 1 | — | 1成功 2已退款 |
| pay_time | datetime | 否 | CURRENT_TIMESTAMP | — | 支付时间 |

## 表 26：refund（退款申请）

- **业务域**：交易域
- **表说明**：一笔订单同时只允许一条进行中或已通过的退款记录
- **数据库注释**：退款申请

| 字段 | 类型 | 可空 | 默认值 | 键 | 说明 |
|---|---|---|---|---|---|
| id | bigint | 否 | — | PK、自增 | 主键 ID |
| refund_no | varchar(32) | 否 | — | UK | 退款单号 |
| order_id | bigint | 否 | — | — | 订单 ID |
| user_id | bigint | 否 | — | — | 用户 ID |
| amount | decimal(12,2) | 否 | — | — | 退款金额 |
| reason | varchar(200) | 否 | — | — | 申请原因 |
| status | tinyint | 否 | 0 | — | 0待审核 1已退款 2已驳回 |
| reject_reason | varchar(200) | 是 | NULL | — | 驳回理由 |
| apply_time | datetime | 否 | — | — | — |
| audit_time | datetime | 是 | NULL | — | 审核时间 |
| audit_by | bigint | 是 | NULL | — | 审核人用户 ID |
| refund_time | datetime | 是 | NULL | — | — |

## 表 27：browse_history（浏览足迹）

- **业务域**：内容域
- **表说明**：一人一内容只留一条，重复访问更新最近时间并累加次数，列表不会重复刷屏
- **数据库注释**：浏览足迹

| 字段 | 类型 | 可空 | 默认值 | 键 | 说明 |
|---|---|---|---|---|---|
| id | bigint | 否 | — | PK、自增 | 主键 ID |
| user_id | bigint | 否 | — | UK（与 target_type、target_id 联合唯一） | 用户 ID |
| target_type | tinyint | 否 | — | UK | 1攻略 2景点 |
| target_id | bigint | 否 | — | UK | 目标内容 ID |
| visit_time | datetime | 否 | — | — | 最近一次访问时间 |
| visit_count | int | 否 | 1 | — | 累计访问次数 |
