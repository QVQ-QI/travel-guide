-- MySQL dump 10.13  Distrib 26.10.0, for Win64 (x86_64)
--
-- Host: localhost    Database: travel_guide
-- ------------------------------------------------------
-- Server version	26.10.0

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
SET @MYSQLDUMP_TEMP_LOG_BIN = @@SESSION.SQL_LOG_BIN;
SET @@SESSION.SQL_LOG_BIN= 0;

--
-- GTID state at the beginning of the backup 
--

SET @@GLOBAL.GTID_PURGED=/*!80000 '+'*/ 'af9bb70b-e293-11f1-b267-b025aa798729:1-144';

--
-- Table structure for table `cart_item`
--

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
  UNIQUE KEY `uk_cart` (`user_id`,`product_id`)
) ENGINE=InnoDB AUTO_INCREMENT=52 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='购物车';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `cart_item`
--

LOCK TABLES `cart_item` WRITE;
/*!40000 ALTER TABLE `cart_item` DISABLE KEYS */;
INSERT INTO `cart_item` VALUES (2,4,2,2,1,'2026-11-17 20:00:00'),(3,4,8,1,1,'2026-11-17 20:05:00'),(4,3,6,1,1,'2026-11-18 01:33:15');
/*!40000 ALTER TABLE `cart_item` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `category`
--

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
) ENGINE=InnoDB AUTO_INCREMENT=52 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='攻略分类';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `category`
--

LOCK TABLES `category` WRITE;
/*!40000 ALTER TABLE `category` DISABLE KEYS */;
INSERT INTO `category` VALUES (1,'自然风光',0,1,1),(2,'人文古迹',0,2,1),(3,'美食探店',0,3,1),(4,'亲子出游',0,4,1);
/*!40000 ALTER TABLE `category` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `collect_record`
--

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
  UNIQUE KEY `uk_collect` (`user_id`,`target_type`,`target_id`)
) ENGINE=InnoDB AUTO_INCREMENT=53 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='收藏记录';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `collect_record`
--

LOCK TABLES `collect_record` WRITE;
/*!40000 ALTER TABLE `collect_record` DISABLE KEYS */;
INSERT INTO `collect_record` VALUES (1,4,1,1,'2026-11-18 00:03:01'),(2,4,1,2,'2026-11-11 08:32:00'),(3,4,1,3,'2026-11-13 10:22:00'),(4,4,2,5,'2026-11-14 09:10:00');
/*!40000 ALTER TABLE `collect_record` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `comment`
--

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
  KEY `idx_comment_guide` (`guide_id`,`parent_id`)
) ENGINE=InnoDB AUTO_INCREMENT=53 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='评论表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `comment`
--

LOCK TABLES `comment` WRITE;
/*!40000 ALTER TABLE `comment` DISABLE KEYS */;
INSERT INTO `comment` VALUES (1,1,4,0,'写得实用，收藏了',0,0,'2026-11-18 00:03:07'),(2,2,4,0,'刚去过，早上去真的对了！',8,0,'2026-11-11 08:30:00'),(3,2,4,0,'谢谢分享，周六就去',2,0,'2026-11-11 09:12:00'),(4,3,4,0,'月亮产房的熊猫宝宝太可爱了',15,0,'2026-11-13 10:20:00'),(5,3,4,0,'请问需要提前多久预约？',3,0,'2026-11-13 11:05:00');
/*!40000 ALTER TABLE `comment` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `destination`
--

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

--
-- Dumping data for table `destination`
--

LOCK TABLES `destination` WRITE;
/*!40000 ALTER TABLE `destination` DISABLE KEYS */;
INSERT INTO `destination` VALUES (1,'杭州','浙江省','杭州市','西湖风光与江南园林之城',NULL,5,1),(2,'三亚','海南省','三亚市','热带海滨度假胜地',NULL,4,1),(3,'成都','四川省','成都市','美食与熊猫之都',NULL,5,1);
/*!40000 ALTER TABLE `destination` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `guide`
--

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
  KEY `idx_guide_user` (`user_id`)
) ENGINE=InnoDB AUTO_INCREMENT=52 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='攻略表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `guide`
--

LOCK TABLES `guide` WRITE;
/*!40000 ALTER TABLE `guide` DISABLE KEYS */;
INSERT INTO `guide` VALUES (1,4,1,1,'西湖一日游全攻略','本地人带你玩转西湖，避坑指南','<h2>西湖一日游</h2><p>早上从断桥出发，沿白堤步行到孤山，中午在楼外楼用餐。下午乘船游湖，参观三潭印月。傍晚到苏堤看日落。</p>','/uploads/xihu.jpg',2,0,0,15,1,1,1,3,'2026-11-18 00:03:06','内容优质','2026-11-18 00:02:53',NULL),(2,4,2,1,'灵隐寺深度游：千年古刹的正确打开方式','飞檐斗拱间，藏着杭州最静谧的时光','<h2>灵隐寺简介</h2><p>灵隐寺始建于东晋，是江南著名古刹。建议清晨前往，避开人流。</p><h2>游览路线</h2><p>飞来峰造像 → 天王殿 → 大雄宝殿 → 华严殿。全程约2小时。</p><h2>实用贴士</h2><p>门票45元含飞来峰景区；寺内素面值得一试；着装需得体。</p>','/uploads/lingyin.jpg',2,0,1,8600,342,156,2,NULL,NULL,NULL,'2026-11-10 09:20:00',NULL),(3,4,1,3,'成都熊猫基地避坑指南：几点去才能看到最活跃的熊猫','亲身实测，早上7:30入园是黄金时间','<h2>为什么早去</h2><p>熊猫上午最活跃，10点后基本都在睡觉。7:30开门即入，直奔月亮产房。</p><h2>路线推荐</h2><p>月亮产房 → 太阳产房 → 成年大熊猫别墅 → 小熊猫区。反着走人少。</p><h2>交通</h2><p>地铁3号线熊猫大道站，转景区直通车；门票55元，建议提前网上预约。</p>','/uploads/panda.jpg',2,1,1,15203,890,421,3,NULL,NULL,NULL,'2026-11-12 14:05:00',NULL),(4,4,4,2,'三亚亲子游：带娃玩转亚龙湾的五天四夜','酒店、沙滩、亲子设施全攻略','<h2>行程安排</h2><p>D1抵达入住；D2亚龙湾沙滩；D3蜈支洲岛；D4热带天堂森林公园；D5返程。</p><h2>亲子贴士</h2><p>选择有儿童俱乐部的水上乐园酒店；备好防晒和驱蚊用品。</p>','/uploads/sanya.jpg',1,0,0,320,18,9,3,NULL,NULL,NULL,'2026-11-16 10:30:00',NULL),(5,4,3,1,'杭州美食探店：本地人常去的10家小店','避开网红店，这些才是真正的老味道','<h2>早餐</h2><p>新丰小吃的小笼、知味观的馄饨，人均15元吃到撑。</p><h2>正餐</h2><p>楼外楼虽有名但偏贵，本地人更爱去山外山、杭州酒家。</p>','/uploads/food.jpg',1,0,0,180,12,5,1,NULL,NULL,NULL,'2026-11-17 16:45:00',NULL),(6,4,2,1,'宋城千古情值不值得看？万字长文给你答案','含演出座位选择与购票避坑','<h2>结论</h2><p>值得一看，但选座很关键。建议买贵宾席，视野和性价比最佳。</p><h2>购票</h2><p>网上提前购票比现场便宜40元，需提前选场次。</p>','/uploads/songcheng.jpg',3,0,0,95,4,2,0,NULL,NULL,NULL,'2026-11-15 11:00:00',NULL);
/*!40000 ALTER TABLE `guide` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `guide_image`
--

DROP TABLE IF EXISTS `guide_image`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `guide_image` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `guide_id` bigint NOT NULL,
  `image_url` varchar(255) NOT NULL,
  `sort_order` int NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_guide_image` (`guide_id`)
) ENGINE=InnoDB AUTO_INCREMENT=52 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='攻略图片';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `guide_image`
--

LOCK TABLES `guide_image` WRITE;
/*!40000 ALTER TABLE `guide_image` DISABLE KEYS */;
INSERT INTO `guide_image` VALUES (1,1,'/uploads/xihu1.jpg',0),(2,1,'/uploads/xihu2.jpg',1),(3,2,'/uploads/lingyin1.jpg',0),(4,2,'/uploads/lingyin2.jpg',1),(5,3,'/uploads/panda1.jpg',0),(6,3,'/uploads/panda2.jpg',1);
/*!40000 ALTER TABLE `guide_image` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `guide_tag`
--

DROP TABLE IF EXISTS `guide_tag`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `guide_tag` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `guide_id` bigint NOT NULL,
  `tag_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_guide_tag` (`guide_id`,`tag_id`)
) ENGINE=InnoDB AUTO_INCREMENT=52 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='攻略标签关联';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `guide_tag`
--

LOCK TABLES `guide_tag` WRITE;
/*!40000 ALTER TABLE `guide_tag` DISABLE KEYS */;
INSERT INTO `guide_tag` VALUES (1,1,1),(2,1,3),(4,2,3),(3,2,5),(5,3,2),(6,3,3),(7,4,2),(8,5,3);
/*!40000 ALTER TABLE `guide_tag` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `like_record`
--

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
  UNIQUE KEY `uk_like` (`user_id`,`target_type`,`target_id`)
) ENGINE=InnoDB AUTO_INCREMENT=53 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='点赞记录';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `like_record`
--

LOCK TABLES `like_record` WRITE;
/*!40000 ALTER TABLE `like_record` DISABLE KEYS */;
INSERT INTO `like_record` VALUES (1,4,1,1,'2026-11-18 00:03:01'),(2,4,1,2,'2026-11-11 08:31:00'),(3,4,1,3,'2026-11-13 10:21:00'),(4,4,2,1,'2026-11-12 15:00:00');
/*!40000 ALTER TABLE `like_record` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `order_item`
--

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
  KEY `idx_order_item` (`order_id`)
) ENGINE=InnoDB AUTO_INCREMENT=54 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单明细';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `order_item`
--

LOCK TABLES `order_item` WRITE;
/*!40000 ALTER TABLE `order_item` DISABLE KEYS */;
INSERT INTO `order_item` VALUES (1,1,1,'西湖成人票',NULL,60.00,2,120.00),(2,2,4,'灵隐寺成人票','/uploads/lingyin.jpg',45.00,2,90.00),(3,3,6,'宋城成人票','/uploads/songcheng.jpg',320.00,2,640.00),(4,4,3,'西湖游船联票','/uploads/xihu.jpg',110.00,1,110.00),(5,5,7,'宋城亲子套票','/uploads/songcheng.jpg',500.00,1,500.00),(52,52,6,'宋城成人票',NULL,320.00,1,320.00),(53,53,6,'宋城成人票',NULL,320.00,2,640.00);
/*!40000 ALTER TABLE `order_item` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `orders`
--

DROP TABLE IF EXISTS `orders`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `orders` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `order_no` varchar(32) NOT NULL,
  `user_id` bigint NOT NULL,
  `total_amount` decimal(12,2) NOT NULL,
  `discount_amount` decimal(12,2) NOT NULL DEFAULT '0.00',
  `pay_amount` decimal(12,2) NOT NULL,
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '0待支付 1已支付 2已取消 3已使用',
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
  KEY `idx_order_user` (`user_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=54 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `orders`
--

LOCK TABLES `orders` WRITE;
/*!40000 ALTER TABLE `orders` DISABLE KEYS */;
INSERT INTO `orders` VALUES (1,'TG17949313983282662',4,120.00,0.00,120.00,1,'廖正秋','13900000000','2026-12-01','测试订单',2,'2026-11-18 00:03:19','2026-11-18 00:03:18','2026-11-18 00:03:19'),(2,'TG20261115001',4,90.00,0.00,90.00,1,'廖正秋','13900000000','2026-11-20','灵隐寺成人票2张',1,'2026-11-15 10:30:00','2026-11-15 10:25:00',NULL),(3,'TG20261116002',4,640.00,0.00,640.00,0,'廖正秋','13900000000','2026-11-25','宋城成人票2张',NULL,NULL,'2026-11-16 14:20:00',NULL),(4,'TG20261110003',4,110.00,0.00,110.00,2,'廖正秋','13900000000','2026-11-12','已取消测试单',NULL,NULL,'2026-11-10 09:00:00',NULL),(5,'TG20261105004',4,500.00,0.00,500.00,3,'廖正秋','13900000000','2026-11-08','亲子套票已使用',2,'2026-11-05 11:00:00','2026-11-05 10:55:00',NULL),(52,'TG17949952457930809',3,320.00,0.00,320.00,1,'联调测试','13800138000','2026-11-25','周末宋城一日游',1,'2026-11-18 17:47:26','2026-11-18 17:47:26','2026-11-18 17:47:26'),(53,'TG17949952522062510',3,640.00,0.00,640.00,2,'联调测试','13800138000','2026-11-26','取消回滚测试',NULL,NULL,'2026-11-18 17:47:32','2026-11-18 17:47:33');
/*!40000 ALTER TABLE `orders` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `payment`
--

DROP TABLE IF EXISTS `payment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `payment` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `order_id` bigint NOT NULL,
  `pay_no` varchar(32) NOT NULL,
  `amount` decimal(12,2) NOT NULL,
  `pay_type` tinyint DEFAULT '1' COMMENT '1支付宝 2微信',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '0处理中 1成功 2失败',
  `pay_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pay_no` (`pay_no`),
  UNIQUE KEY `uk_payment_order` (`order_id`)
) ENGINE=InnoDB AUTO_INCREMENT=53 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='支付记录（order_id唯一实现幂等）';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `payment`
--

LOCK TABLES `payment` WRITE;
/*!40000 ALTER TABLE `payment` DISABLE KEYS */;
INSERT INTO `payment` VALUES (1,1,'PAY179493139882568',120.00,2,1,'2026-11-18 00:03:19'),(2,2,'PAY20261115001',90.00,1,1,'2026-11-15 10:30:00'),(3,5,'PAY20261105004',500.00,2,1,'2026-11-05 11:00:00'),(52,52,'PAY1794995246323535',320.00,1,1,'2026-11-18 17:47:26');
/*!40000 ALTER TABLE `payment` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `product`
--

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
  KEY `idx_product_spot` (`spot_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=52 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='票种产品表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `product`
--

LOCK TABLES `product` WRITE;
/*!40000 ALTER TABLE `product` DISABLE KEYS */;
INSERT INTO `product` VALUES (1,1,'西湖成人票',1,NULL,NULL,60.00,60.00,198,38,'当日有效，需提前30分钟预约',1,'2026-11-17 23:53:24'),(2,1,'西湖学生票',1,NULL,NULL,30.00,30.00,100,18,'凭学生证入园，当日有效',1,'2026-11-17 23:53:24'),(3,4,'西湖游船联票',1,NULL,NULL,110.00,120.00,80,25,'当日有效，含游船一次',1,'2026-11-17 23:53:24'),(4,1,'灵隐寺成人票',2,NULL,NULL,45.00,45.00,300,52,'当日有效，含飞来峰景区',1,'2026-11-17 23:53:24'),(5,3,'灵隐寺人工讲解',2,NULL,NULL,80.00,100.00,50,12,'按场次，每场约60分钟',1,'2026-11-17 23:53:24'),(6,1,'宋城成人票',3,NULL,NULL,320.00,360.00,149,44,'含《宋城千古情》演出',1,'2026-11-17 23:53:24'),(7,2,'宋城亲子套票',3,NULL,NULL,500.00,560.00,60,17,'含2大1小，当日有效',1,'2026-11-17 23:53:24'),(8,1,'熊猫基地成人票',5,NULL,NULL,55.00,55.00,500,88,'当日有效，建议上午游览',1,'2026-11-17 23:53:24');
/*!40000 ALTER TABLE `product` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `role`
--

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

--
-- Dumping data for table `role`
--

LOCK TABLES `role` WRITE;
/*!40000 ALTER TABLE `role` DISABLE KEYS */;
INSERT INTO `role` VALUES (1,'注册用户','USER','发布攻略、评论互动、预订门票',1),(2,'管理员','ADMIN','用户管理、内容审核、订单处理、资源维护',1);
/*!40000 ALTER TABLE `role` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `scenic_spot`
--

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
  `view_count` int NOT NULL DEFAULT '0',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '0下架 1上架',
  PRIMARY KEY (`id`),
  KEY `idx_spot_dest` (`destination_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=52 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='景点表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `scenic_spot`
--

LOCK TABLES `scenic_spot` WRITE;
/*!40000 ALTER TABLE `scenic_spot` DISABLE KEYS */;
INSERT INTO `scenic_spot` VALUES (1,1,'西湖','中国十大风景名胜之一，以湖光山色著称',NULL,'杭州市西湖区龙井路1号',NULL,NULL,NULL,0.00,4.9,12590,1),(2,1,'灵隐寺','江南著名古刹，始建于东晋',NULL,'杭州市西湖区灵隐路法云弄1号',NULL,NULL,NULL,45.00,4.8,8640,1),(3,1,'宋城','大型宋代文化主题公园',NULL,'杭州市西湖区之江路148号',NULL,NULL,NULL,320.00,4.7,5321,1),(4,2,'亚龙湾','被誉为东方夏威夷的热带海湾',NULL,'三亚市吉阳区亚龙湾',NULL,NULL,NULL,0.00,4.8,7212,1),(5,3,'大熊猫繁育研究基地','观赏大熊猫的必去之地',NULL,'成都市成华区熊猫大道1375号',NULL,NULL,NULL,55.00,4.9,9870,1);
/*!40000 ALTER TABLE `scenic_spot` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `spot_image`
--

DROP TABLE IF EXISTS `spot_image`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `spot_image` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `spot_id` bigint NOT NULL,
  `image_url` varchar(255) NOT NULL,
  `sort_order` int NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_spot_image` (`spot_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='景点图片';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `spot_image`
--

LOCK TABLES `spot_image` WRITE;
/*!40000 ALTER TABLE `spot_image` DISABLE KEYS */;
/*!40000 ALTER TABLE `spot_image` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `tag`
--

DROP TABLE IF EXISTS `tag`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tag` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `tag_name` varchar(50) NOT NULL,
  `status` tinyint NOT NULL DEFAULT '1',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tag_name` (`tag_name`)
) ENGINE=InnoDB AUTO_INCREMENT=52 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='标签表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `tag`
--

LOCK TABLES `tag` WRITE;
/*!40000 ALTER TABLE `tag` DISABLE KEYS */;
INSERT INTO `tag` VALUES (1,'周末游',1),(2,'亲子',1),(3,'拍照打卡',1),(4,'免费景点',1),(5,'深度游',1);
/*!40000 ALTER TABLE `tag` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `user`
--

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
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '0禁用 1正常',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT NULL,
  `last_login_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  UNIQUE KEY `uk_phone` (`phone`),
  UNIQUE KEY `uk_email` (`email`)
) ENGINE=InnoDB AUTO_INCREMENT=52 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `user`
--

LOCK TABLES `user` WRITE;
/*!40000 ALTER TABLE `user` DISABLE KEYS */;
INSERT INTO `user` VALUES (3,'admin','$2a$10$N7jUdU6TfDJFsrPukqfFDOPR.wHv3XCVnJbG0l0FzxY/tVzF2knvq','管理员',NULL,'13800000000','admin@example.com',0,NULL,NULL,1,'2026-11-18 00:02:27',NULL,'2026-11-18 18:01:54'),(4,'demo','$2a$10$d4yVgI2PpyLH4G1v3r6F/en/VCpD4F5kEpcaV0JJGvrmTvqvcwesK','演示用户',NULL,'13900000000','demo@example.com',0,NULL,NULL,1,'2026-11-18 00:02:27',NULL,'2026-11-18 01:43:12');
/*!40000 ALTER TABLE `user` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `user_role`
--

DROP TABLE IF EXISTS `user_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_role` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `role_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_role` (`user_id`,`role_id`)
) ENGINE=InnoDB AUTO_INCREMENT=52 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户角色关联';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `user_role`
--

LOCK TABLES `user_role` WRITE;
/*!40000 ALTER TABLE `user_role` DISABLE KEYS */;
INSERT INTO `user_role` VALUES (3,3,2),(4,4,1);
/*!40000 ALTER TABLE `user_role` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping routines for database 'travel_guide'
--
SET @@SESSION.SQL_LOG_BIN = @MYSQLDUMP_TEMP_LOG_BIN;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-11-18 18:03:40
