# 外键清单

| 子表 | 外键列 | 约束名 | 父表 | 父表列 | ON DELETE | ON UPDATE |
|---|---|---|---|---|---|---|
| cart_item | product_id | fk_cart_product | product | id | CASCADE | RESTRICT |
| cart_item | user_id | fk_cart_user | user | id | CASCADE | RESTRICT |
| collect_record | user_id | fk_collect_user | user | id | CASCADE | RESTRICT |
| comment | guide_id | fk_comment_guide | guide | id | CASCADE | RESTRICT |
| comment | user_id | fk_comment_user | user | id | CASCADE | RESTRICT |
| guide | audit_by | fk_guide_audit_by | user | id | SET NULL | RESTRICT |
| guide | category_id | fk_guide_category | category | id | SET NULL | RESTRICT |
| guide | destination_id | fk_guide_destination | destination | id | SET NULL | RESTRICT |
| guide | user_id | fk_guide_user | user | id | RESTRICT | RESTRICT |
| guide_image | guide_id | fk_guide_image_guide | guide | id | CASCADE | RESTRICT |
| guide_tag | guide_id | fk_guide_tag_guide | guide | id | CASCADE | RESTRICT |
| guide_tag | tag_id | fk_guide_tag_tag | tag | id | CASCADE | RESTRICT |
| like_record | user_id | fk_like_user | user | id | CASCADE | RESTRICT |
| order_item | order_id | fk_order_item_order | orders | id | CASCADE | RESTRICT |
| order_item | product_id | fk_order_item_product | product | id | RESTRICT | RESTRICT |
| orders | user_id | fk_orders_user | user | id | RESTRICT | RESTRICT |
| payment | order_id | fk_payment_order | orders | id | CASCADE | RESTRICT |
| product | spot_id | fk_product_spot | scenic_spot | id | SET NULL | RESTRICT |
| scenic_spot | destination_id | fk_spot_destination | destination | id | RESTRICT | RESTRICT |
| spot_image | spot_id | fk_spot_image_spot | scenic_spot | id | CASCADE | RESTRICT |
| user_role | role_id | fk_user_role_role | role | id | CASCADE | RESTRICT |
| user_role | user_id | fk_user_role_user | user | id | CASCADE | RESTRICT |

合计 **22** 个物理外键。


# 索引清单

| 表 | 索引名 | 列（按顺序） | 类型 | 索引方法 |
|---|---|---|---|---|
| cart_item | idx_cart_product | product_id | 普通 | BTREE |
| cart_item | PRIMARY | id | 唯一 | BTREE |
| cart_item | uk_cart | user_id,product_id | 唯一 | BTREE |
| category | PRIMARY | id | 唯一 | BTREE |
| collect_record | PRIMARY | id | 唯一 | BTREE |
| collect_record | uk_collect | user_id,target_type,target_id | 唯一 | BTREE |
| comment | idx_comment_guide | guide_id,parent_id | 普通 | BTREE |
| comment | idx_comment_user | user_id | 普通 | BTREE |
| comment | PRIMARY | id | 唯一 | BTREE |
| coupon | idx_coupon_status | status,end_time | 普通 | BTREE |
| coupon | PRIMARY | id | 唯一 | BTREE |
| destination | PRIMARY | id | 唯一 | BTREE |
| guide | fk_guide_audit_by | audit_by | 普通 | BTREE |
| guide | fk_guide_category | category_id | 普通 | BTREE |
| guide | fk_guide_destination | destination_id | 普通 | BTREE |
| guide | idx_guide_status | status,create_time | 普通 | BTREE |
| guide | idx_guide_user | user_id | 普通 | BTREE |
| guide | PRIMARY | id | 唯一 | BTREE |
| guide_image | idx_guide_image | guide_id | 普通 | BTREE |
| guide_image | PRIMARY | id | 唯一 | BTREE |
| guide_tag | idx_guide_tag_tag | tag_id | 普通 | BTREE |
| guide_tag | PRIMARY | id | 唯一 | BTREE |
| guide_tag | uk_guide_tag | guide_id,tag_id | 唯一 | BTREE |
| like_record | PRIMARY | id | 唯一 | BTREE |
| like_record | uk_like | user_id,target_type,target_id | 唯一 | BTREE |
| notification | idx_user_read | user_id,is_read,create_time | 普通 | BTREE |
| notification | idx_user_time | user_id,create_time | 普通 | BTREE |
| notification | PRIMARY | id | 唯一 | BTREE |
| order_item | idx_order_item | order_id | 普通 | BTREE |
| order_item | idx_order_item_product | product_id | 普通 | BTREE |
| order_item | PRIMARY | id | 唯一 | BTREE |
| orders | idx_order_user | user_id,status | 普通 | BTREE |
| orders | PRIMARY | id | 唯一 | BTREE |
| orders | uk_order_no | order_no | 唯一 | BTREE |
| payment | PRIMARY | id | 唯一 | BTREE |
| payment | uk_pay_no | pay_no | 唯一 | BTREE |
| payment | uk_payment_order | order_id | 唯一 | BTREE |
| product | idx_product_spot | spot_id,status | 普通 | BTREE |
| product | PRIMARY | id | 唯一 | BTREE |
| refund | idx_refund_order | order_id | 普通 | BTREE |
| refund | idx_refund_status | status,apply_time | 普通 | BTREE |
| refund | PRIMARY | id | 唯一 | BTREE |
| refund | uk_refund_no | refund_no | 唯一 | BTREE |
| report | idx_reporter | reporter_id,create_time | 普通 | BTREE |
| report | idx_status | status,create_time | 普通 | BTREE |
| report | idx_target | target_type,target_id | 普通 | BTREE |
| report | PRIMARY | id | 唯一 | BTREE |
| review | idx_order | order_id | 普通 | BTREE |
| review | idx_spot | spot_id,status,create_time | 普通 | BTREE |
| review | idx_user | user_id,create_time | 普通 | BTREE |
| review | PRIMARY | id | 唯一 | BTREE |
| review | uk_order_item | order_item_id | 唯一 | BTREE |
| role | PRIMARY | id | 唯一 | BTREE |
| role | uk_role_code | role_code | 唯一 | BTREE |
| scenic_spot | idx_spot_dest | destination_id,status | 普通 | BTREE |
| scenic_spot | PRIMARY | id | 唯一 | BTREE |
| spot_image | idx_spot_image | spot_id | 普通 | BTREE |
| spot_image | PRIMARY | id | 唯一 | BTREE |
| tag | PRIMARY | id | 唯一 | BTREE |
| tag | uk_tag_name | tag_name | 唯一 | BTREE |
| user | PRIMARY | id | 唯一 | BTREE |
| user | uk_email | email | 唯一 | BTREE |
| user | uk_phone | phone | 唯一 | BTREE |
| user | uk_username | username | 唯一 | BTREE |
| user_coupon | idx_uc_coupon | coupon_id | 普通 | BTREE |
| user_coupon | idx_uc_order | order_id | 普通 | BTREE |
| user_coupon | idx_uc_user | user_id,status | 普通 | BTREE |
| user_coupon | PRIMARY | id | 唯一 | BTREE |
| user_follow | idx_followee | followee_id,create_time | 普通 | BTREE |
| user_follow | PRIMARY | id | 唯一 | BTREE |
| user_follow | uk_follow | follower_id,followee_id | 唯一 | BTREE |
| user_role | idx_user_role_role | role_id | 普通 | BTREE |
| user_role | PRIMARY | id | 唯一 | BTREE |
| user_role | uk_user_role | user_id,role_id | 唯一 | BTREE |

合计 **74** 个索引（含主键）。