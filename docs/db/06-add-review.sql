-- =============================================================
-- 06 评价体系（幂等，可重复执行）
-- 一单一票种仅可评价一次；评分直接决定景点平均分
-- =============================================================
USE travel_guide;

CREATE TABLE IF NOT EXISTS `review` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `order_id`      BIGINT       NOT NULL COMMENT '订单ID',
  `order_item_id` BIGINT       NOT NULL COMMENT '订单明细ID，唯一，防重复评价',
  `user_id`       BIGINT       NOT NULL COMMENT '用户ID',
  `spot_id`       BIGINT       NOT NULL COMMENT '景点ID（冗余，按景点聚合）',
  `product_id`    BIGINT       NOT NULL COMMENT '票种ID',
  `product_name`  VARCHAR(100) NOT NULL COMMENT '票种名称快照',
  `rating`        TINYINT      NOT NULL COMMENT '总评 1-5 星',
  `score_service` TINYINT      DEFAULT NULL COMMENT '服务评分 1-5',
  `score_value`   TINYINT      DEFAULT NULL COMMENT '性价比评分 1-5',
  `content`       VARCHAR(1000) DEFAULT NULL COMMENT '评价内容',
  `images`        VARCHAR(1200) DEFAULT NULL COMMENT '图片，逗号分隔，最多 6 张',
  `anonymous`     TINYINT      NOT NULL DEFAULT 0 COMMENT '是否匿名：0 否 / 1 是',
  `status`        TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1 显示 / 2 已隐藏',
  `reply`         VARCHAR(500) DEFAULT NULL COMMENT '官方回复',
  `reply_time`    DATETIME     DEFAULT NULL COMMENT '回复时间',
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评价时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_item` (`order_item_id`),
  KEY `idx_spot` (`spot_id`, `status`, `create_time`),
  KEY `idx_user` (`user_id`, `create_time`),
  KEY `idx_order` (`order_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '票种评价';

-- 景点表补评价数字段
SET @col := (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = 'scenic_spot' AND column_name = 'review_count');
SET @sql := IF(@col = 0,
  'ALTER TABLE scenic_spot ADD COLUMN review_count INT NOT NULL DEFAULT 0 COMMENT ''评价数'' AFTER rating',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SELECT '06-add-review.sql 执行完成' AS msg;
