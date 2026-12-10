-- =============================================================
-- 10 修正 08 脚本执行时的字符集问题
-- 08 脚本在未指定 --default-character-set 的客户端里执行，
-- 中文注释被按 latin1 存进了数据字典，这里用 utf8mb4 重写一遍。
-- 幂等：可重复执行
-- 必须在 utf8mb4 客户端下执行：
--   mysql --default-character-set=utf8mb4 -uroot -p123456 travel_guide < 10-fix-comments.sql
-- =============================================================

USE travel_guide;
SET NAMES utf8mb4;

ALTER TABLE `user_follow`
  COMMENT = '用户关注关系',
  MODIFY COLUMN `follower_id` bigint NOT NULL COMMENT '关注者（粉丝）',
  MODIFY COLUMN `followee_id` bigint NOT NULL COMMENT '被关注者（作者）';

ALTER TABLE `notification`
  COMMENT = '站内消息通知',
  MODIFY COLUMN `user_id`     bigint      NOT NULL COMMENT '接收者',
  MODIFY COLUMN `actor_id`    bigint      DEFAULT NULL COMMENT '触发者，系统消息为空',
  MODIFY COLUMN `type`        varchar(20) NOT NULL COMMENT 'LIKE 点赞 / COMMENT 评论 / REPLY 回复 / FOLLOW 关注 / AUDIT 审核 / REVIEW 评价回复',
  MODIFY COLUMN `title`       varchar(100) NOT NULL COMMENT '消息标题',
  MODIFY COLUMN `content`     varchar(500) DEFAULT NULL COMMENT '正文内容',
  MODIFY COLUMN `target_type` varchar(20)  DEFAULT NULL COMMENT 'GUIDE / SPOT / USER / REVIEW',
  MODIFY COLUMN `target_id`   bigint       DEFAULT NULL COMMENT '目标 ID（多态关联）',
  MODIFY COLUMN `is_read`     tinyint      NOT NULL DEFAULT '0' COMMENT '0 未读 1 已读';
