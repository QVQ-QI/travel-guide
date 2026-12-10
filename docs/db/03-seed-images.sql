-- =============================================================
-- 图片资源初始化脚本
-- 用途：为景点、目的地、攻略补齐封面与图集，替换原有的失效引用
-- 图片实际存放：backend/uploads/（由后端 /uploads/** 静态映射对外提供）
-- 执行方式：可重复执行（先清后插，按业务主键匹配）
-- =============================================================

START TRANSACTION;

-- ---------- 1. 目的地封面 ----------
UPDATE destination SET cover_image = '/uploads/dest-hangzhou.jpg' WHERE name LIKE '%杭州%';
UPDATE destination SET cover_image = '/uploads/dest-sanya.jpg'    WHERE name LIKE '%三亚%';
UPDATE destination SET cover_image = '/uploads/dest-chengdu.jpg'  WHERE name LIKE '%成都%';

-- ---------- 2. 景点封面 ----------
UPDATE scenic_spot SET cover_image = '/uploads/spot-xihu.jpg'      WHERE name = '西湖';
UPDATE scenic_spot SET cover_image = '/uploads/spot-lingyin.jpg'   WHERE name = '灵隐寺';
UPDATE scenic_spot SET cover_image = '/uploads/spot-songcheng.jpg' WHERE name = '宋城';
UPDATE scenic_spot SET cover_image = '/uploads/spot-sanya.jpg'     WHERE name = '亚龙湾';
UPDATE scenic_spot SET cover_image = '/uploads/spot-panda.jpg'     WHERE name LIKE '%熊猫%';

-- 顺带补齐景点详情信息（开放时间 / 坐标），避免详情页长期显示占位文案
UPDATE scenic_spot SET open_time = '全天开放（建议 07:00-18:00 游览）',
       longitude = 120.148600, latitude = 30.243100
 WHERE name = '西湖' AND (open_time IS NULL OR open_time = '');
UPDATE scenic_spot SET open_time = '07:00-18:15',
       longitude = 120.101000, latitude = 30.240800
 WHERE name = '灵隐寺' AND (open_time IS NULL OR open_time = '');
UPDATE scenic_spot SET open_time = '09:00-21:00（演出场次以当日公告为准）',
       longitude = 120.119000, latitude = 30.163000
 WHERE name = '宋城' AND (open_time IS NULL OR open_time = '');
UPDATE scenic_spot SET open_time = '全天开放',
       longitude = 109.635000, latitude = 18.220000
 WHERE name = '亚龙湾' AND (open_time IS NULL OR open_time = '');
UPDATE scenic_spot SET open_time = '07:30-18:00（17:00 停止入园）',
       longitude = 104.147000, latitude = 30.733000
 WHERE name LIKE '%熊猫%' AND (open_time IS NULL OR open_time = '');

-- ---------- 3. 景点图集 ----------
DELETE FROM spot_image
 WHERE spot_id IN (SELECT id FROM scenic_spot WHERE name IN ('西湖','灵隐寺','宋城','亚龙湾') OR name LIKE '%熊猫%');

INSERT INTO spot_image (spot_id, image_url, sort_order)
SELECT id, '/uploads/spot-xihu.jpg', 0 FROM scenic_spot WHERE name = '西湖';
INSERT INTO spot_image (spot_id, image_url, sort_order)
SELECT id, '/uploads/spot-xihu-2.jpg', 1 FROM scenic_spot WHERE name = '西湖';
INSERT INTO spot_image (spot_id, image_url, sort_order)
SELECT id, '/uploads/spot-xihu-3.jpg', 2 FROM scenic_spot WHERE name = '西湖';

INSERT INTO spot_image (spot_id, image_url, sort_order)
SELECT id, '/uploads/spot-lingyin.jpg', 0 FROM scenic_spot WHERE name = '灵隐寺';
INSERT INTO spot_image (spot_id, image_url, sort_order)
SELECT id, '/uploads/spot-lingyin-2.jpg', 1 FROM scenic_spot WHERE name = '灵隐寺';
INSERT INTO spot_image (spot_id, image_url, sort_order)
SELECT id, '/uploads/spot-lingyin-3.jpg', 2 FROM scenic_spot WHERE name = '灵隐寺';

INSERT INTO spot_image (spot_id, image_url, sort_order)
SELECT id, '/uploads/spot-songcheng.jpg', 0 FROM scenic_spot WHERE name = '宋城';
INSERT INTO spot_image (spot_id, image_url, sort_order)
SELECT id, '/uploads/spot-songcheng-2.jpg', 1 FROM scenic_spot WHERE name = '宋城';
INSERT INTO spot_image (spot_id, image_url, sort_order)
SELECT id, '/uploads/spot-songcheng-3.jpg', 2 FROM scenic_spot WHERE name = '宋城';

INSERT INTO spot_image (spot_id, image_url, sort_order)
SELECT id, '/uploads/spot-sanya.jpg', 0 FROM scenic_spot WHERE name = '亚龙湾';
INSERT INTO spot_image (spot_id, image_url, sort_order)
SELECT id, '/uploads/spot-sanya-2.jpg', 1 FROM scenic_spot WHERE name = '亚龙湾';
INSERT INTO spot_image (spot_id, image_url, sort_order)
SELECT id, '/uploads/spot-sanya-3.jpg', 2 FROM scenic_spot WHERE name = '亚龙湾';

INSERT INTO spot_image (spot_id, image_url, sort_order)
SELECT id, '/uploads/spot-panda.jpg', 0 FROM scenic_spot WHERE name LIKE '%熊猫%';
INSERT INTO spot_image (spot_id, image_url, sort_order)
SELECT id, '/uploads/spot-panda-2.jpg', 1 FROM scenic_spot WHERE name LIKE '%熊猫%';
INSERT INTO spot_image (spot_id, image_url, sort_order)
SELECT id, '/uploads/spot-panda-3.jpg', 2 FROM scenic_spot WHERE name LIKE '%熊猫%';

-- ---------- 4. 攻略封面 ----------
UPDATE guide SET cover_image = '/uploads/spot-xihu.jpg'       WHERE title LIKE '西湖%';
UPDATE guide SET cover_image = '/uploads/spot-lingyin.jpg'   WHERE title LIKE '灵隐寺%';
UPDATE guide SET cover_image = '/uploads/spot-panda.jpg'     WHERE title LIKE '%熊猫%';
UPDATE guide SET cover_image = '/uploads/spot-sanya.jpg'     WHERE title LIKE '%亚龙湾%' OR title LIKE '%三亚%';
UPDATE guide SET cover_image = '/uploads/guide-food.jpg'     WHERE title LIKE '%美食%';
UPDATE guide SET cover_image = '/uploads/spot-songcheng.jpg' WHERE title LIKE '%宋城%';

-- ---------- 5. 攻略图集 ----------
DELETE FROM guide_image
 WHERE guide_id IN (SELECT id FROM guide WHERE title LIKE '西湖%' OR title LIKE '灵隐寺%' OR title LIKE '%熊猫%'
                    OR title LIKE '%亚龙湾%' OR title LIKE '%三亚%' OR title LIKE '%美食%' OR title LIKE '%宋城%');

INSERT INTO guide_image (guide_id, image_url, sort_order)
SELECT id, '/uploads/spot-xihu-2.jpg', 0 FROM guide WHERE title LIKE '西湖%';
INSERT INTO guide_image (guide_id, image_url, sort_order)
SELECT id, '/uploads/spot-xihu-3.jpg', 1 FROM guide WHERE title LIKE '西湖%';

INSERT INTO guide_image (guide_id, image_url, sort_order)
SELECT id, '/uploads/spot-lingyin-2.jpg', 0 FROM guide WHERE title LIKE '灵隐寺%';
INSERT INTO guide_image (guide_id, image_url, sort_order)
SELECT id, '/uploads/spot-lingyin-3.jpg', 1 FROM guide WHERE title LIKE '灵隐寺%';

INSERT INTO guide_image (guide_id, image_url, sort_order)
SELECT id, '/uploads/spot-panda-2.jpg', 0 FROM guide WHERE title LIKE '%熊猫%';
INSERT INTO guide_image (guide_id, image_url, sort_order)
SELECT id, '/uploads/spot-panda-3.jpg', 1 FROM guide WHERE title LIKE '%熊猫%';

INSERT INTO guide_image (guide_id, image_url, sort_order)
SELECT id, '/uploads/spot-sanya-2.jpg', 0 FROM guide WHERE title LIKE '%亚龙湾%' OR title LIKE '%三亚%';
INSERT INTO guide_image (guide_id, image_url, sort_order)
SELECT id, '/uploads/spot-sanya-3.jpg', 1 FROM guide WHERE title LIKE '%亚龙湾%' OR title LIKE '%三亚%';

INSERT INTO guide_image (guide_id, image_url, sort_order)
SELECT id, '/uploads/guide-food.jpg', 0 FROM guide WHERE title LIKE '%美食%';

INSERT INTO guide_image (guide_id, image_url, sort_order)
SELECT id, '/uploads/spot-songcheng-2.jpg', 0 FROM guide WHERE title LIKE '%宋城%';
INSERT INTO guide_image (guide_id, image_url, sort_order)
SELECT id, '/uploads/spot-songcheng-3.jpg', 1 FROM guide WHERE title LIKE '%宋城%';

COMMIT;

-- ---------- 校验 ----------
SELECT 'destination' AS t, COUNT(*) AS total, COUNT(cover_image) AS with_cover FROM destination
UNION ALL SELECT 'scenic_spot', COUNT(*), COUNT(cover_image) FROM scenic_spot
UNION ALL SELECT 'spot_image', COUNT(*), NULL FROM spot_image
UNION ALL SELECT 'guide', COUNT(*), COUNT(cover_image) FROM guide
UNION ALL SELECT 'guide_image', COUNT(*), NULL FROM guide_image;
