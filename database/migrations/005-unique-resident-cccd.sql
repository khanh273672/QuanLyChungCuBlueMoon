-- Chạy trong schema BlueMoon hiện có.
-- Nếu dữ liệu có CCCD bị trùng, MySQL dừng để Ban quản trị đối chiếu hồ sơ.
SET @cccd_index_exists = EXISTS (
    SELECT 1 FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 'residents'
      AND index_name = 'uq_residents_cccd' AND column_name = 'cccd' AND non_unique = 0
);

SET @cccd_ddl = IF(
    @cccd_index_exists,
    'SELECT 1',
    'ALTER TABLE residents ADD CONSTRAINT uq_residents_cccd UNIQUE (cccd)'
);
PREPARE cccd_change FROM @cccd_ddl;
EXECUTE cccd_change;
DEALLOCATE PREPARE cccd_change;
