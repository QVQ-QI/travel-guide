-- ============================================================
-- 数据一致性修复
-- 背景：种子数据里的冗余计数（comment_count / like_count / rating）
--       是直接写死的估值，和明细表对不上。答辩时若被抽查会露馅。
-- 做法：补齐缺失的明细记录，再按明细重算所有冗余计数。
-- 可重复执行：插入前都做存在性判断，重算本身幂等。
-- ============================================================
SET NAMES utf8mb4;
USE travel_guide;

-- ---------- 1. 补齐攻略 1 的点赞（原计数 5，明细只有 1 条） ----------
INSERT INTO `like_record` (user_id, target_type, target_id, create_time)
SELECT u.uid, 1, 1, DATE_SUB(NOW(), INTERVAL u.h HOUR)
FROM (
    SELECT 52 AS uid, 5 AS h
    UNION ALL SELECT 300, 9
    UNION ALL SELECT 301, 14
    UNION ALL SELECT 302, 20
) u
WHERE NOT EXISTS (
    SELECT 1 FROM `like_record` l
    WHERE l.user_id = u.uid AND l.target_type = 1 AND l.target_id = 1
);

-- ---------- 2. 补齐攻略 1 的评论（原计数 5，明细只有 demo 的 1 条） ----------
INSERT INTO `comment` (guide_id, user_id, content, parent_id, like_count, status, create_time)
SELECT 1, u.uid, u.txt, 0, u.likes, 0, DATE_SUB(NOW(), INTERVAL u.h HOUR)
FROM (
    SELECT 300 AS uid, '断桥早上六点确实没人，我拍了半小时照片' AS txt, 26 AS h, 3 AS likes
    UNION ALL SELECT 301, '请问灵隐寺和西湖一天跑得完吗？', 31, 1
    UNION ALL SELECT 302, '收藏了，下个月去杭州就按这个路线走', 36, 2
    UNION ALL SELECT 52,  '西湖游船值得坐，尤其傍晚那一班，雷峰塔方向光线最好', 44, 4
) u
WHERE NOT EXISTS (
    SELECT 1 FROM `comment` c WHERE c.guide_id = 1 AND c.user_id = u.uid
);

-- ---------- 3. 补齐攻略 3 的评论（原计数 3，明细只有 2 条） ----------
INSERT INTO `comment` (guide_id, user_id, content, parent_id, like_count, status, create_time)
SELECT 3, 300, '月亮产房几点去人最少？带孩子怕排队', 0, 1, 0, DATE_SUB(NOW(), INTERVAL 40 HOUR)
WHERE NOT EXISTS (
    SELECT 1 FROM `comment` c WHERE c.guide_id = 3 AND c.user_id = 300
);

-- ---------- 4. 按明细重算攻略冗余计数 ----------
UPDATE `guide` g SET
    g.comment_count = (SELECT COUNT(*) FROM `comment` c WHERE c.guide_id = g.id AND c.status = 0),
    g.like_count    = (SELECT COUNT(*) FROM `like_record` l WHERE l.target_type = 1 AND l.target_id = g.id),
    g.collect_count = (SELECT COUNT(*) FROM `collect_record` c WHERE c.target_type = 1 AND c.target_id = g.id);

-- ---------- 5. 按已通过评价重算景点评分；零评价归 0 而不是 5.0 ----------
UPDATE `scenic_spot` s SET
    s.review_count = (SELECT COUNT(*) FROM `review` r WHERE r.spot_id = s.id AND r.status = 1),
    s.rating = IFNULL((SELECT ROUND(AVG(r.rating), 1) FROM `review` r
                       WHERE r.spot_id = s.id AND r.status = 1), 0);

-- ---------- 6. 补一条待审核退款，避免后台「退款审核」页面空着 ----------
INSERT INTO `refund` (refund_no, order_id, user_id, amount, reason, status, apply_time)
SELECT CONCAT('RF', DATE_FORMAT(NOW(), '%Y%m%d%H%i%s')), o.id, o.user_id, o.pay_amount,
       '临时有事去不了，申请退款', 0, DATE_SUB(NOW(), INTERVAL 3 HOUR)
FROM `orders` o
WHERE o.id = 303 AND o.status = 1
  AND NOT EXISTS (SELECT 1 FROM `refund` r WHERE r.order_id = o.id);

-- ---------- 核对结果 ----------
SELECT '攻略计数核对' AS chk;
SELECT g.id, LEFT(g.title, 14) title, g.comment_count 评论, g.like_count 点赞, g.collect_count 收藏
FROM `guide` g WHERE g.status = 2 ORDER BY g.id;

SELECT '景点评分核对' AS chk;
SELECT s.id, LEFT(s.name, 12) name, s.rating 评分, s.review_count 评价数 FROM `scenic_spot` s ORDER BY s.id;

SELECT '退款单据' AS chk;
SELECT r.id, r.order_id, r.amount, r.status, r.reason FROM `refund` r ORDER BY r.id;
