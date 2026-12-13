-- Chạy trong schema BlueMoon chung hiện có.
-- Nếu có số điện thoại bị trùng, MySQL dừng để quản trị viên đối chiếu dữ liệu.
SET @phone_index_exists = EXISTS (
    SELECT 1 FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 'users'
      AND index_name = 'uq_users_phone' AND non_unique = 0
);

SET @phone_ddl = IF(
    @phone_index_exists,
    'SELECT 1',
    'ALTER TABLE users ADD CONSTRAINT uq_users_phone UNIQUE (phone)'
);
PREPARE phone_change FROM @phone_ddl;
EXECUTE phone_change;
DEALLOCATE PREPARE phone_change;
