-- =============================================================
-- 第十阶段：浏览足迹
-- 一人一内容只留一条：重复访问更新 visit_time 并累加 visit_count，
-- 这样列表不会出现同一篇攻略刷屏，又能看出「这篇我反复看」。
-- 不做物理删除记录，用户可以在足迹页单条删除或一键清空。
-- =============================================================
SET NAMES utf8mb4;
USE travel_guide;

CREATE TABLE IF NOT EXISTS `browse_history` (
  `id`          BIGINT   NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `user_id`     BIGINT   NOT NULL COMMENT '用户ID',
  `target_type` TINYINT  NOT NULL COMMENT '类型：1攻略 2景点',
  `target_id`   BIGINT   NOT NULL COMMENT '目标ID',
  `visit_time`  DATETIME NOT NULL COMMENT '最近一次访问时间',
  `visit_count` INT      NOT NULL DEFAULT 1 COMMENT '累计访问次数',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_target` (`user_id`, `target_type`, `target_id`),
  KEY `idx_user_time` (`user_id`, `visit_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '浏览足迹';
