-- =============================================================
-- 08 关注关系 + 消息通知
-- 执行：mysql -uroot -p123456 travel_guide < docs/db/08-add-follow-notify.sql
-- 幂等：可重复执行
-- =============================================================

USE travel_guide;
-- 中文注释必须显式声明客户端字符集，否则会按 latin1 存成乱码
SET NAMES utf8mb4;

-- 1. 关注关系表 -------------------------------------------------
CREATE TABLE IF NOT EXISTS `user_follow` (
  `id`          bigint       NOT NULL AUTO_INCREMENT,
  `follower_id` bigint       NOT NULL COMMENT '关注者（粉丝）',
  `followee_id` bigint       NOT NULL COMMENT '被关注者（作者）',
  `create_time` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_follow` (`follower_id`, `followee_id`) COMMENT '同一对关系只能有一条，天然防重复关注',
  KEY `idx_followee` (`followee_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户关注关系';

-- 2. 消息通知表 -------------------------------------------------
CREATE TABLE IF NOT EXISTS `notification` (
  `id`          bigint       NOT NULL AUTO_INCREMENT,
  `user_id`     bigint       NOT NULL COMMENT '接收者',
  `actor_id`    bigint       DEFAULT NULL COMMENT '触发者，系统消息为空',
  `type`        varchar(20)  NOT NULL COMMENT 'LIKE 点赞 / COMMENT 评论 / REPLY 回复 / FOLLOW 关注 / AUDIT 审核 / REVIEW 评价回复',
  `title`       varchar(100) NOT NULL,
  `content`     varchar(500) DEFAULT NULL,
  `target_type` varchar(20)  DEFAULT NULL COMMENT 'GUIDE / SPOT / USER / REVIEW',
  `target_id`   bigint       DEFAULT NULL,
  `is_read`     tinyint      NOT NULL DEFAULT '0' COMMENT '0 未读 1 已读',
  `create_time` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_read` (`user_id`, `is_read`, `create_time`) COMMENT '未读数统计与列表共用',
  KEY `idx_user_time` (`user_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='站内消息通知';

-- 3. 用户表补关注/粉丝计数 ---------------------------------------
-- 计数冗余存储，关注/取关时同步维护，避免粉丝列表每行再套一层 count(*)
SET @c1 = (SELECT COUNT(*) FROM information_schema.COLUMNS
           WHERE TABLE_SCHEMA='travel_guide' AND TABLE_NAME='user' AND COLUMN_NAME='follower_count');
SET @s1 = IF(@c1=0, 'ALTER TABLE `user` ADD COLUMN `follower_count` int NOT NULL DEFAULT 0 COMMENT ''粉丝数'' AFTER `signature`', 'SELECT 1');
PREPARE st1 FROM @s1; EXECUTE st1; DEALLOCATE PREPARE st1;

SET @c2 = (SELECT COUNT(*) FROM information_schema.COLUMNS
           WHERE TABLE_SCHEMA='travel_guide' AND TABLE_NAME='user' AND COLUMN_NAME='following_count');
SET @s2 = IF(@c2=0, 'ALTER TABLE `user` ADD COLUMN `following_count` int NOT NULL DEFAULT 0 COMMENT ''关注数'' AFTER `follower_count`', 'SELECT 1');
PREPARE st2 FROM @s2; EXECUTE st2; DEALLOCATE PREPARE st2;

-- 4. 计数回填（按关系表实际值校正，重复执行安全） --------------------
UPDATE `user` u SET
  u.follower_count  = (SELECT COUNT(*) FROM user_follow f WHERE f.followee_id = u.id),
  u.following_count = (SELECT COUNT(*) FROM user_follow f WHERE f.follower_id = u.id);
