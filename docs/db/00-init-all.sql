-- =============================================================
-- 旅游攻略分享平台 —— 一键建库脚本（全量）
-- -------------------------------------------------------------
-- 适用：MySQL 8.x
-- 内容：创建数据库 travel_guide + 27 张表结构 + 演示数据
-- 执行方式（二选一）：
--   1) 命令行：
--      mysql --default-character-set=utf8mb4 -uroot -p < 00-init-all.sql
--   2) Navicat / MySQL Workbench / DataGrip：打开本文件，全选执行
--
-- 说明：本脚本会先 DROP 同名表再重建，可重复执行；
--       执行后数据库恢复为干净的演示状态（含演示账号与示例数据）。
-- =============================================================

CREATE DATABASE IF NOT EXISTS `travel_guide`
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

USE `travel_guide`;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- =============================================================
-- 第一部分：表结构（27 张表）
-- =============================================================


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;
DROP TABLE IF EXISTS `browse_history`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `browse_history` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `target_type` tinyint NOT NULL COMMENT '类型：1攻略 2景点',
  `target_id` bigint NOT NULL COMMENT '目标ID',
  `visit_time` datetime NOT NULL COMMENT '最近一次访问时间',
  `visit_count` int NOT NULL DEFAULT '1' COMMENT '累计访问次数',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_target` (`user_id`,`target_type`,`target_id`),
  KEY `idx_user_time` (`user_id`,`visit_time`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='浏览足迹';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `cart_item`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `cart_item` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `product_id` bigint NOT NULL,
  `quantity` int NOT NULL DEFAULT '1',
  `selected` tinyint NOT NULL DEFAULT '1',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cart` (`user_id`,`product_id`),
  KEY `idx_cart_product` (`product_id`),
  CONSTRAINT `fk_cart_product` FOREIGN KEY (`product_id`) REFERENCES `product` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_cart_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB AUTO_INCREMENT=122 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='购物车';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `category`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `category` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_name` varchar(50) NOT NULL,
  `parent_id` bigint NOT NULL DEFAULT '0',
  `sort_order` int NOT NULL DEFAULT '0',
  `status` tinyint NOT NULL DEFAULT '1',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=65 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='攻略分类';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `collect_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `collect_record` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `target_type` tinyint NOT NULL COMMENT '1攻略 2景点',
  `target_id` bigint NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_collect` (`user_id`,`target_type`,`target_id`),
  CONSTRAINT `fk_collect_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB AUTO_INCREMENT=104 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='收藏记录';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `comment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `comment` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `guide_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `parent_id` bigint NOT NULL DEFAULT '0',
  `content` varchar(500) NOT NULL,
  `like_count` int NOT NULL DEFAULT '0',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '0正常 1删除',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_comment_guide` (`guide_id`,`parent_id`),
  KEY `idx_comment_user` (`user_id`),
  CONSTRAINT `fk_comment_guide` FOREIGN KEY (`guide_id`) REFERENCES `guide` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_comment_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB AUTO_INCREMENT=120 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='评论表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `coupon`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `coupon` (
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
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='优惠券模板';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `destination`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `destination` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(50) NOT NULL,
  `province` varchar(30) DEFAULT NULL,
  `city` varchar(30) DEFAULT NULL,
  `description` text,
  `cover_image` varchar(255) DEFAULT NULL,
  `hot_level` int NOT NULL DEFAULT '0',
  `status` tinyint NOT NULL DEFAULT '1',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=52 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='目的地表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `guide`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `guide` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `category_id` bigint DEFAULT NULL,
  `destination_id` bigint DEFAULT NULL,
  `title` varchar(120) NOT NULL,
  `summary` varchar(300) DEFAULT NULL,
  `content` longtext NOT NULL,
  `cover_image` varchar(255) DEFAULT NULL,
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '0草稿 1待审 2通过 3驳回 4下架',
  `is_top` tinyint NOT NULL DEFAULT '0',
  `is_essence` tinyint NOT NULL DEFAULT '0',
  `view_count` int NOT NULL DEFAULT '0',
  `like_count` int NOT NULL DEFAULT '0',
  `collect_count` int NOT NULL DEFAULT '0',
  `comment_count` int NOT NULL DEFAULT '0',
  `audit_by` bigint DEFAULT NULL,
  `audit_time` datetime DEFAULT NULL,
  `audit_remark` varchar(300) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_guide_status` (`status`,`create_time`),
  KEY `idx_guide_user` (`user_id`),
  KEY `fk_guide_category` (`category_id`),
  KEY `fk_guide_destination` (`destination_id`),
  KEY `fk_guide_audit_by` (`audit_by`),
  CONSTRAINT `fk_guide_audit_by` FOREIGN KEY (`audit_by`) REFERENCES `user` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT,
  CONSTRAINT `fk_guide_category` FOREIGN KEY (`category_id`) REFERENCES `category` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT,
  CONSTRAINT `fk_guide_destination` FOREIGN KEY (`destination_id`) REFERENCES `destination` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT,
  CONSTRAINT `fk_guide_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB AUTO_INCREMENT=119 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='攻略表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `guide_image`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `guide_image` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `guide_id` bigint NOT NULL,
  `image_url` varchar(255) NOT NULL,
  `sort_order` int NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_guide_image` (`guide_id`),
  CONSTRAINT `fk_guide_image_guide` FOREIGN KEY (`guide_id`) REFERENCES `guide` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB AUTO_INCREMENT=127 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='攻略图片';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `guide_tag`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `guide_tag` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `guide_id` bigint NOT NULL,
  `tag_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_guide_tag` (`guide_id`,`tag_id`),
  KEY `idx_guide_tag_tag` (`tag_id`),
  CONSTRAINT `fk_guide_tag_guide` FOREIGN KEY (`guide_id`) REFERENCES `guide` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_guide_tag_tag` FOREIGN KEY (`tag_id`) REFERENCES `tag` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB AUTO_INCREMENT=109 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='攻略标签关联';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `like_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `like_record` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `target_type` tinyint NOT NULL COMMENT '1攻略 2景点 3评论',
  `target_id` bigint NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_like` (`user_id`,`target_type`,`target_id`),
  CONSTRAINT `fk_like_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB AUTO_INCREMENT=116 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='点赞记录';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `notification`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `notification` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT '接收者',
  `actor_id` bigint DEFAULT NULL COMMENT '触发者，系统消息为空',
  `type` varchar(20) NOT NULL COMMENT 'LIKE 点赞 / COMMENT 评论 / REPLY 回复 / FOLLOW 关注 / AUDIT 审核 / REVIEW 评价回复',
  `title` varchar(100) NOT NULL COMMENT '消息标题',
  `content` varchar(500) DEFAULT NULL COMMENT '正文内容',
  `target_type` varchar(20) DEFAULT NULL COMMENT 'GUIDE / SPOT / USER / REVIEW',
  `target_id` bigint DEFAULT NULL COMMENT '目标 ID（多态关联）',
  `is_read` tinyint NOT NULL DEFAULT '0' COMMENT '0 未读 1 已读',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_read` (`user_id`,`is_read`,`create_time`) COMMENT '鏈??鏁扮粺璁′笌鍒楄〃鍏辩敤',
  KEY `idx_user_time` (`user_id`,`create_time`)
) ENGINE=InnoDB AUTO_INCREMENT=77 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='站内消息通知';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `order_item`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `order_item` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `order_id` bigint NOT NULL,
  `product_id` bigint NOT NULL,
  `product_name` varchar(100) NOT NULL COMMENT '商品快照',
  `product_image` varchar(255) DEFAULT NULL,
  `price` decimal(10,2) NOT NULL COMMENT '下单时单价快照',
  `quantity` int NOT NULL,
  `subtotal` decimal(12,2) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_order_item` (`order_id`),
  KEY `idx_order_item_product` (`product_id`),
  CONSTRAINT `fk_order_item_order` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_order_item_product` FOREIGN KEY (`product_id`) REFERENCES `product` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB AUTO_INCREMENT=312 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单明细';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `orders`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `orders` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `order_no` varchar(32) NOT NULL,
  `user_id` bigint NOT NULL,
  `total_amount` decimal(12,2) NOT NULL,
  `discount_amount` decimal(12,2) NOT NULL DEFAULT '0.00',
  `coupon_id` bigint DEFAULT NULL COMMENT '使用的用户券ID',
  `pay_amount` decimal(12,2) NOT NULL,
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '0待支付 1已支付 2已取消 3已使用 4已退款',
  `close_reason` varchar(20) DEFAULT NULL COMMENT '关闭原因 USER/TIMEOUT/ADMIN',
  `receiver_name` varchar(50) DEFAULT NULL,
  `receiver_phone` varchar(20) DEFAULT NULL,
  `travel_date` date DEFAULT NULL COMMENT '出行日期',
  `remark` varchar(300) DEFAULT NULL,
  `pay_type` tinyint DEFAULT NULL COMMENT '1支付宝 2微信',
  `pay_time` datetime DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_order_user` (`user_id`,`status`),
  CONSTRAINT `fk_orders_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB AUTO_INCREMENT=308 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `payment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `payment` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `order_id` bigint NOT NULL,
  `pay_no` varchar(32) NOT NULL,
  `amount` decimal(12,2) NOT NULL,
  `pay_type` tinyint DEFAULT '1' COMMENT '1支付宝 2微信',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '1成功 2已退款',
  `pay_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pay_no` (`pay_no`),
  UNIQUE KEY `uk_payment_order` (`order_id`),
  CONSTRAINT `fk_payment_order` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB AUTO_INCREMENT=306 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='支付记录（order_id唯一实现幂等）';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `product`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `product` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `product_type` tinyint NOT NULL COMMENT '1门票 2联票 3讲解 4景区交通',
  `name` varchar(100) NOT NULL,
  `spot_id` bigint DEFAULT NULL,
  `description` text,
  `cover_image` varchar(255) DEFAULT NULL,
  `price` decimal(10,2) NOT NULL,
  `original_price` decimal(10,2) DEFAULT NULL,
  `stock` int NOT NULL DEFAULT '0',
  `sales` int NOT NULL DEFAULT '0',
  `use_rule` varchar(300) DEFAULT NULL COMMENT '使用说明',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '0下架 1上架',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_product_spot` (`spot_id`,`status`),
  CONSTRAINT `fk_product_spot` FOREIGN KEY (`spot_id`) REFERENCES `scenic_spot` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE=InnoDB AUTO_INCREMENT=103 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='票种产品表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `refund`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `refund` (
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
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='退款申请';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `report`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `report` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `kind` tinyint NOT NULL DEFAULT '1' COMMENT '类型：1举报 2申诉',
  `reporter_id` bigint NOT NULL COMMENT '举报人/申诉人',
  `target_type` varchar(16) COLLATE utf8mb4_general_ci NOT NULL COMMENT '对象类型：GUIDE/COMMENT/USER',
  `target_id` bigint NOT NULL COMMENT '对象ID',
  `reason_type` varchar(24) COLLATE utf8mb4_general_ci NOT NULL COMMENT '原因分类：广告营销/内容抄袭/…',
  `reason` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '补充说明',
  `snapshot` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '提交时的内容快照，对象被删后仍可回看',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态：0待处理 1成立 2驳回',
  `action` varchar(16) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '处置动作：NONE/HIDE/OFFLINE/DISABLE',
  `handle_remark` varchar(300) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '处理备注（发给举报人/申诉人）',
  `handler_id` bigint DEFAULT NULL COMMENT '处理人',
  `handle_time` datetime DEFAULT NULL COMMENT '处理时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
  PRIMARY KEY (`id`),
  KEY `idx_status` (`status`,`create_time`),
  KEY `idx_target` (`target_type`,`target_id`),
  KEY `idx_reporter` (`reporter_id`,`create_time`)
) ENGINE=InnoDB AUTO_INCREMENT=100 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='举报与申诉';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `review`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `review` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `order_id` bigint NOT NULL COMMENT '订单ID',
  `order_item_id` bigint NOT NULL COMMENT '订单明细ID，唯一，防重复评价',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `spot_id` bigint NOT NULL COMMENT '景点ID（冗余，按景点聚合）',
  `product_id` bigint NOT NULL COMMENT '票种ID',
  `product_name` varchar(100) NOT NULL COMMENT '票种名称快照',
  `rating` tinyint NOT NULL COMMENT '总评 1-5 星',
  `score_service` tinyint DEFAULT NULL COMMENT '服务评分 1-5',
  `score_value` tinyint DEFAULT NULL COMMENT '性价比评分 1-5',
  `content` varchar(1000) DEFAULT NULL COMMENT '评价内容',
  `images` varchar(1200) DEFAULT NULL COMMENT '图片，逗号分隔，最多 6 张',
  `anonymous` tinyint NOT NULL DEFAULT '0' COMMENT '是否匿名：0 否 / 1 是',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：1 显示 / 2 已隐藏',
  `reply` varchar(500) DEFAULT NULL COMMENT '官方回复',
  `reply_time` datetime DEFAULT NULL COMMENT '回复时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评价时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_item` (`order_item_id`),
  KEY `idx_spot` (`spot_id`,`status`,`create_time`),
  KEY `idx_user` (`user_id`,`create_time`),
  KEY `idx_order` (`order_id`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='票种评价';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `role` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `role_name` varchar(50) NOT NULL COMMENT '角色名称',
  `role_code` varchar(30) NOT NULL COMMENT '角色编码 USER/ADMIN',
  `description` varchar(200) DEFAULT NULL,
  `status` tinyint NOT NULL DEFAULT '1',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_code` (`role_code`)
) ENGINE=InnoDB AUTO_INCREMENT=52 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `scenic_spot`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `scenic_spot` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `destination_id` bigint NOT NULL,
  `name` varchar(50) NOT NULL,
  `description` text,
  `cover_image` varchar(255) DEFAULT NULL,
  `address` varchar(200) DEFAULT NULL,
  `longitude` decimal(10,6) DEFAULT NULL,
  `latitude` decimal(10,6) DEFAULT NULL,
  `open_time` varchar(100) DEFAULT NULL,
  `ticket_price` decimal(10,2) DEFAULT NULL,
  `rating` decimal(3,1) DEFAULT '5.0',
  `review_count` int NOT NULL DEFAULT '0' COMMENT '评价数',
  `view_count` int NOT NULL DEFAULT '0',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '0下架 1上架',
  PRIMARY KEY (`id`),
  KEY `idx_spot_dest` (`destination_id`,`status`),
  CONSTRAINT `fk_spot_destination` FOREIGN KEY (`destination_id`) REFERENCES `destination` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB AUTO_INCREMENT=103 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='景点表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `spot_image`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `spot_image` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `spot_id` bigint NOT NULL,
  `image_url` varchar(255) NOT NULL,
  `sort_order` int NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_spot_image` (`spot_id`),
  CONSTRAINT `fk_spot_image_spot` FOREIGN KEY (`spot_id`) REFERENCES `scenic_spot` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB AUTO_INCREMENT=31 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='景点图片';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `tag`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tag` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `tag_name` varchar(50) NOT NULL,
  `status` tinyint NOT NULL DEFAULT '1',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tag_name` (`tag_name`)
) ENGINE=InnoDB AUTO_INCREMENT=60 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='标签表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `username` varchar(50) NOT NULL COMMENT '登录账号',
  `password` varchar(128) NOT NULL COMMENT 'BCrypt 加密密码',
  `nickname` varchar(50) DEFAULT NULL,
  `avatar` varchar(255) DEFAULT NULL,
  `phone` varchar(20) DEFAULT NULL,
  `email` varchar(100) DEFAULT NULL,
  `gender` tinyint DEFAULT '0' COMMENT '0未知 1男 2女',
  `birthday` date DEFAULT NULL,
  `signature` varchar(200) DEFAULT NULL,
  `follower_count` int NOT NULL DEFAULT '0' COMMENT '粉丝数',
  `following_count` int NOT NULL DEFAULT '0' COMMENT '关注数',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '0禁用 1正常',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT NULL,
  `last_login_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  UNIQUE KEY `uk_phone` (`phone`),
  UNIQUE KEY `uk_email` (`email`)
) ENGINE=InnoDB AUTO_INCREMENT=303 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `user_coupon`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_coupon` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `coupon_id` bigint NOT NULL,
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '0未使用 1已使用 2已过期',
  `order_id` bigint DEFAULT NULL COMMENT '抵扣的订单，取消/退款时解绑',
  `receive_time` datetime NOT NULL COMMENT '领取时间',
  `use_time` datetime DEFAULT NULL COMMENT '使用时间',
  `expire_time` datetime NOT NULL COMMENT '到期时间，冗余自模板',
  PRIMARY KEY (`id`),
  KEY `idx_uc_user` (`user_id`,`status`),
  KEY `idx_uc_coupon` (`coupon_id`),
  KEY `idx_uc_order` (`order_id`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户优惠券';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `user_follow`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_follow` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `follower_id` bigint NOT NULL COMMENT '关注者（粉丝）',
  `followee_id` bigint NOT NULL COMMENT '被关注者（作者）',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_follow` (`follower_id`,`followee_id`) COMMENT '鍚屼竴瀵瑰叧绯诲彧鑳芥湁涓?潯锛屽ぉ鐒堕槻閲嶅?鍏虫敞',
  KEY `idx_followee` (`followee_id`,`create_time`)
) ENGINE=InnoDB AUTO_INCREMENT=25 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户关注关系';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `user_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_role` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `role_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_role` (`user_id`,`role_id`),
  KEY `idx_user_role_role` (`role_id`),
  CONSTRAINT `fk_user_role_role` FOREIGN KEY (`role_id`) REFERENCES `role` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_user_role_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB AUTO_INCREMENT=105 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户角色关联';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;


-- =============================================================
-- 第二部分：演示数据
-- =============================================================


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

/*!40000 ALTER TABLE `browse_history` DISABLE KEYS */;
INSERT INTO `browse_history` (`id`, `user_id`, `target_type`, `target_id`, `visit_time`, `visit_count`) VALUES (1,4,1,2,'2026-11-18 22:17:04',1),(2,4,1,3,'2026-11-17 22:17:04',1),(3,4,1,5,'2026-11-15 20:17:04',1),(4,4,1,1,'2026-11-19 21:17:04',1),(8,4,2,1,'2026-11-19 16:17:04',2),(9,4,2,2,'2026-11-18 18:17:04',3);
/*!40000 ALTER TABLE `browse_history` ENABLE KEYS */;

/*!40000 ALTER TABLE `cart_item` DISABLE KEYS */;
INSERT INTO `cart_item` (`id`, `user_id`, `product_id`, `quantity`, `selected`, `create_time`) VALUES (161,4,2,2,1,'2026-11-19 00:18:57'),(162,4,8,1,1,'2026-11-19 00:18:57');
/*!40000 ALTER TABLE `cart_item` ENABLE KEYS */;

/*!40000 ALTER TABLE `category` DISABLE KEYS */;
INSERT INTO `category` (`id`, `category_name`, `parent_id`, `sort_order`, `status`) VALUES (1,'自然风光',0,1,1),(2,'人文古迹',0,2,1),(3,'美食探店',0,3,1),(4,'亲子出游',0,4,1);
/*!40000 ALTER TABLE `category` ENABLE KEYS */;

/*!40000 ALTER TABLE `collect_record` DISABLE KEYS */;
INSERT INTO `collect_record` (`id`, `user_id`, `target_type`, `target_id`, `create_time`) VALUES (1,4,1,1,'2026-11-18 00:03:01'),(2,4,1,2,'2026-11-11 08:32:00'),(3,4,1,3,'2026-11-13 10:22:00'),(4,4,2,5,'2026-11-14 09:10:00');
/*!40000 ALTER TABLE `collect_record` ENABLE KEYS */;

/*!40000 ALTER TABLE `comment` DISABLE KEYS */;
INSERT INTO `comment` (`id`, `guide_id`, `user_id`, `parent_id`, `content`, `like_count`, `status`, `create_time`) VALUES (1,1,4,0,'写得实用，收藏了',0,0,'2026-11-18 00:03:07'),(2,2,4,0,'刚去过，早上去真的对了！',8,0,'2026-11-11 08:30:00'),(3,2,4,0,'谢谢分享，周六就去',2,0,'2026-11-11 09:12:00'),(4,3,4,0,'月亮产房的熊猫宝宝太可爱了',15,0,'2026-11-13 10:20:00'),(5,3,4,0,'请问需要提前多久预约？',3,0,'2026-11-13 11:05:00'),(109,5,300,0,'想去这几家店！求老板微信，加我 vx：meishi2026 发你详细地址～',0,0,'2026-11-16 19:42:46'),(110,2,301,0,'写得什么乱七八糟的，这种水平也敢发出来？',0,1,'2026-11-13 19:42:46'),(111,1,300,0,'断桥早上六点确实没人，我拍了半小时照片',3,0,'2026-11-18 19:29:18'),(112,1,301,0,'请问灵隐寺和西湖一天跑得完吗？',1,0,'2026-11-18 14:29:18'),(113,1,302,0,'收藏了，下个月去杭州就按这个路线走',2,0,'2026-11-18 09:29:18'),(114,1,52,0,'西湖游船值得坐，尤其傍晚那一班，雷峰塔方向光线最好',4,0,'2026-11-18 01:29:18'),(118,3,300,0,'月亮产房几点去人最少？带孩子怕排队',1,0,'2026-11-18 05:29:18'),(127,3,4,0,'【自动化测试】越权删除校验用，稍后清理',0,1,'2026-11-19 22:39:18'),(155,3,4,0,'【自动化测试】越权删除校验用，稍后清理',0,1,'2026-11-20 00:09:37'),(156,3,4,0,'【自动化测试】越权删除校验用，稍后清理',0,1,'2026-11-20 00:10:22'),(157,3,4,0,'【自动化测试】越权删除校验用，稍后清理',0,1,'2026-11-20 00:11:02'),(158,3,4,0,'【自动化测试】越权删除校验用，稍后清理',0,1,'2026-11-20 00:11:54');
/*!40000 ALTER TABLE `comment` ENABLE KEYS */;

/*!40000 ALTER TABLE `coupon` DISABLE KEYS */;
INSERT INTO `coupon` (`id`, `name`, `type`, `threshold`, `discount_value`, `max_discount`, `scope`, `scope_id`, `total`, `taken`, `per_user`, `start_time`, `end_time`, `status`, `remark`, `create_time`) VALUES (1,'新人首单券',1,0.00,10.00,NULL,0,NULL,1000,0,1,'2026-11-12 19:12:49','2027-01-18 19:12:49',1,'新用户专享，全场通用，无门槛','2026-11-19 19:12:49'),(2,'春日踏青券',1,200.00,30.00,NULL,0,NULL,500,1,2,'2026-11-16 19:12:49','2026-12-19 19:12:49',1,'全场通用，每单限用一张','2026-11-19 19:12:49'),(3,'西湖畅游折扣券',2,100.00,0.85,50.00,1,1,300,1,1,'2026-11-17 19:12:49','2026-12-09 19:12:49',1,'仅限西湖景区票种，最高减 50 元','2026-11-19 19:12:49'),(4,'周末专享券',1,300.00,50.00,NULL,0,NULL,200,0,1,'2026-11-18 19:12:49','2026-12-03 19:12:49',1,'满 300 减 50，周末出行更划算','2026-11-19 19:12:49'),(5,'灵隐祈福券',1,120.00,20.00,NULL,1,2,200,0,1,'2026-11-19 19:12:49','2027-01-03 19:12:49',1,'仅限灵隐寺景区票种','2026-11-19 19:12:49'),(6,'夏日早鸟券',1,100.00,20.00,NULL,0,NULL,100,1,1,'2026-10-10 19:12:49','2026-11-16 19:12:49',1,'已结束的历史活动，用于演示过期券','2026-10-10 19:12:49');
/*!40000 ALTER TABLE `coupon` ENABLE KEYS */;

/*!40000 ALTER TABLE `destination` DISABLE KEYS */;
INSERT INTO `destination` (`id`, `name`, `province`, `city`, `description`, `cover_image`, `hot_level`, `status`) VALUES (1,'杭州','浙江省','杭州市','西湖风光与江南园林之城','/uploads/dest-hangzhou.jpg',5,1),(2,'三亚','海南省','三亚市','热带海滨度假胜地','/uploads/dest-sanya.jpg',4,1),(3,'成都','四川省','成都市','美食与熊猫之都','/uploads/dest-chengdu.jpg',5,1);
/*!40000 ALTER TABLE `destination` ENABLE KEYS */;

/*!40000 ALTER TABLE `guide` DISABLE KEYS */;
INSERT INTO `guide` (`id`, `user_id`, `category_id`, `destination_id`, `title`, `summary`, `content`, `cover_image`, `status`, `is_top`, `is_essence`, `view_count`, `like_count`, `collect_count`, `comment_count`, `audit_by`, `audit_time`, `audit_remark`, `create_time`, `update_time`) VALUES (1,4,1,1,'西湖一日游全攻略','本地人带你玩转西湖，避坑指南','<h2>西湖一日游</h2><p>早上从断桥出发，沿白堤步行到孤山，中午在楼外楼用餐。下午乘船游湖，参观三潭印月。傍晚到苏堤看日落。</p>','/uploads/spot-xihu.jpg',2,0,0,116,5,1,5,3,'2026-11-18 00:03:06','内容优质','2026-11-18 00:02:53',NULL),(2,4,2,1,'灵隐寺深度游：千年古刹的正确打开方式','飞檐斗拱间，藏着杭州最静谧的时光','<h2>灵隐寺简介</h2><p>灵隐寺始建于东晋，是江南著名古刹。建议清晨前往，避开人流。</p><h2>游览路线</h2><p>飞来峰造像 → 天王殿 → 大雄宝殿 → 华严殿。全程约2小时。</p><h2>实用贴士</h2><p>门票45元含飞来峰景区；寺内素面值得一试；着装需得体。</p>','/uploads/spot-lingyin.jpg',2,0,1,8615,1,1,2,NULL,NULL,NULL,'2026-11-10 09:20:00',NULL),(3,4,1,3,'成都熊猫基地避坑指南：几点去才能看到最活跃的熊猫','亲身实测，早上7:30入园是黄金时间','<h2>为什么早去</h2><p>熊猫上午最活跃，10点后基本都在睡觉。7:30开门即入，直奔月亮产房。</p><h2>路线推荐</h2><p>月亮产房 → 太阳产房 → 成年大熊猫别墅 → 小熊猫区。反着走人少。</p><h2>交通</h2><p>地铁3号线熊猫大道站，转景区直通车；门票55元，建议提前网上预约。</p>','/uploads/spot-panda.jpg',2,1,1,15226,1,1,3,NULL,NULL,NULL,'2026-11-12 14:05:00','2026-11-19 22:07:33'),(4,4,4,2,'三亚亲子游：带娃玩转亚龙湾的五天四夜','酒店、沙滩、亲子设施全攻略','<h2>行程安排</h2><p>D1抵达入住；D2亚龙湾沙滩；D3蜈支洲岛；D4热带天堂森林公园；D5返程。</p><h2>亲子贴士</h2><p>选择有儿童俱乐部的水上乐园酒店；备好防晒和驱蚊用品。</p>','/uploads/spot-sanya.jpg',1,0,0,320,0,0,0,NULL,NULL,NULL,'2026-11-16 10:30:00',NULL),(5,4,3,1,'杭州美食探店：本地人常去的10家小店','避开网红店，这些才是真正的老味道','<h2>早餐</h2><p>新丰小吃的小笼、知味观的馄饨，人均15元吃到撑。</p><h2>正餐</h2><p>楼外楼虽有名但偏贵，本地人更爱去山外山、杭州酒家。</p>','/uploads/guide-food.jpg',2,0,0,185,0,0,1,3,'2026-11-19 19:50:46',NULL,'2026-11-17 16:45:00','2026-11-19 19:50:46'),(6,4,2,1,'宋城千古情值不值得看？万字长文给你答案','含演出座位选择与购票避坑','<h2>结论</h2><p>值得一看，但选座很关键。建议买贵宾席，视野和性价比最佳。</p><h2>购票</h2><p>网上提前购票比现场便宜40元，需提前选场次。</p>','/uploads/spot-songcheng.jpg',3,0,0,95,0,0,0,NULL,NULL,NULL,'2026-11-15 11:00:00',NULL),(107,4,1,1,'莫干山两天一夜：竹林、民宿与萤火虫','不赶景点，只住一晚山里的民宿，看竹林起雾','<p>周五下班出发，高铁到德清站，民宿老板来接。晚饭是笋干烧肉和一碗热汤，院子里能看到萤火虫。</p><p>第二天早上五点起雾，整片竹林像泡在牛奶里。走了两个小时山路，回来吃一碗面，退房回城。</p><p>民宿是「竹里」那一排的第三家，老板姓陈，人很实在，早餐的笋干是自己晒的。</p>','/uploads/spot-xihu.jpg',4,0,0,132,0,0,0,3,'2026-11-18 00:18:15','疑似含民宿商业推广，暂时下架复核','2026-11-15 19:42:46','2026-11-20 00:18:09'),(108,4,1,1,'苏州两日：园林与评弹的慢周末','写到一半先去吃饭了，回来继续补','<p>第一天从拙政园开始，早上八点前进园几乎没有人。</p><p>下午去平江路听了一场评弹，茶馆在巷子深处……</p>','/art/cover-default.svg',0,0,0,0,0,0,0,NULL,NULL,NULL,'2026-11-16 20:36:12','2026-11-17 20:36:12'),(109,4,NULL,NULL,'青岛看海计划（待补充）',NULL,'',NULL,0,0,0,0,0,0,0,NULL,NULL,NULL,'2026-11-18 20:36:12','2026-11-18 20:36:12');
/*!40000 ALTER TABLE `guide` ENABLE KEYS */;

/*!40000 ALTER TABLE `guide_image` DISABLE KEYS */;
INSERT INTO `guide_image` (`id`, `guide_id`, `image_url`, `sort_order`) VALUES (112,1,'/uploads/spot-xihu-2.jpg',0),(113,1,'/uploads/spot-xihu-3.jpg',1),(114,2,'/uploads/spot-lingyin-2.jpg',0),(115,2,'/uploads/spot-lingyin-3.jpg',1),(118,4,'/uploads/spot-sanya-2.jpg',0),(119,4,'/uploads/spot-sanya-3.jpg',1),(120,5,'/uploads/guide-food.jpg',0),(121,6,'/uploads/spot-songcheng-2.jpg',0),(122,6,'/uploads/spot-songcheng-3.jpg',1);
/*!40000 ALTER TABLE `guide_image` ENABLE KEYS */;

/*!40000 ALTER TABLE `guide_tag` DISABLE KEYS */;
INSERT INTO `guide_tag` (`id`, `guide_id`, `tag_id`) VALUES (1,1,1),(2,1,3),(103,1,4),(4,2,3),(3,2,5),(107,3,2),(108,3,3),(7,4,2),(8,5,3);
/*!40000 ALTER TABLE `guide_tag` ENABLE KEYS */;

/*!40000 ALTER TABLE `like_record` DISABLE KEYS */;
INSERT INTO `like_record` (`id`, `user_id`, `target_type`, `target_id`, `create_time`) VALUES (1,4,1,1,'2026-11-18 00:03:01'),(3,4,1,3,'2026-11-13 10:21:00'),(4,4,2,1,'2026-11-12 15:00:00'),(108,52,1,1,'2026-11-19 16:29:18'),(109,300,1,1,'2026-11-19 12:29:18'),(110,301,1,1,'2026-11-19 07:29:18'),(111,302,1,1,'2026-11-19 01:29:18'),(159,4,1,2,'2026-11-20 00:16:10');
/*!40000 ALTER TABLE `like_record` ENABLE KEYS */;

/*!40000 ALTER TABLE `notification` DISABLE KEYS */;
INSERT INTO `notification` (`id`, `user_id`, `actor_id`, `type`, `title`, `content`, `target_type`, `target_id`, `is_read`, `create_time`) VALUES (34,4,302,'FOLLOW','橘子汽水 关注了你','去看看 TA 主页里的旅行攻略','USER',302,0,'2026-11-19 17:58:39'),(35,4,301,'LIKE','一路向南 赞了你的攻略',NULL,'GUIDE',1,0,'2026-11-19 16:38:39'),(36,4,300,'COMMENT','林小满 评论了你的攻略','照着这篇走了一遍，断桥早上人真的少，谢谢分享！','GUIDE',1,1,'2026-11-19 13:38:39'),(37,4,300,'FOLLOW','林小满 关注了你','去看看 TA 主页里的旅行攻略','USER',300,1,'2026-11-18 18:38:39'),(38,4,NULL,'AUDIT','你的攻略已通过审核','读者现在可以在攻略列表里看到它了','GUIDE',5,1,'2026-11-17 18:38:39'),(39,4,301,'FOLLOW','一路向南 关注了你','去看看 TA 主页里的旅行攻略','USER',301,1,'2026-11-16 18:38:39'),(40,300,4,'FOLLOW','演示用户 关注了你','去看看 TA 主页里的旅行攻略','USER',4,0,'2026-11-18 18:38:39'),(83,4,305,'LIKE','质检测试 赞了你的攻略',NULL,'GUIDE',1,0,'2026-11-19 22:29:44'),(88,4,306,'LIKE','质检测试 赞了你的攻略',NULL,'GUIDE',1,0,'2026-11-19 22:29:54'),(91,4,307,'COMMENT','qc98772985 评论了你的攻略','质检主评论','GUIDE',1,0,'2026-11-19 22:32:54'),(92,4,307,'COMMENT','qc98772985 评论了你的攻略','质检回复一','GUIDE',1,0,'2026-11-19 22:32:54'),(93,4,307,'COMMENT','qc98772985 评论了你的攻略','质检回复二','GUIDE',1,0,'2026-11-19 22:32:54'),(94,4,307,'COMMENT','qc98772985 评论了你的攻略','回复的回复','GUIDE',1,0,'2026-11-19 22:32:54'),(95,4,307,'COMMENT','qc98772985 评论了你的攻略','质检待屏蔽主评论','GUIDE',1,0,'2026-11-19 22:32:54'),(96,4,307,'COMMENT','qc98772985 评论了你的攻略','质检待屏蔽回复','GUIDE',1,0,'2026-11-19 22:32:54'),(97,4,307,'COMMENT','qc98772985 评论了你的攻略','质检权限测试','GUIDE',1,0,'2026-11-19 22:32:55'),(100,4,308,'LIKE','质检测试 赞了你的攻略',NULL,'GUIDE',1,0,'2026-11-19 22:33:02'),(103,300,NULL,'VIOLATION','你的评论已被屏蔽','评论含微信号引流，已屏蔽。如有异议，可在「我的举报与申诉」中发起申诉。','GUIDE',5,0,'2026-11-19 22:33:35'),(104,4,NULL,'REPORT','你的举报已处理','相关评论已屏蔽：评论含微信号引流，已屏蔽','GUIDE',5,0,'2026-11-19 22:33:35'),(105,4,NULL,'APPEAL','申诉已通过','攻略已恢复公开。核实为个人真实体验，恢复上架','GUIDE',107,0,'2026-11-19 22:33:35'),(106,301,NULL,'VIOLATION','你的账号已被封禁','主页含违规引流，封禁 3 天。如有异议，请联系平台管理员。',NULL,NULL,0,'2026-11-19 22:33:35'),(107,4,NULL,'REPORT','你的举报已处理','相关账号已封禁：主页含违规引流，封禁 3 天','USER',301,0,'2026-11-19 22:33:35'),(108,300,NULL,'REPORT','你的举报未通过审核','经比对为独立创作，不构成抄袭','GUIDE',3,0,'2026-11-19 22:33:35'),(125,300,NULL,'VIOLATION','你的评论已被屏蔽','评论含微信号引流，已屏蔽。如有异议，可在「我的举报与申诉」中发起申诉。','GUIDE',5,0,'2026-11-19 22:39:03'),(126,4,NULL,'REPORT','你的举报已处理','相关评论已屏蔽：评论含微信号引流，已屏蔽','GUIDE',5,0,'2026-11-19 22:39:03'),(127,4,NULL,'APPEAL','申诉已通过','攻略已恢复公开。核实为个人真实体验，恢复上架','GUIDE',107,0,'2026-11-19 22:39:03'),(128,301,NULL,'VIOLATION','你的账号已被封禁','主页含违规引流，封禁 3 天。如有异议，请联系平台管理员。',NULL,NULL,0,'2026-11-19 22:39:03'),(129,4,NULL,'REPORT','你的举报已处理','相关账号已封禁：主页含违规引流，封禁 3 天','USER',301,0,'2026-11-19 22:39:03'),(130,300,NULL,'REPORT','你的举报未通过审核','经比对为独立创作，不构成抄袭','GUIDE',3,0,'2026-11-19 22:39:03'),(145,4,354,'LIKE','质检测试 赞了你的攻略',NULL,'GUIDE',1,0,'2026-11-19 22:47:16'),(150,4,355,'LIKE','质检测试 赞了你的攻略',NULL,'GUIDE',1,0,'2026-11-20 00:17:18'),(153,4,356,'COMMENT','qc05044186 评论了你的攻略','质检主评论','GUIDE',1,0,'2026-11-20 00:17:25'),(154,4,356,'COMMENT','qc05044186 评论了你的攻略','质检回复一','GUIDE',1,0,'2026-11-20 00:17:25'),(155,4,356,'COMMENT','qc05044186 评论了你的攻略','质检回复二','GUIDE',1,0,'2026-11-20 00:17:25'),(156,4,356,'COMMENT','qc05044186 评论了你的攻略','回复的回复','GUIDE',1,0,'2026-11-20 00:17:25'),(157,4,356,'COMMENT','qc05044186 评论了你的攻略','质检待屏蔽主评论','GUIDE',1,0,'2026-11-20 00:17:25'),(158,4,356,'COMMENT','qc05044186 评论了你的攻略','质检待屏蔽回复','GUIDE',1,0,'2026-11-20 00:17:25'),(159,4,356,'COMMENT','qc05044186 评论了你的攻略','质检权限测试','GUIDE',1,0,'2026-11-20 00:17:26'),(160,300,NULL,'VIOLATION','你的评论已被屏蔽','评论含微信号引流，已屏蔽。如有异议，可在「我的举报与申诉」中发起申诉。','GUIDE',5,0,'2026-11-20 00:18:09'),(161,4,NULL,'REPORT','你的举报已处理','相关评论已屏蔽：评论含微信号引流，已屏蔽','GUIDE',5,0,'2026-11-20 00:18:09'),(162,4,NULL,'APPEAL','申诉已通过','攻略已恢复公开。核实为个人真实体验，恢复上架','GUIDE',107,0,'2026-11-20 00:18:09'),(163,301,NULL,'VIOLATION','你的账号已被封禁','主页含违规引流，封禁 3 天。如有异议，请联系平台管理员。',NULL,NULL,0,'2026-11-20 00:18:09'),(164,4,NULL,'REPORT','你的举报已处理','相关账号已封禁：主页含违规引流，封禁 3 天','USER',301,0,'2026-11-20 00:18:09'),(165,300,NULL,'REPORT','你的举报未通过审核','经比对为独立创作，不构成抄袭','GUIDE',3,0,'2026-11-20 00:18:09');
/*!40000 ALTER TABLE `notification` ENABLE KEYS */;

/*!40000 ALTER TABLE `order_item` DISABLE KEYS */;
INSERT INTO `order_item` (`id`, `order_id`, `product_id`, `product_name`, `product_image`, `price`, `quantity`, `subtotal`) VALUES (1,1,1,'西湖成人票','/uploads/spot-xihu.jpg',60.00,2,120.00),(2,2,4,'灵隐寺成人票','/uploads/spot-lingyin.jpg',45.00,2,90.00),(3,3,6,'宋城成人票','/uploads/spot-songcheng.jpg',320.00,2,640.00),(4,4,3,'西湖游船联票','/uploads/spot-xihu.jpg',110.00,1,110.00),(5,5,7,'宋城亲子套票','/uploads/spot-songcheng.jpg',500.00,1,500.00),(52,52,6,'宋城成人票','/uploads/spot-songcheng.jpg',320.00,1,320.00),(66,66,5,'灵隐寺人工讲解','/uploads/spot-lingyin.jpg',80.00,1,80.00),(300,300,1,'西湖成人票','/uploads/spot-xihu.jpg',60.00,2,120.00),(301,301,3,'西湖游船联票','/uploads/spot-xihu.jpg',110.00,1,110.00),(302,302,6,'宋城成人票','/uploads/spot-songcheng.jpg',320.00,1,320.00),(303,303,4,'灵隐寺成人票','/uploads/spot-lingyin.jpg',45.00,1,45.00);
/*!40000 ALTER TABLE `order_item` ENABLE KEYS */;

/*!40000 ALTER TABLE `orders` DISABLE KEYS */;
INSERT INTO `orders` (`id`, `order_no`, `user_id`, `total_amount`, `discount_amount`, `coupon_id`, `pay_amount`, `status`, `close_reason`, `receiver_name`, `receiver_phone`, `travel_date`, `remark`, `pay_type`, `pay_time`, `create_time`, `update_time`) VALUES (1,'TG17949313983282662',4,120.00,0.00,NULL,120.00,1,NULL,'廖正秋','13900000000','2026-12-01','测试订单',2,'2026-11-18 00:03:19','2026-11-18 00:03:18','2026-11-18 00:03:19'),(2,'TG20261115001',4,90.00,0.00,NULL,90.00,1,NULL,'廖正秋','13900000000','2026-11-20','灵隐寺成人票2张',1,'2026-11-15 10:30:00','2026-11-15 10:25:00',NULL),(3,'TG20261116002',4,640.00,0.00,NULL,640.00,2,'TIMEOUT','廖正秋','13900000000','2026-11-25','宋城成人票2张',NULL,NULL,'2026-11-16 14:20:00','2026-11-19 17:24:18'),(4,'TG20261110003',4,110.00,0.00,NULL,110.00,2,'USER','廖正秋','13900000000','2026-11-12','已取消测试单',NULL,NULL,'2026-11-10 09:00:00',NULL),(5,'TG20261105004',4,500.00,0.00,NULL,500.00,3,NULL,'廖正秋','13900000000','2026-11-08','亲子套票已使用',2,'2026-11-05 11:00:00','2026-11-05 10:55:00',NULL),(52,'TG17949952457930809',3,320.00,0.00,NULL,320.00,1,NULL,'周先生','13800138000','2026-11-25','周末宋城一日游',1,'2026-11-18 17:47:26','2026-11-18 17:47:26','2026-11-18 17:47:26'),(66,'TG17950039928469557',52,80.00,0.00,NULL,80.00,1,NULL,'qiu','12142123531','2026-11-12','',2,'2026-11-18 20:13:20','2026-11-18 20:13:13','2026-11-18 20:13:20'),(300,'TG20261112001',300,120.00,0.00,NULL,120.00,3,NULL,'林小满','13800001201','2026-11-12',NULL,1,'2026-11-12 10:22:00','2026-11-12 10:18:00','2026-11-12 18:30:00'),(301,'TG20261113002',301,110.00,0.00,NULL,110.00,1,NULL,'陈向南','13800001202','2026-11-16',NULL,2,'2026-11-13 09:41:00','2026-11-13 09:38:00','2026-11-13 09:41:00'),(302,'TG20261114003',301,320.00,0.00,NULL,320.00,1,NULL,'陈向南','13800001202','2026-11-15',NULL,2,'2026-11-14 20:05:00','2026-11-14 20:02:00','2026-11-14 20:05:00'),(303,'TG20261115004',302,45.00,0.00,NULL,45.00,1,NULL,'周汽水','13800001203','2026-11-16',NULL,1,'2026-11-15 21:12:00','2026-11-15 21:09:00','2026-11-15 21:12:00');
/*!40000 ALTER TABLE `orders` ENABLE KEYS */;

/*!40000 ALTER TABLE `payment` DISABLE KEYS */;
INSERT INTO `payment` (`id`, `order_id`, `pay_no`, `amount`, `pay_type`, `status`, `pay_time`) VALUES (1,1,'PAY179493139882568',120.00,2,1,'2026-11-18 00:03:19'),(2,2,'PAY20261115001',90.00,1,1,'2026-11-15 10:30:00'),(3,5,'PAY20261105004',500.00,2,1,'2026-11-05 11:00:00'),(52,52,'PAY1794995246323535',320.00,1,1,'2026-11-18 17:47:26'),(59,66,'PAY1795004000118844',80.00,2,1,'2026-11-18 20:13:20'),(300,300,'PAY2026111200000300',120.00,1,1,'2026-11-12 10:22:00'),(301,301,'PAY2026111300000301',110.00,2,1,'2026-11-13 09:41:00'),(302,302,'PAY2026111400000302',320.00,2,1,'2026-11-14 20:05:00'),(303,303,'PAY2026111500000303',45.00,1,1,'2026-11-15 21:12:00');
/*!40000 ALTER TABLE `payment` ENABLE KEYS */;

/*!40000 ALTER TABLE `product` DISABLE KEYS */;
INSERT INTO `product` (`id`, `product_type`, `name`, `spot_id`, `description`, `cover_image`, `price`, `original_price`, `stock`, `sales`, `use_rule`, `status`, `create_time`) VALUES (1,1,'西湖成人票',1,NULL,'/uploads/spot-xihu.jpg',60.00,60.00,198,38,'当日有效，需提前30分钟预约',1,'2026-11-17 23:53:24'),(2,1,'西湖学生票',1,NULL,'/uploads/spot-xihu.jpg',30.00,30.00,100,18,'凭学生证入园，当日有效',1,'2026-11-17 23:53:24'),(3,4,'西湖游船联票',1,NULL,'/uploads/spot-xihu.jpg',110.00,120.00,80,24,'当日有效，含游船一次',1,'2026-11-17 23:53:24'),(4,1,'灵隐寺成人票',2,NULL,'/uploads/spot-lingyin.jpg',45.00,45.00,300,52,'当日有效，含飞来峰景区',1,'2026-11-17 23:53:24'),(5,3,'灵隐寺人工讲解',2,NULL,'/uploads/spot-lingyin.jpg',80.00,100.00,49,13,'按场次，每场约60分钟',1,'2026-11-17 23:53:24'),(6,1,'宋城成人票',3,NULL,'/uploads/spot-songcheng.jpg',320.00,360.00,151,40,'含《宋城千古情》演出',1,'2026-11-17 23:53:24'),(7,2,'宋城亲子套票',3,NULL,'/uploads/spot-songcheng.jpg',500.00,560.00,60,17,'含2大1小，当日有效',1,'2026-11-17 23:53:24'),(8,1,'熊猫基地成人票',5,NULL,'/uploads/spot-panda.jpg',55.00,55.00,500,88,'当日有效，建议上午游览',1,'2026-11-17 23:53:24');
/*!40000 ALTER TABLE `product` ENABLE KEYS */;

/*!40000 ALTER TABLE `refund` DISABLE KEYS */;
INSERT INTO `refund` (`id`, `refund_no`, `order_id`, `user_id`, `amount`, `reason`, `status`, `reject_reason`, `apply_time`, `audit_time`, `audit_by`, `refund_time`) VALUES (4,'RF20261119212918',303,302,45.00,'临时有事去不了，申请退款',0,NULL,'2026-11-19 18:29:18',NULL,NULL,NULL);
/*!40000 ALTER TABLE `refund` ENABLE KEYS */;

/*!40000 ALTER TABLE `report` DISABLE KEYS */;
INSERT INTO `report` (`id`, `kind`, `reporter_id`, `target_type`, `target_id`, `reason_type`, `reason`, `snapshot`, `status`, `action`, `handle_remark`, `handler_id`, `handle_time`, `create_time`) VALUES (1,1,300,'GUIDE',5,'广告营销','10 家店里有 4 家反复出现同一个订餐电话，怀疑是商家软文。','杭州美食探店：本地人常去的10家小店',0,NULL,NULL,NULL,NULL,'2026-11-19 00:18:15'),(2,1,4,'COMMENT',109,'垃圾广告','在评论区留微信号拉人，影响阅读。','想去这几家店！求老板微信，加我 vx：meishi2026 发你详细地址～',0,NULL,NULL,NULL,NULL,'2026-11-19 19:18:15'),(3,1,301,'GUIDE',2,'虚假信息','说灵隐寺早上六点开门，我去了还没开。','灵隐寺深度游：千年古刹的正确打开方式',2,'NONE','经核实当日为节假日临时调整，作者描述属常规情况，不构成虚假信息。',3,'2026-11-18 00:18:16','2026-11-17 00:18:16'),(4,1,301,'COMMENT',110,'人身攻击','语气恶劣，攻击作者。','写得什么乱七八糟的，这种水平也敢发出来？',1,'HIDE','已屏蔽该评论并提醒用户文明发言。',3,'2026-11-15 00:18:16','2026-11-14 00:18:16'),(5,2,4,'GUIDE',107,'误判违规','民宿是我自己花钱住的，没有合作也没有推广链接。文中的店名是老板同意后才写的，可以补充入住凭证。','莫干山两天一夜：竹林、民宿与萤火虫',0,NULL,NULL,NULL,NULL,'2026-11-19 00:18:16');
/*!40000 ALTER TABLE `report` ENABLE KEYS */;

/*!40000 ALTER TABLE `review` DISABLE KEYS */;
INSERT INTO `review` (`id`, `order_id`, `order_item_id`, `user_id`, `spot_id`, `product_id`, `product_name`, `rating`, `score_service`, `score_value`, `content`, `images`, `anonymous`, `status`, `reply`, `reply_time`, `create_time`) VALUES (1,1,1,4,1,1,'西湖成人票',5,5,5,'从断桥一路走到白堤，四点半以后人就散了。租了条手划船在湖心坐了半小时，风一吹什么烦心事都没了。建议别赶中午来，晒得睁不开眼，傍晚的光最好看。','/uploads/spot-xihu.jpg,/uploads/spot-xihu-2.jpg',0,1,NULL,NULL,'2026-11-18 20:14:00'),(2,2,2,4,2,4,'灵隐寺成人票',5,4,5,'早上七点半到的，香客还不多，飞来峰的石刻能安安静静看完。寺里的素面十块钱一碗，意外地好吃。提醒一句别穿短裤，门口会拦下来让你买围裙。','/uploads/spot-lingyin.jpg',0,1,NULL,NULL,'2026-11-16 08:32:00'),(3,52,52,3,3,6,'宋城成人票',5,5,4,'《宋城千古情》提前半小时入场才抢到中间的位置，舞美确实值这个票价。白天逛市井街有点像逛庙会，带孩子的话一天都不够用。','/uploads/spot-songcheng-2.jpg',0,1,NULL,NULL,'2026-11-18 22:05:00'),(4,66,66,52,2,5,'灵隐寺人工讲解',4,5,4,'讲解员很专业，一个多小时把飞来峰造像的年代讲清楚了，比自己瞎逛强太多。缺点是耳机有点杂音，走到后山信号会断一会儿。',NULL,0,1,NULL,NULL,'2026-11-18 17:20:00'),(5,300,300,300,1,1,'西湖成人票',5,4,5,'在杭州读书四年，西湖来过不知道多少次。这次陪爸妈坐游船，船夫一路讲典故，比单纯走路有意思。傍晚雷峰塔的剪影真的值得等。','/uploads/spot-xihu-3.jpg',0,1,NULL,NULL,'2026-11-12 19:40:00'),(6,301,301,301,1,3,'西湖游船联票',4,4,5,'景色没得说，但周末人是真多，断桥几乎是人推着人走。游船联票比单买划算，三潭印月那站可以下船拍照，建议留出两个小时。',NULL,0,1,NULL,NULL,'2026-11-16 21:08:00'),(7,302,302,301,3,6,'宋城成人票',3,3,3,'演出确实好看，但园区动线设计得绕，找剧场绕了两圈。周末排队进场快四十分钟，建议避开节假日。园里东西偏贵，一瓶水十五。',NULL,1,1,'感谢反馈，周末高峰已增加临时检票通道，园区指引牌也在重做。演出场次建议提前 40 分钟入场，可以少排一会儿。','2026-11-16 10:12:00','2026-11-14 23:30:00'),(8,303,303,302,2,4,'灵隐寺成人票',5,5,4,'工作日下午请了半天假来的，人少到能听见自己的脚步声。上香免费领三支，不用在外面买。下山顺路去了龙井村，一天刚好。','/uploads/spot-lingyin-3.jpg',0,1,NULL,NULL,'2026-11-15 21:50:00'),(9,5,5,4,3,7,'宋城亲子套票',5,5,5,'演出很震撼，孩子全程目不转睛。园区比想象中大，建议穿舒服的鞋，提前四十分钟进场能占到好位置。','/uploads/ee660b606dba4929ad0845ce198786ed.jpg',0,1,'谢谢带孩子来玩，园区确实大，我们已在入口增加了童车租借点和休息驿站。','2026-11-19 18:07:05','2026-11-19 18:06:44');
/*!40000 ALTER TABLE `review` ENABLE KEYS */;

/*!40000 ALTER TABLE `role` DISABLE KEYS */;
INSERT INTO `role` (`id`, `role_name`, `role_code`, `description`, `status`) VALUES (1,'注册用户','USER','发布攻略、评论互动、预订门票',1),(2,'管理员','ADMIN','用户管理、内容审核、订单处理、资源维护',1);
/*!40000 ALTER TABLE `role` ENABLE KEYS */;

/*!40000 ALTER TABLE `scenic_spot` DISABLE KEYS */;
INSERT INTO `scenic_spot` (`id`, `destination_id`, `name`, `description`, `cover_image`, `address`, `longitude`, `latitude`, `open_time`, `ticket_price`, `rating`, `review_count`, `view_count`, `status`) VALUES (1,1,'西湖','中国十大风景名胜之一，以湖光山色著称','/uploads/spot-xihu.jpg','杭州市西湖区龙井路1号',120.148600,30.243100,'全天开放（建议 07:00-18:00 游览）',0.00,4.7,3,12658,1),(2,1,'灵隐寺','江南著名古刹，始建于东晋','/uploads/spot-lingyin.jpg','杭州市西湖区灵隐路法云弄1号',120.101000,30.240800,'07:00-18:15',45.00,4.7,3,8641,1),(3,1,'宋城','大型宋代文化主题公园','/uploads/spot-songcheng.jpg','杭州市西湖区之江路148号',120.119000,30.163000,'09:00-21:00（演出场次以当日公告为准）',320.00,4.3,3,5329,1),(4,2,'亚龙湾','被誉为东方夏威夷的热带海湾','/uploads/spot-sanya.jpg','三亚市吉阳区亚龙湾',109.635000,18.220000,'全天开放',0.00,0.0,0,7220,1),(5,3,'大熊猫繁育研究基地','观赏大熊猫的必去之地','/uploads/spot-panda.jpg','成都市成华区熊猫大道1375号',104.147000,30.733000,'07:30-18:00（17:00 停止入园）',55.00,0.0,0,9876,1);
/*!40000 ALTER TABLE `scenic_spot` ENABLE KEYS */;

/*!40000 ALTER TABLE `spot_image` DISABLE KEYS */;
INSERT INTO `spot_image` (`id`, `spot_id`, `image_url`, `sort_order`) VALUES (16,1,'/uploads/spot-xihu.jpg',0),(17,1,'/uploads/spot-xihu-2.jpg',1),(18,1,'/uploads/spot-xihu-3.jpg',2),(19,2,'/uploads/spot-lingyin.jpg',0),(20,2,'/uploads/spot-lingyin-2.jpg',1),(21,2,'/uploads/spot-lingyin-3.jpg',2),(22,3,'/uploads/spot-songcheng.jpg',0),(23,3,'/uploads/spot-songcheng-2.jpg',1),(24,3,'/uploads/spot-songcheng-3.jpg',2),(25,4,'/uploads/spot-sanya.jpg',0),(26,4,'/uploads/spot-sanya-2.jpg',1),(27,4,'/uploads/spot-sanya-3.jpg',2),(28,5,'/uploads/spot-panda.jpg',0),(29,5,'/uploads/spot-panda-2.jpg',1),(30,5,'/uploads/spot-panda-3.jpg',2);
/*!40000 ALTER TABLE `spot_image` ENABLE KEYS */;

/*!40000 ALTER TABLE `tag` DISABLE KEYS */;
INSERT INTO `tag` (`id`, `tag_name`, `status`) VALUES (1,'周末游',1),(2,'亲子',1),(3,'拍照打卡',1),(4,'免费景点',1),(5,'深度游',1);
/*!40000 ALTER TABLE `tag` ENABLE KEYS */;

/*!40000 ALTER TABLE `user` DISABLE KEYS */;
INSERT INTO `user` (`id`, `username`, `password`, `nickname`, `avatar`, `phone`, `email`, `gender`, `birthday`, `signature`, `follower_count`, `following_count`, `status`, `create_time`, `update_time`, `last_login_time`) VALUES (3,'admin','$2a$10$N7jUdU6TfDJFsrPukqfFDOPR.wHv3XCVnJbG0l0FzxY/tVzF2knvq','管理员',NULL,'13800000000','admin@example.com',0,NULL,NULL,0,0,1,'2026-11-18 00:02:27',NULL,'2026-11-20 00:18:09'),(4,'demo','$2a$10$d4yVgI2PpyLH4G1v3r6F/en/VCpD4F5kEpcaV0JJGvrmTvqvcwesK','演示用户',NULL,'13900000000','demo@example.com',0,NULL,NULL,3,1,1,'2026-11-18 00:02:27',NULL,'2026-11-20 00:18:09'),(52,'123','$2a$10$FCRVsx4/cDTwlKPusnBvOOrNIXcd9Ki8WK816bUgDAWpNBDjv/mim','qiu',NULL,'14264463564',NULL,0,NULL,NULL,0,0,1,'2026-11-18 20:12:20',NULL,'2026-11-18 20:12:37'),(300,'linxiaoman','$2a$10$d4yVgI2PpyLH4G1v3r6F/en/VCpD4F5kEpcaV0JJGvrmTvqvcwesK','林小满',NULL,NULL,NULL,2,NULL,'在杭州读书的第四年',1,1,1,'2026-09-03 10:12:00',NULL,'2026-11-20 00:18:09'),(301,'yilusouth','$2a$10$d4yVgI2PpyLH4G1v3r6F/en/VCpD4F5kEpcaV0JJGvrmTvqvcwesK','一路向南',NULL,NULL,NULL,1,NULL,'一年去三次三亚',0,1,1,'2026-10-11 16:40:00',NULL,'2026-11-20 00:18:09'),(302,'orange_soda','$2a$10$d4yVgI2PpyLH4G1v3r6F/en/VCpD4F5kEpcaV0JJGvrmTvqvcwesK','橘子汽水',NULL,NULL,NULL,2,NULL,'周末就往山里跑',0,1,1,'2026-10-28 09:05:00',NULL,'2026-11-19 19:55:40');
/*!40000 ALTER TABLE `user` ENABLE KEYS */;

/*!40000 ALTER TABLE `user_coupon` DISABLE KEYS */;
INSERT INTO `user_coupon` (`id`, `user_id`, `coupon_id`, `status`, `order_id`, `receive_time`, `use_time`, `expire_time`) VALUES (12,4,2,0,NULL,'2026-11-18 00:18:57',NULL,'2026-12-20 00:18:57'),(13,4,3,0,NULL,'2026-11-19 00:18:57',NULL,'2026-12-10 00:18:57'),(14,4,6,2,NULL,'2026-10-11 00:18:57',NULL,'2026-11-17 00:18:57');
/*!40000 ALTER TABLE `user_coupon` ENABLE KEYS */;

/*!40000 ALTER TABLE `user_follow` DISABLE KEYS */;
INSERT INTO `user_follow` (`id`, `follower_id`, `followee_id`, `create_time`) VALUES (21,300,4,'2026-11-13 18:38:39'),(22,301,4,'2026-11-16 18:38:39'),(23,302,4,'2026-11-19 16:38:39'),(24,4,300,'2026-11-18 18:38:39');
/*!40000 ALTER TABLE `user_follow` ENABLE KEYS */;

/*!40000 ALTER TABLE `user_role` DISABLE KEYS */;
INSERT INTO `user_role` (`id`, `user_id`, `role_id`) VALUES (3,3,2),(4,4,1),(52,52,1);
/*!40000 ALTER TABLE `user_role` ENABLE KEYS */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;


-- =============================================================
-- 第二部分结束：演示数据已导入完毕
-- =============================================================

SET FOREIGN_KEY_CHECKS = 1;

-- 校验：应输出 27
-- SELECT COUNT(*) AS table_count FROM information_schema.tables
--   WHERE table_schema = 'travel_guide' AND table_type = 'BASE TABLE';

-- 演示账号：
--   管理员 admin / 123456
--   普通用户 demo / 123456
