-- =============================================================
-- 演示数据：举报池与一条待处理申诉
-- 故事情节尽量贴近真实运营：
--   1) 林小满 举报「杭州美食探店」疑似软广              → 待处理
--   2) demo   举报一条评论区留微信号的广告评论          → 待处理
--   3) 一路向南 举报「灵隐寺」内容不实，经核实为个人体验 → 已驳回
--   4) 一路向南 举报一条人身攻击评论，已屏蔽            → 已成立
--   5) demo 的《莫干山两天一夜》被下架，作者发起申诉     → 待处理
-- 本脚本可重复执行：先清空 report，再按条件补齐攻略与评论。
-- =============================================================
SET NAMES utf8mb4;
USE travel_guide;

-- ---------- 被下架的那篇攻略（申诉对象） ----------
INSERT INTO `guide`
  (user_id, category_id, destination_id, title, summary, content, cover_image,
   status, is_top, is_essence, view_count, like_count, collect_count, comment_count,
   audit_by, audit_time, audit_remark, create_time, update_time)
SELECT 4, 1, 1,
  '莫干山两天一夜：竹林、民宿与萤火虫',
  '不赶景点，只住一晚山里的民宿，看竹林起雾',
  '<p>周五下班出发，高铁到德清站，民宿老板来接。晚饭是笋干烧肉和一碗热汤，院子里能看到萤火虫。</p><p>第二天早上五点起雾，整片竹林像泡在牛奶里。走了两个小时山路，回来吃一碗面，退房回城。</p><p>民宿是「竹里」那一排的第三家，老板姓陈，人很实在，早餐的笋干是自己晒的。</p>',
  '/uploads/spot-xihu.jpg', 4, 0, 0, 126, 12, 8, 3,
  3, DATE_SUB(NOW(), INTERVAL 2 DAY), '疑似含民宿商业推广，暂时下架复核',
  DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)
WHERE NOT EXISTS (SELECT 1 FROM (SELECT id FROM `guide` WHERE title = '莫干山两天一夜：竹林、民宿与萤火虫') t);

-- ---------- 两条用于举报的评论 ----------
-- 广告评论（待举报）
INSERT INTO `comment` (guide_id, user_id, parent_id, content, like_count, status, create_time)
SELECT 5, 300, 0, '想去这几家店！求老板微信，加我 vx：meishi2026 发你详细地址～',
       0, 0, DATE_SUB(NOW(), INTERVAL 3 DAY)
WHERE NOT EXISTS (SELECT 1 FROM (SELECT id FROM `comment` WHERE content LIKE '%meishi2026%') t);

-- 人身攻击评论（已被屏蔽，对应"已成立"的举报）
INSERT INTO `comment` (guide_id, user_id, parent_id, content, like_count, status, create_time)
SELECT 2, 301, 0, '写得什么乱七八糟的，这种水平也敢发出来？',
       0, 1, DATE_SUB(NOW(), INTERVAL 6 DAY)
WHERE NOT EXISTS (SELECT 1 FROM (SELECT id FROM `comment` WHERE content LIKE '%这种水平也敢发出来%') t);

-- ---------- 清空并重建举报单 ----------
DELETE FROM `report`;

-- ---------- 复位被验证脚本改动过的状态 ----------
-- 这条演示线会被反复跑：申诉通过后攻略会变公开、举报成立后评论会屏蔽，
-- 先把三处状态摆回"待处理"的起点，再重建单据，脚本才能重复执行。
UPDATE `guide` SET status = 4,
  audit_remark = '疑似含民宿商业推广，暂时下架复核',
  audit_time = DATE_SUB(NOW(), INTERVAL 2 DAY)
WHERE title = '莫干山两天一夜：竹林、民宿与萤火虫';
-- 演示里管理员会把「杭州美食探店」按软广下架，复位成公开状态
UPDATE `guide` SET status = 2, audit_remark = NULL WHERE title = '杭州美食探店：本地人常去的10家小店';
UPDATE `comment` SET status = 0 WHERE content LIKE '%meishi2026%';
UPDATE `comment` SET status = 1 WHERE content LIKE '%这种水平也敢发出来%';
UPDATE `user` SET status = 1 WHERE id = 301;
UPDATE `guide` g SET comment_count =
  (SELECT COUNT(*) FROM `comment` c WHERE c.guide_id = g.id AND c.status = 0)
WHERE g.id IN (2, 5) OR g.title = '莫干山两天一夜：竹林、民宿与萤火虫';

-- 1) 待处理：举报攻略疑似软广
INSERT INTO `report`
  (id, kind, reporter_id, target_type, target_id, reason_type, reason, snapshot, status, create_time)
SELECT 1, 1, 300, 'GUIDE', 5, '广告营销',
       '10 家店里有 4 家反复出现同一个订餐电话，怀疑是商家软文。',
       '杭州美食探店：本地人常去的10家小店', 0, DATE_SUB(NOW(), INTERVAL 1 DAY)
FROM DUAL;

-- 2) 待处理：举报评论区广告
INSERT INTO `report`
  (id, kind, reporter_id, target_type, target_id, reason_type, reason, snapshot, status, create_time)
SELECT 2, 1, 4, 'COMMENT', c.id, '垃圾广告',
       '在评论区留微信号拉人，影响阅读。',
       LEFT(c.content, 200), 0, DATE_SUB(NOW(), INTERVAL 5 HOUR)
FROM `comment` c WHERE c.content LIKE '%meishi2026%' LIMIT 1;

-- 3) 已驳回：举报内容不实，核实后不成立
INSERT INTO `report`
  (id, kind, reporter_id, target_type, target_id, reason_type, reason, snapshot,
   status, action, handle_remark, handler_id, handle_time, create_time)
SELECT 3, 1, 301, 'GUIDE', 2, '虚假信息',
       '说灵隐寺早上六点开门，我去了还没开。',
       '灵隐寺深度游：千年古刹的正确打开方式',
       2, 'NONE', '经核实当日为节假日临时调整，作者描述属常规情况，不构成虚假信息。',
       3, DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)
FROM DUAL;

-- 4) 已成立：举报人身攻击，评论已屏蔽
INSERT INTO `report`
  (id, kind, reporter_id, target_type, target_id, reason_type, reason, snapshot,
   status, action, handle_remark, handler_id, handle_time, create_time)
SELECT 4, 1, 301, 'COMMENT', c.id, '人身攻击',
       '语气恶劣，攻击作者。',
       LEFT(c.content, 200),
       1, 'HIDE', '已屏蔽该评论并提醒用户文明发言。',
       3, DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_SUB(NOW(), INTERVAL 6 DAY)
FROM `comment` c WHERE c.content LIKE '%这种水平也敢发出来%' LIMIT 1;

-- 5) 待处理：作者对下架提出申诉
INSERT INTO `report`
  (id, kind, reporter_id, target_type, target_id, reason_type, reason, snapshot, status, create_time)
SELECT 5, 2, 4, 'GUIDE', g.id, '误判违规',
       '民宿是我自己花钱住的，没有合作也没有推广链接。文中的店名是老板同意后才写的，可以补充入住凭证。',
       '莫干山两天一夜：竹林、民宿与萤火虫', 0, DATE_SUB(NOW(), INTERVAL 1 DAY)
FROM `guide` g WHERE g.title = '莫干山两天一夜：竹林、民宿与萤火虫' LIMIT 1;

ALTER TABLE `report` AUTO_INCREMENT = 100;

-- 校对
SELECT id, kind, reporter_id, target_type, target_id, reason_type, status, action FROM `report` ORDER BY id;
