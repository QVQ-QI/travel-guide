-- =============================================================
-- 优惠券 + 退款
-- 2026-11-19
-- =============================================================
SET NAMES utf8mb4;
USE travel_guide;

-- ------------------------------------------------------------
-- 优惠券模板：后台发券，用户到领券中心领取
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `coupon` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(60) NOT NULL COMMENT '券名',
  `type` tinyint NOT NULL DEFAULT '1' COMMENT '1满减 2折扣',
  `threshold` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '使用门槛，0为无门槛',
  `discount_value` decimal(12,2) NOT NULL COMMENT '满减金额，或折扣率(0.85 表示 8.5 折)',
  `max_discount` decimal(12,2) DEFAULT NULL COMMENT '折扣券最高减免，NULL 不封顶',
  `scope` tinyint NOT NULL DEFAULT '0' COMMENT '0全场 1指定景点',
  `scope_id` bigint DEFAULT NULL COMMENT '指定景点ID',
  `total` int NOT NULL DEFAULT '0' COMMENT '发行量，0 表示不限量',
  `taken` int NOT NULL DEFAULT '0' COMMENT '已领取数量',
  `per_user` int NOT NULL DEFAULT '1' COMMENT '每人限领张数',
  `start_time` datetime NOT NULL COMMENT '可领取开始时间',
  `end_time` datetime NOT NULL COMMENT '券到期时间',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '1可领 0停发',
  `remark` varchar(200) DEFAULT NULL COMMENT '使用说明',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_coupon_status` (`status`,`end_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='优惠券模板';

-- ------------------------------------------------------------
-- 用户领取的券：一行 = 一张券
-- 不加 (user_id,coupon_id) 唯一索引，因为 per_user 允许领多张
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `user_coupon` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `coupon_id` bigint NOT NULL,
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '0未使用 1已使用 2已过期',
  `order_id` bigint DEFAULT NULL COMMENT '抵扣的订单，取消/退款时解绑',
  `receive_time` datetime NOT NULL,
  `use_time` datetime DEFAULT NULL,
  `expire_time` datetime NOT NULL COMMENT '到期时间，冗余自模板',
  PRIMARY KEY (`id`),
  KEY `idx_uc_user` (`user_id`,`status`),
  KEY `idx_uc_coupon` (`coupon_id`),
  KEY `idx_uc_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户优惠券';

-- ------------------------------------------------------------
-- 退款申请：一笔订单同时只允许一条进行中/已通过的记录
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `refund` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `refund_no` varchar(32) NOT NULL COMMENT '退款单号',
  `order_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `amount` decimal(12,2) NOT NULL COMMENT '退款金额',
  `reason` varchar(200) NOT NULL COMMENT '申请原因',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '0待审核 1已退款 2已驳回',
  `reject_reason` varchar(200) DEFAULT NULL COMMENT '驳回理由',
  `apply_time` datetime NOT NULL,
  `audit_time` datetime DEFAULT NULL,
  `audit_by` bigint DEFAULT NULL,
  `refund_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_refund_no` (`refund_no`),
  KEY `idx_refund_order` (`order_id`),
  KEY `idx_refund_status` (`status`,`apply_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='退款申请';

-- ------------------------------------------------------------
-- 订单：记录用了哪张券，状态增加「已退款」
-- ------------------------------------------------------------
ALTER TABLE `orders`
  ADD COLUMN `coupon_id` bigint DEFAULT NULL COMMENT '使用的用户券ID' AFTER `discount_amount`,
  MODIFY COLUMN `status` tinyint NOT NULL DEFAULT '0' COMMENT '0待支付 1已支付 2已取消 3已使用 4已退款';

ALTER TABLE `payment`
  MODIFY COLUMN `status` tinyint NOT NULL DEFAULT '1' COMMENT '1成功 2已退款';
