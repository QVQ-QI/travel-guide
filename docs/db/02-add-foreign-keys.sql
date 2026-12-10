-- =====================================================================
--  旅游攻略分享平台 - 物理外键约束脚本
--  数据库：travel_guide    字符集：utf8mb4
--  说明：
--    1. 本脚本可重复执行（已存在同名外键时自动跳过）
--    2. 执行前请先运行 01-check-orphan.sql 确认无孤儿数据
--    3. like_record / collect_record 的 target_id 为多态关联，不建物理外键
--    4. category.parent_id / comment.parent_id 使用 0 表示根节点，不建自引用外键
--  执行：mysql -uroot -p travel_guide < 02-add-foreign-keys.sql
-- =====================================================================

USE travel_guide;

-- ---------------------------------------------------------------------
-- 0. 前置：修正指向已不存在父评论的孤儿数据（0 表示顶级评论）
-- ---------------------------------------------------------------------
UPDATE comment c
  LEFT JOIN comment p ON p.id = c.parent_id
SET c.parent_id = 0
WHERE c.parent_id <> 0 AND p.id IS NULL;

-- ---------------------------------------------------------------------
-- 1. 为外键列补齐索引（组合索引左前缀不能覆盖的列）
--    MySQL 加外键时会自动建索引，这里显式建以保持命名规范
-- ---------------------------------------------------------------------
SET @sql = (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE cart_item ADD INDEX idx_cart_product (product_id)',
    'DO 0') FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 'cart_item' AND index_name = 'idx_cart_product');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql = (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE guide_tag ADD INDEX idx_guide_tag_tag (tag_id)',
    'DO 0') FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 'guide_tag' AND index_name = 'idx_guide_tag_tag');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql = (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE user_role ADD INDEX idx_user_role_role (role_id)',
    'DO 0') FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 'user_role' AND index_name = 'idx_user_role_role');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql = (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE comment ADD INDEX idx_comment_user (user_id)',
    'DO 0') FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 'comment' AND index_name = 'idx_comment_user');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql = (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE order_item ADD INDEX idx_order_item_product (product_id)',
    'DO 0') FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 'order_item' AND index_name = 'idx_order_item_product');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- ---------------------------------------------------------------------
-- 2. 外键定义（用存储过程实现"存在则跳过"，保证幂等）
-- ---------------------------------------------------------------------
DROP PROCEDURE IF EXISTS sp_add_fk;

DELIMITER $$
CREATE PROCEDURE sp_add_fk(
    IN p_table    VARCHAR(64),
    IN p_fk_name  VARCHAR(64),
    IN p_column   VARCHAR(64),
    IN p_ref_table VARCHAR(64),
    IN p_ref_column VARCHAR(64),
    IN p_on_delete VARCHAR(20)
)
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.table_constraints
        WHERE constraint_schema = DATABASE()
          AND table_name = p_table
          AND constraint_name = p_fk_name
          AND constraint_type = 'FOREIGN KEY'
    ) THEN
        SET @ddl = CONCAT(
            'ALTER TABLE `', p_table, '`',
            ' ADD CONSTRAINT `', p_fk_name, '`',
            ' FOREIGN KEY (`', p_column, '`)',
            ' REFERENCES `', p_ref_table, '` (`', p_ref_column, '`)',
            ' ON DELETE ', p_on_delete,
            ' ON UPDATE RESTRICT'
        );
        PREPARE stmt FROM @ddl;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END$$
DELIMITER ;

-- ---------- 用户与权限域 ----------
CALL sp_add_fk('user_role', 'fk_user_role_user', 'user_id', 'user', 'id', 'CASCADE');
CALL sp_add_fk('user_role', 'fk_user_role_role', 'role_id', 'role', 'id', 'CASCADE');

-- ---------- 内容域（攻略 / 评论 / 互动） ----------
CALL sp_add_fk('guide',        'fk_guide_user',        'user_id',        'user',        'id', 'RESTRICT');
CALL sp_add_fk('guide',        'fk_guide_category',    'category_id',    'category',    'id', 'SET NULL');
CALL sp_add_fk('guide',        'fk_guide_destination', 'destination_id', 'destination', 'id', 'SET NULL');
CALL sp_add_fk('guide',        'fk_guide_audit_by',    'audit_by',       'user',        'id', 'SET NULL');
CALL sp_add_fk('guide_image',  'fk_guide_image_guide', 'guide_id',       'guide',       'id', 'CASCADE');
CALL sp_add_fk('guide_tag',    'fk_guide_tag_guide',   'guide_id',       'guide',       'id', 'CASCADE');
CALL sp_add_fk('guide_tag',    'fk_guide_tag_tag',     'tag_id',         'tag',         'id', 'CASCADE');
CALL sp_add_fk('comment',      'fk_comment_guide',     'guide_id',       'guide',       'id', 'CASCADE');
CALL sp_add_fk('comment',      'fk_comment_user',      'user_id',        'user',        'id', 'CASCADE');
CALL sp_add_fk('like_record',  'fk_like_user',         'user_id',        'user',        'id', 'CASCADE');
CALL sp_add_fk('collect_record', 'fk_collect_user',    'user_id',        'user',        'id', 'CASCADE');

-- ---------- 资源域（目的地 / 景点 / 票种） ----------
CALL sp_add_fk('scenic_spot',  'fk_spot_destination',  'destination_id', 'destination', 'id', 'RESTRICT');
CALL sp_add_fk('spot_image',   'fk_spot_image_spot',   'spot_id',        'scenic_spot', 'id', 'CASCADE');
CALL sp_add_fk('product',      'fk_product_spot',      'spot_id',        'scenic_spot', 'id', 'SET NULL');

-- ---------- 交易域（购物车 / 订单 / 支付） ----------
CALL sp_add_fk('cart_item',    'fk_cart_user',         'user_id',        'user',        'id', 'CASCADE');
CALL sp_add_fk('cart_item',    'fk_cart_product',      'product_id',     'product',     'id', 'CASCADE');
CALL sp_add_fk('orders',       'fk_orders_user',       'user_id',        'user',        'id', 'RESTRICT');
CALL sp_add_fk('order_item',   'fk_order_item_order',  'order_id',       'orders',      'id', 'CASCADE');
CALL sp_add_fk('order_item',   'fk_order_item_product','product_id',     'product',     'id', 'RESTRICT');
CALL sp_add_fk('payment',      'fk_payment_order',     'order_id',       'orders',      'id', 'CASCADE');

DROP PROCEDURE IF EXISTS sp_add_fk;

-- ---------------------------------------------------------------------
-- 3. 校验：列出库中所有外键
-- ---------------------------------------------------------------------
SELECT
    kcu.TABLE_NAME              AS 子表,
    kcu.COLUMN_NAME             AS 外键列,
    kcu.CONSTRAINT_NAME         AS 约束名,
    kcu.REFERENCED_TABLE_NAME   AS 父表,
    kcu.REFERENCED_COLUMN_NAME  AS 父表列,
    rc.DELETE_RULE              AS 删除策略
FROM information_schema.KEY_COLUMN_USAGE kcu
JOIN information_schema.REFERENTIAL_CONSTRAINTS rc
  ON rc.CONSTRAINT_NAME = kcu.CONSTRAINT_NAME
 AND rc.CONSTRAINT_SCHEMA = kcu.TABLE_SCHEMA
WHERE kcu.TABLE_SCHEMA = DATABASE()
  AND kcu.REFERENCED_TABLE_NAME IS NOT NULL
ORDER BY kcu.TABLE_NAME, kcu.COLUMN_NAME;
