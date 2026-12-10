SET NAMES utf8mb4;
USE travel_guide;

-- ============================================================
-- 第八阶段：标签体系 + 攻略草稿箱 演示数据
-- 可重复执行：先清掉本脚本造的数据，再重建
-- ============================================================

-- ---------- 1. 让「免费景点」标签也有内容，否则筛选条点进去是空页 ----------
DELETE FROM `guide_tag`
WHERE guide_id = 1 AND tag_id = (SELECT id FROM `tag` WHERE tag_name = '免费景点' LIMIT 1);
INSERT INTO `guide_tag` (guide_id, tag_id)
SELECT 1, id FROM `tag` WHERE tag_name = '免费景点' LIMIT 1;

-- ---------- 2. 草稿箱演示数据：清掉 demo 的旧草稿 ----------
DELETE FROM `guide`
WHERE user_id = (SELECT id FROM `user` WHERE username = 'demo' LIMIT 1) AND status = 0;

-- 有完整内容、只差封面的草稿
INSERT INTO `guide` (user_id, category_id, destination_id, title, summary, content, cover_image, status, create_time, update_time)
SELECT u.id, 1, 1,
       '苏州两日：园林与评弹的慢周末',
       '写到一半先去吃饭了，回来继续补',
       '<p>第一天从拙政园开始，早上八点前进园几乎没有人。</p><p>下午去平江路听了一场评弹，茶馆在巷子深处……</p>',
       '/art/cover-default.svg', 0,
       DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)
FROM `user` u WHERE u.username = 'demo' LIMIT 1;

-- 只有标题、正文还空着的草稿
INSERT INTO `guide` (user_id, title, content, status, create_time, update_time)
SELECT u.id, '青岛看海计划（待补充）', '', 0,
       DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)
FROM `user` u WHERE u.username = 'demo' LIMIT 1;

-- ---------- 3. 校验 ----------
SELECT g.id, g.title, g.status, COUNT(gt.id) tag_cnt
FROM `guide` g LEFT JOIN `guide_tag` gt ON gt.guide_id = g.id
WHERE g.status = 0 GROUP BY g.id;
SELECT t.tag_name, COUNT(DISTINCT g.id) cnt
FROM `tag` t
LEFT JOIN `guide_tag` gt ON gt.tag_id = t.id
LEFT JOIN `guide` g ON g.id = gt.guide_id AND g.status = 2
GROUP BY t.id ORDER BY cnt DESC;
