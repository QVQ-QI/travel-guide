-- 04-add-close-reason.sql
-- 待支付订单超时自动关闭功能上线所需的增量变更（幂等，可重复执行）
-- 执行：mysql -uroot -p123456 travel_guide < 04-add-close-reason.sql

SET @col := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'orders' AND COLUMN_NAME = 'close_reason'
);
SET @ddl := IF(@col = 0,
  'ALTER TABLE orders ADD COLUMN close_reason VARCHAR(20) DEFAULT NULL COMMENT ''关闭原因 USER/TIMEOUT/ADMIN'' AFTER status',
  'SELECT ''close_reason 已存在，跳过'' AS msg');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 历史已取消订单统一标记为用户取消
UPDATE orders SET close_reason = 'USER' WHERE status = 2 AND close_reason IS NULL;

-- 校验
SELECT status, close_reason, COUNT(*) AS cnt FROM orders GROUP BY status, close_reason ORDER BY status;
