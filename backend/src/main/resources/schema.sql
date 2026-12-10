-- ============================================================
-- 旅游攻略分享平台 数据库脚本
-- 依据任务书九大模块设计；已取消行程规划、退款、举报、关注、
-- 公告轮播、操作日志等非任务书功能。
-- ============================================================
CREATE DATABASE IF NOT EXISTS travel_guide
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE travel_guide;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS `payment`;
DROP TABLE IF EXISTS `order_item`;
DROP TABLE IF EXISTS `orders`;
DROP TABLE IF EXISTS `cart_item`;
DROP TABLE IF EXISTS `product`;
DROP TABLE IF EXISTS `spot_image`;
DROP TABLE IF EXISTS `scenic_spot`;
DROP TABLE IF EXISTS `destination`;
DROP TABLE IF EXISTS `collect_record`;
DROP TABLE IF EXISTS `like_record`;
DROP TABLE IF EXISTS `comment`;
DROP TABLE IF EXISTS `guide_tag`;
DROP TABLE IF EXISTS `guide_image`;
DROP TABLE IF EXISTS `guide`;
DROP TABLE IF EXISTS `tag`;
DROP TABLE IF EXISTS `category`;
DROP TABLE IF EXISTS `user_role`;
DROP TABLE IF EXISTS `role`;
DROP TABLE IF EXISTS `user`;
SET FOREIGN_KEY_CHECKS = 1;

-- ---------- 1. 用户与权限 ----------
CREATE TABLE `role` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `role_name` VARCHAR(50) NOT NULL COMMENT '角色名称',
  `role_code` VARCHAR(30) NOT NULL COMMENT '角色编码 USER/ADMIN',
  `description` VARCHAR(200) DEFAULT NULL,
  `status` TINYINT NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_code` (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

CREATE TABLE `user` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `username` VARCHAR(50) NOT NULL COMMENT '登录账号',
  `password` VARCHAR(128) NOT NULL COMMENT 'BCrypt 加密密码',
  `nickname` VARCHAR(50) DEFAULT NULL,
  `avatar` VARCHAR(255) DEFAULT NULL,
  `phone` VARCHAR(20) DEFAULT NULL,
  `email` VARCHAR(100) DEFAULT NULL,
  `gender` TINYINT DEFAULT 0 COMMENT '0未知 1男 2女',
  `birthday` DATE DEFAULT NULL,
  `signature` VARCHAR(200) DEFAULT NULL,
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '0禁用 1正常',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME DEFAULT NULL,
  `last_login_time` DATETIME DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  UNIQUE KEY `uk_phone` (`phone`),
  UNIQUE KEY `uk_email` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

CREATE TABLE `user_role` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `role_id` BIGINT NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_role` (`user_id`,`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关联';

-- ---------- 2. 内容社区 ----------
CREATE TABLE `category` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `category_name` VARCHAR(50) NOT NULL,
  `parent_id` BIGINT NOT NULL DEFAULT 0,
  `sort_order` INT NOT NULL DEFAULT 0,
  `status` TINYINT NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='攻略分类';

CREATE TABLE `tag` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `tag_name` VARCHAR(50) NOT NULL,
  `status` TINYINT NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tag_name` (`tag_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='标签表';

CREATE TABLE `guide` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `category_id` BIGINT DEFAULT NULL,
  `destination_id` BIGINT DEFAULT NULL,
  `title` VARCHAR(120) NOT NULL,
  `summary` VARCHAR(300) DEFAULT NULL,
  `content` LONGTEXT NOT NULL,
  `cover_image` VARCHAR(255) DEFAULT NULL,
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '0草稿 1待审 2通过 3驳回 4下架',
  `is_top` TINYINT NOT NULL DEFAULT 0,
  `is_essence` TINYINT NOT NULL DEFAULT 0,
  `view_count` INT NOT NULL DEFAULT 0,
  `like_count` INT NOT NULL DEFAULT 0,
  `collect_count` INT NOT NULL DEFAULT 0,
  `comment_count` INT NOT NULL DEFAULT 0,
  `audit_by` BIGINT DEFAULT NULL,
  `audit_time` DATETIME DEFAULT NULL,
  `audit_remark` VARCHAR(300) DEFAULT NULL,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_guide_status` (`status`,`create_time`),
  KEY `idx_guide_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='攻略表';

CREATE TABLE `guide_image` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `guide_id` BIGINT NOT NULL,
  `image_url` VARCHAR(255) NOT NULL,
  `sort_order` INT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_guide_image` (`guide_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='攻略图片';

CREATE TABLE `guide_tag` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `guide_id` BIGINT NOT NULL,
  `tag_id` BIGINT NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_guide_tag` (`guide_id`,`tag_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='攻略标签关联';

CREATE TABLE `comment` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `guide_id` BIGINT NOT NULL,
  `user_id` BIGINT NOT NULL,
  `parent_id` BIGINT NOT NULL DEFAULT 0,
  `content` VARCHAR(500) NOT NULL,
  `like_count` INT NOT NULL DEFAULT 0,
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '0正常 1删除',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_comment_guide` (`guide_id`,`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论表';

CREATE TABLE `like_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `target_type` TINYINT NOT NULL COMMENT '1攻略 2景点 3评论',
  `target_id` BIGINT NOT NULL,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_like` (`user_id`,`target_type`,`target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='点赞记录';

CREATE TABLE `collect_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `target_type` TINYINT NOT NULL COMMENT '1攻略 2景点',
  `target_id` BIGINT NOT NULL,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_collect` (`user_id`,`target_type`,`target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收藏记录';

-- ---------- 3. 目的地与景点 ----------
CREATE TABLE `destination` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(50) NOT NULL,
  `province` VARCHAR(30) DEFAULT NULL,
  `city` VARCHAR(30) DEFAULT NULL,
  `description` TEXT,
  `cover_image` VARCHAR(255) DEFAULT NULL,
  `hot_level` INT NOT NULL DEFAULT 0,
  `status` TINYINT NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='目的地表';

CREATE TABLE `scenic_spot` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `destination_id` BIGINT NOT NULL,
  `name` VARCHAR(50) NOT NULL,
  `description` TEXT,
  `cover_image` VARCHAR(255) DEFAULT NULL,
  `address` VARCHAR(200) DEFAULT NULL,
  `longitude` DECIMAL(10,6) DEFAULT NULL,
  `latitude` DECIMAL(10,6) DEFAULT NULL,
  `open_time` VARCHAR(100) DEFAULT NULL,
  `ticket_price` DECIMAL(10,2) DEFAULT NULL,
  `rating` DECIMAL(3,1) DEFAULT 5.0,
  `view_count` INT NOT NULL DEFAULT 0,
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '0下架 1上架',
  PRIMARY KEY (`id`),
  KEY `idx_spot_dest` (`destination_id`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='景点表';

CREATE TABLE `spot_image` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `spot_id` BIGINT NOT NULL,
  `image_url` VARCHAR(255) NOT NULL,
  `sort_order` INT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_spot_image` (`spot_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='景点图片';

-- ---------- 4. 预订交易 ----------
CREATE TABLE `product` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `product_type` TINYINT NOT NULL COMMENT '1门票 2联票 3讲解 4景区交通',
  `name` VARCHAR(100) NOT NULL,
  `spot_id` BIGINT DEFAULT NULL,
  `description` TEXT,
  `cover_image` VARCHAR(255) DEFAULT NULL,
  `price` DECIMAL(10,2) NOT NULL,
  `original_price` DECIMAL(10,2) DEFAULT NULL,
  `stock` INT NOT NULL DEFAULT 0,
  `sales` INT NOT NULL DEFAULT 0,
  `use_rule` VARCHAR(300) DEFAULT NULL COMMENT '使用说明',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '0下架 1上架',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_product_spot` (`spot_id`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='票种产品表';

CREATE TABLE `cart_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `product_id` BIGINT NOT NULL,
  `quantity` INT NOT NULL DEFAULT 1,
  `selected` TINYINT NOT NULL DEFAULT 1,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cart` (`user_id`,`product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='购物车';

CREATE TABLE `orders` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `order_no` VARCHAR(32) NOT NULL,
  `user_id` BIGINT NOT NULL,
  `total_amount` DECIMAL(12,2) NOT NULL,
  `discount_amount` DECIMAL(12,2) NOT NULL DEFAULT 0,
  `pay_amount` DECIMAL(12,2) NOT NULL,
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '0待支付 1已支付 2已取消 3已使用',
  `receiver_name` VARCHAR(50) DEFAULT NULL,
  `receiver_phone` VARCHAR(20) DEFAULT NULL,
  `travel_date` DATE DEFAULT NULL COMMENT '出行日期',
  `remark` VARCHAR(300) DEFAULT NULL,
  `pay_type` TINYINT DEFAULT NULL COMMENT '1支付宝 2微信',
  `pay_time` DATETIME DEFAULT NULL,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_order_user` (`user_id`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

CREATE TABLE `order_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `order_id` BIGINT NOT NULL,
  `product_id` BIGINT NOT NULL,
  `product_name` VARCHAR(100) NOT NULL COMMENT '商品快照',
  `product_image` VARCHAR(255) DEFAULT NULL,
  `price` DECIMAL(10,2) NOT NULL COMMENT '下单时单价快照',
  `quantity` INT NOT NULL,
  `subtotal` DECIMAL(12,2) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_order_item` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单明细';

CREATE TABLE `payment` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `order_id` BIGINT NOT NULL,
  `pay_no` VARCHAR(32) NOT NULL,
  `amount` DECIMAL(12,2) NOT NULL,
  `pay_type` TINYINT DEFAULT 1 COMMENT '1支付宝 2微信',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '0处理中 1成功 2失败',
  `pay_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pay_no` (`pay_no`),
  UNIQUE KEY `uk_payment_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付记录（order_id唯一实现幂等）';

-- ============================================================
-- 基础数据（账号由后端启动时用 BCrypt 初始化）
-- ============================================================
INSERT INTO `role` (`id`,`role_name`,`role_code`,`description`) VALUES
(1,'注册用户','USER','发布攻略、评论互动、预订门票'),
(2,'管理员','ADMIN','用户管理、内容审核、订单处理、资源维护');

INSERT INTO `category` (`id`,`category_name`,`parent_id`,`sort_order`) VALUES
(1,'自然风光',0,1),(2,'人文古迹',0,2),(3,'美食探店',0,3),(4,'亲子出游',0,4);

INSERT INTO `tag` (`id`,`tag_name`) VALUES
(1,'周末游'),(2,'亲子'),(3,'拍照打卡'),(4,'免费景点'),(5,'深度游');

INSERT INTO `destination` (`id`,`name`,`province`,`city`,`description`,`hot_level`) VALUES
(1,'杭州','浙江省','杭州市','西湖风光与江南园林之城',5),
(2,'三亚','海南省','三亚市','热带海滨度假胜地',4),
(3,'成都','四川省','成都市','美食与熊猫之都',5);

INSERT INTO `scenic_spot` (`id`,`destination_id`,`name`,`description`,`address`,`ticket_price`,`rating`,`view_count`) VALUES
(1,1,'西湖','中国十大风景名胜之一，以湖光山色著称','杭州市西湖区龙井路1号',0.00,4.9,12580),
(2,1,'灵隐寺','江南著名古刹，始建于东晋','杭州市西湖区灵隐路法云弄1号',45.00,4.8,8640),
(3,1,'宋城','大型宋代文化主题公园','杭州市西湖区之江路148号',320.00,4.7,5320),
(4,2,'亚龙湾','被誉为东方夏威夷的热带海湾','三亚市吉阳区亚龙湾',0.00,4.8,7210),
(5,3,'大熊猫繁育研究基地','观赏大熊猫的必去之地','成都市成华区熊猫大道1375号',55.00,4.9,9870);

INSERT INTO `product` (`id`,`product_type`,`name`,`spot_id`,`price`,`original_price`,`stock`,`sales`,`use_rule`) VALUES
(1,1,'西湖成人票',1,60.00,60.00,200,36,'当日有效，需提前30分钟预约'),
(2,1,'西湖学生票',1,30.00,30.00,100,18,'凭学生证入园，当日有效'),
(3,4,'西湖游船联票',1,110.00,120.00,80,25,'当日有效，含游船一次'),
(4,1,'灵隐寺成人票',2,45.00,45.00,300,52,'当日有效，含飞来峰景区'),
(5,3,'灵隐寺人工讲解',2,80.00,100.00,50,12,'按场次，每场约60分钟'),
(6,1,'宋城成人票',3,320.00,360.00,150,41,'含《宋城千古情》演出'),
(7,2,'宋城亲子套票',3,500.00,560.00,60,17,'含2大1小，当日有效'),
(8,1,'熊猫基地成人票',5,55.00,55.00,500,88,'当日有效，建议上午游览');
