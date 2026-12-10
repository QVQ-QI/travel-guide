-- =============================================================
-- 第十阶段：浏览足迹演示数据
-- 给 demo 用户造一批「今天 / 昨天 / 前天 / 更早」的足迹，方便演示时间分组。
-- 可重复执行：已存在的关系保留原访问时间，不会把历史记录刷成刚刚。
-- =============================================================
SET NAMES utf8mb4;
USE travel_guide;

-- demo 看过的 4 篇公开攻略：3 小时前 / 26 小时前 / 50 小时前 / 100 小时前
INSERT INTO `browse_history` (`user_id`, `target_type`, `target_id`, `visit_time`, `visit_count`)
SELECT 4, 1, g.id,
       CASE g.id
         WHEN 1 THEN DATE_SUB(NOW(), INTERVAL 3 HOUR)
         WHEN 2 THEN DATE_SUB(NOW(), INTERVAL 26 HOUR)
         WHEN 3 THEN DATE_SUB(NOW(), INTERVAL 50 HOUR)
         ELSE DATE_SUB(NOW(), INTERVAL 100 HOUR)
       END,
       1
FROM `guide` g
WHERE g.status = 2 AND g.id IN (1, 2, 3, 5)
ON DUPLICATE KEY UPDATE `visit_count` = `visit_count`;

-- demo 看过的 2 个景点：8 小时前（看了 2 次）/ 30 小时前（看了 3 次）
INSERT INTO `browse_history` (`user_id`, `target_type`, `target_id`, `visit_time`, `visit_count`)
SELECT 4, 2, s.id,
       CASE s.id
         WHEN 1 THEN DATE_SUB(NOW(), INTERVAL 8 HOUR)
         ELSE DATE_SUB(NOW(), INTERVAL 30 HOUR)
       END,
       CASE s.id WHEN 1 THEN 2 ELSE 3 END
FROM `scenic_spot` s
WHERE s.id IN (1, 2)
ON DUPLICATE KEY UPDATE `visit_count` = `visit_count`;
