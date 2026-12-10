-- =============================================================
-- 07 评价种子数据（幂等，可重复执行）
-- 每条评价都挂在真实已支付订单上，不存在无订单的凭空评价
-- 末尾统一重算景点均分与评价数
-- =============================================================
USE travel_guide;

-- ---------- 三位真实感用户（密码与 demo 相同，均为 123456） ----------
INSERT INTO `user` (id, username, password, nickname, signature, gender, status, create_time) VALUES
(300, 'linxiaoman', '$2a$10$d4yVgI2PpyLH4G1v3r6F/en/VCpD4F5kEpcaV0JJGvrmTvqvcwesK', '林小满', '在杭州读书的第四年', 2, 1, '2026-09-03 10:12:00'),
(301, 'yilusouth',  '$2a$10$d4yVgI2PpyLH4G1v3r6F/en/VCpD4F5kEpcaV0JJGvrmTvqvcwesK', '一路向南', '一年去三次三亚', 1, 1, '2026-10-11 16:40:00'),
(302, 'orange_soda', '$2a$10$d4yVgI2PpyLH4G1v3r6F/en/VCpD4F5kEpcaV0JJGvrmTvqvcwesK', '橘子汽水', '周末就往山里跑', 2, 1, '2026-10-28 09:05:00')
ON DUPLICATE KEY UPDATE nickname = VALUES(nickname), signature = VALUES(signature);

-- ---------- 对应的已支付订单 ----------
INSERT INTO `orders` (id, order_no, user_id, total_amount, discount_amount, pay_amount, status, receiver_name, receiver_phone, travel_date, pay_type, pay_time, create_time, update_time) VALUES
(300, 'TG20261112001', 300, 120.00, 0.00, 120.00, 3, '林小满', '13800001201', '2026-11-12', 1, '2026-11-12 10:22:00', '2026-11-12 10:18:00', '2026-11-12 18:30:00'),
(301, 'TG20261113002', 301, 110.00, 0.00, 110.00, 1, '陈向南', '13800001202', '2026-11-16', 2, '2026-11-13 09:41:00', '2026-11-13 09:38:00', '2026-11-13 09:41:00'),
(302, 'TG20261114003', 301, 320.00, 0.00, 320.00, 1, '陈向南', '13800001202', '2026-11-15', 2, '2026-11-14 20:05:00', '2026-11-14 20:02:00', '2026-11-14 20:05:00'),
(303, 'TG20261115004', 302,  45.00, 0.00,  45.00, 1, '周汽水', '13800001203', '2026-11-16', 1, '2026-11-15 21:12:00', '2026-11-15 21:09:00', '2026-11-15 21:12:00')
ON DUPLICATE KEY UPDATE status = VALUES(status), pay_time = VALUES(pay_time), update_time = VALUES(update_time);

INSERT INTO `order_item` (id, order_id, product_id, product_name, product_image, price, quantity, subtotal) VALUES
(300, 300, 1, '西湖成人票',     '/uploads/spot-xihu.jpg',      60.00, 2, 120.00),
(301, 301, 3, '西湖游船联票',   '/uploads/spot-xihu.jpg',     110.00, 1, 110.00),
(302, 302, 6, '宋城成人票',     '/uploads/spot-songcheng.jpg', 320.00, 1, 320.00),
(303, 303, 4, '灵隐寺成人票',   '/uploads/spot-lingyin.jpg',   45.00, 1,  45.00)
ON DUPLICATE KEY UPDATE price = VALUES(price), subtotal = VALUES(subtotal);

INSERT INTO `payment` (id, order_id, pay_no, amount, pay_type, status, pay_time) VALUES
(300, 300, 'PAY2026111200000300', 120.00, 1, 1, '2026-11-12 10:22:00'),
(301, 301, 'PAY2026111300000301', 110.00, 2, 1, '2026-11-13 09:41:00'),
(302, 302, 'PAY2026111400000302', 320.00, 2, 1, '2026-11-14 20:05:00'),
(303, 303, 'PAY2026111500000303',  45.00, 1, 1, '2026-11-15 21:12:00')
ON DUPLICATE KEY UPDATE amount = VALUES(amount), pay_time = VALUES(pay_time);

-- ---------- 评价 ----------
INSERT INTO `review`
(id, order_id, order_item_id, user_id, spot_id, product_id, product_name, rating, score_service, score_value, content, images, anonymous, status, reply, reply_time, create_time) VALUES
(1, 1, 1, 4, 1, 1, '西湖成人票', 5, 5, 5,
 '从断桥一路走到白堤，四点半以后人就散了。租了条手划船在湖心坐了半小时，风一吹什么烦心事都没了。建议别赶中午来，晒得睁不开眼，傍晚的光最好看。',
 '/uploads/spot-xihu.jpg,/uploads/spot-xihu-2.jpg', 0, 1, NULL, NULL, '2026-11-18 20:14:00'),

(2, 2, 2, 4, 2, 4, '灵隐寺成人票', 5, 4, 5,
 '早上七点半到的，香客还不多，飞来峰的石刻能安安静静看完。寺里的素面十块钱一碗，意外地好吃。提醒一句别穿短裤，门口会拦下来让你买围裙。',
 '/uploads/spot-lingyin.jpg', 0, 1, NULL, NULL, '2026-11-16 08:32:00'),

(3, 52, 52, 3, 3, 6, '宋城成人票', 5, 5, 4,
 '《宋城千古情》提前半小时入场才抢到中间的位置，舞美确实值这个票价。白天逛市井街有点像逛庙会，带孩子的话一天都不够用。',
 '/uploads/spot-songcheng-2.jpg', 0, 1, NULL, NULL, '2026-11-18 22:05:00'),

(4, 66, 66, 52, 2, 5, '灵隐寺人工讲解', 4, 5, 4,
 '讲解员很专业，一个多小时把飞来峰造像的年代讲清楚了，比自己瞎逛强太多。缺点是耳机有点杂音，走到后山信号会断一会儿。',
 NULL, 0, 1, NULL, NULL, '2026-11-18 17:20:00'),

(5, 300, 300, 300, 1, 1, '西湖成人票', 5, 4, 5,
 '在杭州读书四年，西湖来过不知道多少次。这次陪爸妈坐游船，船夫一路讲典故，比单纯走路有意思。傍晚雷峰塔的剪影真的值得等。',
 '/uploads/spot-xihu-3.jpg', 0, 1, NULL, NULL, '2026-11-12 19:40:00'),

(6, 301, 301, 301, 1, 3, '西湖游船联票', 4, 4, 5,
 '景色没得说，但周末人是真多，断桥几乎是人推着人走。游船联票比单买划算，三潭印月那站可以下船拍照，建议留出两个小时。',
 NULL, 0, 1, NULL, NULL, '2026-11-16 21:08:00'),

(7, 302, 302, 301, 3, 6, '宋城成人票', 3, 3, 3,
 '演出确实好看，但园区动线设计得绕，找剧场绕了两圈。周末排队进场快四十分钟，建议避开节假日。园里东西偏贵，一瓶水十五。',
 NULL, 1, 1,
 '感谢反馈，周末高峰已增加临时检票通道，园区指引牌也在重做。演出场次建议提前 40 分钟入场，可以少排一会儿。',
 '2026-11-16 10:12:00', '2026-11-14 23:30:00'),

(8, 303, 303, 302, 2, 4, '灵隐寺成人票', 5, 5, 4,
 '工作日下午请了半天假来的，人少到能听见自己的脚步声。上香免费领三支，不用在外面买。下山顺路去了龙井村，一天刚好。',
 '/uploads/spot-lingyin-3.jpg', 0, 1, NULL, NULL, '2026-11-15 21:50:00')
ON DUPLICATE KEY UPDATE
  rating = VALUES(rating), score_service = VALUES(score_service), score_value = VALUES(score_value),
  content = VALUES(content), images = VALUES(images), anonymous = VALUES(anonymous),
  status = VALUES(status), reply = VALUES(reply), reply_time = VALUES(reply_time);

-- ---------- 统一重算景点评分 ----------
UPDATE scenic_spot s
LEFT JOIN (
  SELECT spot_id, ROUND(AVG(rating), 1) avg_r, COUNT(*) c
  FROM review WHERE status = 1 GROUP BY spot_id
) t ON t.spot_id = s.id
SET s.rating = IFNULL(t.avg_r, 5.0),
    s.review_count = IFNULL(t.c, 0);

SELECT s.name AS 景点, s.rating AS 均分, s.review_count AS 评价数 FROM scenic_spot s ORDER BY s.id;
