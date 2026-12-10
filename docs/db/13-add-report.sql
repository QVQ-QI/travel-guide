-- =============================================================
-- 第七阶段：举报与内容申诉
-- 一张 report 表同时承载两种单据：
--   kind = 1 举报（用户 → 别人的内容）
--   kind = 2 申诉（作者 → 平台处置结果）
-- 两者流程完全一致（待处理 → 成立/驳回 + 处理备注 + 回执通知），
-- 合成一张表后台一个池子就能处理完，也便于统计"治理动作"总量。
-- =============================================================
SET NAMES utf8mb4;
USE travel_guide;

CREATE TABLE IF NOT EXISTS `report` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `kind`          TINYINT      NOT NULL DEFAULT 1 COMMENT '类型：1举报 2申诉',
  `reporter_id`   BIGINT       NOT NULL COMMENT '举报人/申诉人',
  `target_type`   VARCHAR(16)  NOT NULL COMMENT '对象类型：GUIDE/COMMENT/USER',
  `target_id`     BIGINT       NOT NULL COMMENT '对象ID',
  `reason_type`   VARCHAR(24)  NOT NULL COMMENT '原因分类：广告营销/内容抄袭/…',
  `reason`        VARCHAR(500) DEFAULT NULL COMMENT '补充说明',
  `snapshot`      VARCHAR(500) DEFAULT NULL COMMENT '提交时的内容快照，对象被删后仍可回看',
  `status`        TINYINT      NOT NULL DEFAULT 0 COMMENT '状态：0待处理 1成立 2驳回',
  `action`        VARCHAR(16)  DEFAULT NULL COMMENT '处置动作：NONE/HIDE/OFFLINE/DISABLE',
  `handle_remark` VARCHAR(300) DEFAULT NULL COMMENT '处理备注（发给举报人/申诉人）',
  `handler_id`    BIGINT       DEFAULT NULL COMMENT '处理人',
  `handle_time`   DATETIME     DEFAULT NULL COMMENT '处理时间',
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
  PRIMARY KEY (`id`),
  KEY `idx_status` (`status`, `create_time`),
  KEY `idx_target` (`target_type`, `target_id`),
  KEY `idx_reporter` (`reporter_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='举报与申诉';
