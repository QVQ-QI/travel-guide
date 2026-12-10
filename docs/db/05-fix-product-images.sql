-- 05-fix-product-images.sql
-- 图片体系改造后，旧文件名（xihu.jpg / lingyin.jpg ...）已被 spot-*.jpg 取代。
-- 这里把商品封面与历史订单快照对齐到现有文件，避免我的订单页出现坏图。
-- 幂等：可重复执行。

-- 1. 票种封面：按所属景点回填
UPDATE product SET cover_image = '/uploads/spot-xihu.jpg'     WHERE id IN (1, 2, 3) AND cover_image IS NULL;
UPDATE product SET cover_image = '/uploads/spot-lingyin.jpg'  WHERE id IN (4, 5)    AND cover_image IS NULL;
UPDATE product SET cover_image = '/uploads/spot-songcheng.jpg' WHERE id IN (6, 7)   AND cover_image IS NULL;
UPDATE product SET cover_image = '/uploads/spot-panda.jpg'    WHERE id = 8           AND cover_image IS NULL;

-- 2. 历史订单快照：旧路径 → 现有文件名
UPDATE order_item SET product_image = '/uploads/spot-xihu.jpg'     WHERE product_image = '/uploads/xihu.jpg';
UPDATE order_item SET product_image = '/uploads/spot-lingyin.jpg'  WHERE product_image = '/uploads/lingyin.jpg';
UPDATE order_item SET product_image = '/uploads/spot-songcheng.jpg' WHERE product_image = '/uploads/songcheng.jpg';
UPDATE order_item SET product_image = '/uploads/spot-sanya.jpg'    WHERE product_image = '/uploads/sanya.jpg';
UPDATE order_item SET product_image = '/uploads/spot-panda.jpg'    WHERE product_image = '/uploads/panda.jpg';

-- 2.1 快照为空的历史订单，用当前票种封面补齐（只补空值，不覆盖已有快照）
UPDATE order_item oi JOIN product p ON p.id = oi.product_id
SET oi.product_image = p.cover_image
WHERE oi.product_image IS NULL AND p.cover_image IS NOT NULL;

-- 3. 校验：不应再有指向不存在文件的快照
SELECT product_image, COUNT(*) AS cnt FROM order_item GROUP BY product_image;
