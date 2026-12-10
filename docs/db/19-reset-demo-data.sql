-- =============================================================
-- 演示数据复位：把 demo 账号恢复到种子状态
-- 用途：跑完验证脚本 / 答辩演示前执行一次，清掉测试产生的订单、券、购物车
-- 可重复执行，不会动其他用户的正常数据
-- =============================================================
SET NAMES utf8mb4;
USE travel_guide;

-- ---------- 1. 清掉 demo 的测试订单（种子演示单固定为 id 1-5） ----------
CREATE TEMPORARY TABLE IF NOT EXISTS tmp_demo_orders (id BIGINT PRIMARY KEY);
TRUNCATE TABLE tmp_demo_orders;
INSERT INTO tmp_demo_orders (id)
SELECT id FROM `orders` WHERE user_id = (SELECT id FROM `user` WHERE username = 'demo')
  AND id NOT IN (1, 2, 3, 4, 5);

DELETE FROM `payment`    WHERE order_id IN (SELECT id FROM tmp_demo_orders);
DELETE FROM `refund`     WHERE order_id IN (SELECT id FROM tmp_demo_orders);
DELETE FROM `order_item` WHERE order_id IN (SELECT id FROM tmp_demo_orders);
DELETE FROM `orders`     WHERE id IN (SELECT id FROM tmp_demo_orders);

-- 通知里指向已不存在的订单，点进去会是空页面，一并清掉
DELETE n FROM `notification` n
WHERE n.target_type = 'ORDER'
  AND NOT EXISTS (SELECT 1 FROM `orders` o WHERE o.id = n.target_id);

-- ---------- 2. 优惠券恢复种子：demo 只留「满200减30 / 西湖8.5折 / 一张已过期」 ----------
DELETE FROM `user_coupon` WHERE user_id = (SELECT id FROM `user` WHERE username = 'demo');
INSERT INTO `user_coupon` (`user_id`,`coupon_id`,`status`,`order_id`,`receive_time`,`use_time`,`expire_time`) VALUES
 ((SELECT id FROM `user` WHERE username='demo'),2,0,NULL,NOW() - INTERVAL 2 DAY,NULL,NOW() + INTERVAL 30 DAY),
 ((SELECT id FROM `user` WHERE username='demo'),3,0,NULL,NOW() - INTERVAL 1 DAY,NULL,NOW() + INTERVAL 20 DAY),
 ((SELECT id FROM `user` WHERE username='demo'),6,2,NULL,NOW() - INTERVAL 40 DAY,NULL,NOW() - INTERVAL 3 DAY);

-- 发行量按实际领取记录重算，避免测试删记录后 taken 虚高
UPDATE `coupon` c SET c.taken = (SELECT COUNT(*) FROM `user_coupon` uc WHERE uc.coupon_id = c.id);

-- ---------- 3. 购物车恢复种子 ----------
DELETE FROM `cart_item` WHERE user_id = (SELECT id FROM `user` WHERE username = 'demo');
INSERT INTO `cart_item` (`user_id`,`product_id`,`quantity`,`selected`,`create_time`) VALUES
 ((SELECT id FROM `user` WHERE username='demo'),2,2,1,NOW() - INTERVAL 1 DAY),
 ((SELECT id FROM `user` WHERE username='demo'),8,1,1,NOW() - INTERVAL 1 DAY);

-- ---------- 4. 清掉测试账号残留（qa/qc 开头的自动化账号） ----------
DELETE FROM `user_coupon`   WHERE user_id IN (SELECT id FROM `user` WHERE username REGEXP '^(qa|qc)[0-9]+$');
DELETE FROM `cart_item`     WHERE user_id IN (SELECT id FROM `user` WHERE username REGEXP '^(qa|qc)[0-9]+$');
DELETE FROM `browse_history` WHERE user_id IN (SELECT id FROM `user` WHERE username REGEXP '^(qa|qc)[0-9]+$');
DELETE FROM `notification`  WHERE user_id IN (SELECT id FROM `user` WHERE username REGEXP '^(qa|qc)[0-9]+$');
DELETE FROM `user`          WHERE username REGEXP '^(qa|qc)[0-9]+$';

-- ---------- 5. 冗余计数统一重算，保证列表与详情对得上 ----------
UPDATE `guide` g SET
  g.comment_count = (SELECT COUNT(*) FROM `comment` c WHERE c.guide_id = g.id AND c.status = 0),
  g.like_count    = (SELECT COUNT(*) FROM `like_record` l WHERE l.target_type = 1 AND l.target_id = g.id),
  g.collect_count = (SELECT COUNT(*) FROM `collect_record` cr WHERE cr.target_type = 1 AND cr.target_id = g.id);

UPDATE `scenic_spot` s SET
  s.rating       = (SELECT IFNULL(ROUND(AVG(r.rating), 2), 0) FROM `review` r WHERE r.spot_id = s.id AND r.status = 1),
  s.review_count = (SELECT COUNT(*) FROM `review` r WHERE r.spot_id = s.id AND r.status = 1);

UPDATE `user` u SET
  u.follower_count = (SELECT COUNT(*) FROM `user_follow` f WHERE f.followee_id = u.id);

DROP TEMPORARY TABLE IF EXISTS tmp_demo_orders;

-- ---------- 核对 ----------
SELECT 'demo 订单' AS item, COUNT(*) AS n FROM `orders` WHERE user_id = (SELECT id FROM `user` WHERE username='demo')
UNION ALL SELECT 'demo 购物车', COUNT(*) FROM `cart_item` WHERE user_id = (SELECT id FROM `user` WHERE username='demo')
UNION ALL SELECT 'demo 优惠券', COUNT(*) FROM `user_coupon` WHERE user_id = (SELECT id FROM `user` WHERE username='demo')
UNION ALL SELECT '测试账号残留', COUNT(*) FROM `user` WHERE username REGEXP '^(qa|qc)[0-9]+$';
