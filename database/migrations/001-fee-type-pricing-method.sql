-- Chạy trong schema BlueMoon chung hiện có.
-- Giữ cách tính đã gán, kể cả khi database đã chạy migration của Campaign.
SET @pricing_column_exists = EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'fee_types' AND column_name = 'pricing_method'
);

SET @pricing_ddl = IF(
    @pricing_column_exists,
    'SELECT 1',
    'ALTER TABLE fee_types ADD COLUMN pricing_method ENUM(''PER_APARTMENT'',''PER_M2'') NULL'
);
PREPARE pricing_change FROM @pricing_ddl;
EXECUTE pricing_change;
DEALLOCATE PREPARE pricing_change;

UPDATE fee_types
SET pricing_method = CASE WHEN category IN ('SERVICE','MANAGEMENT') THEN 'PER_M2' ELSE 'PER_APARTMENT' END
WHERE pricing_method IS NULL;

ALTER TABLE fee_types
    MODIFY COLUMN pricing_method ENUM('PER_APARTMENT','PER_M2') NOT NULL DEFAULT 'PER_APARTMENT';
