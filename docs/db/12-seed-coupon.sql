-- =============================================================
-- 优惠券演示数据
-- 券 id 固定，方便 seed 重复执行；demo 的券每次清空重建
-- =============================================================
SET NAMES utf8mb4;
USE travel_guide;

DELETE FROM `user_coupon` WHERE `user_id` = (SELECT id FROM `user` WHERE username = 'demo');

INSERT INTO `coupon` (`id`,`name`,`type`,`threshold`,`discount_value`,`max_discount`,`scope`,`scope_id`,
                      `total`,`taken`,`per_user`,`start_time`,`end_time`,`status`,`remark`,`create_time`) VALUES
 (1,'新人首单券',1,0.00,10.00,NULL,0,NULL,1000,0,1,NOW() - INTERVAL 7 DAY,NOW() + INTERVAL 60 DAY,1,'新用户专享，全场通用，无门槛',NOW()),
 (2,'春日踏青券',1,200.00,30.00,NULL,0,NULL,500,1,2,NOW() - INTERVAL 3 DAY,NOW() + INTERVAL 30 DAY,1,'全场通用，每单限用一张',NOW()),
 (3,'西湖畅游折扣券',2,100.00,0.85,50.00,1,1,300,1,1,NOW() - INTERVAL 2 DAY,NOW() + INTERVAL 20 DAY,1,'仅限西湖景区票种，最高减 50 元',NOW()),
 (4,'周末专享券',1,300.00,50.00,NULL,0,NULL,200,0,1,NOW() - INTERVAL 1 DAY,NOW() + INTERVAL 14 DAY,1,'满 300 减 50，周末出行更划算',NOW()),
 (5,'灵隐祈福券',1,120.00,20.00,NULL,1,2,200,0,1,NOW(),NOW() + INTERVAL 45 DAY,1,'仅限灵隐寺景区票种',NOW()),
 (6,'夏日早鸟券',1,100.00,20.00,NULL,0,NULL,100,1,1,NOW() - INTERVAL 40 DAY,NOW() - INTERVAL 3 DAY,1,'已结束的历史活动，用于演示过期券',NOW() - INTERVAL 40 DAY)
ON DUPLICATE KEY UPDATE
  `name`=VALUES(`name`), `type`=VALUES(`type`), `threshold`=VALUES(`threshold`),
  `discount_value`=VALUES(`discount_value`), `max_discount`=VALUES(`max_discount`),
  `scope`=VALUES(`scope`), `scope_id`=VALUES(`scope_id`), `total`=VALUES(`total`),
  `taken`=VALUES(`taken`), `per_user`=VALUES(`per_user`),
  `start_time`=VALUES(`start_time`), `end_time`=VALUES(`end_time`),
  `status`=VALUES(`status`), `remark`=VALUES(`remark`);

-- demo 已领：满 200 减 30、西湖 8.5 折、一张已过期
INSERT INTO `user_coupon` (`user_id`,`coupon_id`,`status`,`order_id`,`receive_time`,`use_time`,`expire_time`) VALUES
 ((SELECT id FROM `user` WHERE username='demo'),2,0,NULL,NOW() - INTERVAL 2 DAY,NULL,NOW() + INTERVAL 30 DAY),
 ((SELECT id FROM `user` WHERE username='demo'),3,0,NULL,NOW() - INTERVAL 1 DAY,NULL,NOW() + INTERVAL 20 DAY),
 ((SELECT id FROM `user` WHERE username='demo'),6,2,NULL,NOW() - INTERVAL 40 DAY,NULL,NOW() - INTERVAL 3 DAY);
