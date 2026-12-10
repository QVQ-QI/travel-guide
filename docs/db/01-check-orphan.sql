-- =====================================================================
--  旅游攻略分享平台 - 外键前置检查：孤儿数据扫描
--  作用：添加物理外键前，确认子表中不存在指向父表不存在记录的数据
--        任何一项 result 不为 0 都必须先修复，否则 ADD CONSTRAINT 会失败
--  执行：mysql -uroot -p travel_guide < 01-check-orphan.sql
-- =====================================================================

USE travel_guide;

SELECT 'cart_item.user_id -> user' AS 检查项,
       (SELECT COUNT(*) FROM cart_item c LEFT JOIN user u ON u.id = c.user_id WHERE u.id IS NULL) AS 孤儿数
UNION ALL SELECT 'cart_item.product_id -> product',
       (SELECT COUNT(*) FROM cart_item c LEFT JOIN product p ON p.id = c.product_id WHERE p.id IS NULL)
UNION ALL SELECT 'collect_record.user_id -> user',
       (SELECT COUNT(*) FROM collect_record c LEFT JOIN user u ON u.id = c.user_id WHERE u.id IS NULL)
UNION ALL SELECT 'comment.guide_id -> guide',
       (SELECT COUNT(*) FROM comment c LEFT JOIN guide g ON g.id = c.guide_id WHERE g.id IS NULL)
UNION ALL SELECT 'comment.user_id -> user',
       (SELECT COUNT(*) FROM comment c LEFT JOIN user u ON u.id = c.user_id WHERE u.id IS NULL)
UNION ALL SELECT 'comment.parent_id -> comment (0 为顶级，不计)',
       (SELECT COUNT(*) FROM comment c LEFT JOIN comment p ON p.id = c.parent_id WHERE c.parent_id <> 0 AND p.id IS NULL)
UNION ALL SELECT 'guide.user_id -> user',
       (SELECT COUNT(*) FROM guide g LEFT JOIN user u ON u.id = g.user_id WHERE u.id IS NULL)
UNION ALL SELECT 'guide.category_id -> category',
       (SELECT COUNT(*) FROM guide g LEFT JOIN category c ON c.id = g.category_id WHERE g.category_id IS NOT NULL AND c.id IS NULL)
UNION ALL SELECT 'guide.destination_id -> destination',
       (SELECT COUNT(*) FROM guide g LEFT JOIN destination d ON d.id = g.destination_id WHERE g.destination_id IS NOT NULL AND d.id IS NULL)
UNION ALL SELECT 'guide.audit_by -> user',
       (SELECT COUNT(*) FROM guide g LEFT JOIN user u ON u.id = g.audit_by WHERE g.audit_by IS NOT NULL AND u.id IS NULL)
UNION ALL SELECT 'guide_image.guide_id -> guide',
       (SELECT COUNT(*) FROM guide_image gi LEFT JOIN guide g ON g.id = gi.guide_id WHERE g.id IS NULL)
UNION ALL SELECT 'guide_tag.guide_id -> guide',
       (SELECT COUNT(*) FROM guide_tag gt LEFT JOIN guide g ON g.id = gt.guide_id WHERE g.id IS NULL)
UNION ALL SELECT 'guide_tag.tag_id -> tag',
       (SELECT COUNT(*) FROM guide_tag gt LEFT JOIN tag t ON t.id = gt.tag_id WHERE t.id IS NULL)
UNION ALL SELECT 'like_record.user_id -> user',
       (SELECT COUNT(*) FROM like_record l LEFT JOIN user u ON u.id = l.user_id WHERE u.id IS NULL)
UNION ALL SELECT 'order_item.order_id -> orders',
       (SELECT COUNT(*) FROM order_item oi LEFT JOIN orders o ON o.id = oi.order_id WHERE o.id IS NULL)
UNION ALL SELECT 'order_item.product_id -> product',
       (SELECT COUNT(*) FROM order_item oi LEFT JOIN product p ON p.id = oi.product_id WHERE p.id IS NULL)
UNION ALL SELECT 'orders.user_id -> user',
       (SELECT COUNT(*) FROM orders o LEFT JOIN user u ON u.id = o.user_id WHERE u.id IS NULL)
UNION ALL SELECT 'payment.order_id -> orders',
       (SELECT COUNT(*) FROM payment pm LEFT JOIN orders o ON o.id = pm.order_id WHERE o.id IS NULL)
UNION ALL SELECT 'product.spot_id -> scenic_spot',
       (SELECT COUNT(*) FROM product p LEFT JOIN scenic_spot s ON s.id = p.spot_id WHERE p.spot_id IS NOT NULL AND s.id IS NULL)
UNION ALL SELECT 'scenic_spot.destination_id -> destination',
       (SELECT COUNT(*) FROM scenic_spot s LEFT JOIN destination d ON d.id = s.destination_id WHERE d.id IS NULL)
UNION ALL SELECT 'spot_image.spot_id -> scenic_spot',
       (SELECT COUNT(*) FROM spot_image si LEFT JOIN scenic_spot s ON s.id = si.spot_id WHERE s.id IS NULL)
UNION ALL SELECT 'user_role.user_id -> user',
       (SELECT COUNT(*) FROM user_role ur LEFT JOIN user u ON u.id = ur.user_id WHERE u.id IS NULL)
UNION ALL SELECT 'user_role.role_id -> role',
       (SELECT COUNT(*) FROM user_role ur LEFT JOIN role r ON r.id = ur.role_id WHERE r.id IS NULL);
