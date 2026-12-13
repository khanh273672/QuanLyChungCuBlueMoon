-- Giữ mã giao dịch trên biên nhận đã hủy và giải phóng mã để ghi nhận lại.
SET @voided_reference_exists = EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'payments'
      AND column_name = 'voided_transaction_ref'
);

SET @voided_reference_ddl = IF(
    @voided_reference_exists,
    'SELECT 1',
    'ALTER TABLE payments ADD COLUMN voided_transaction_ref VARCHAR(120) NULL AFTER transaction_ref'
);

PREPARE voided_reference_change FROM @voided_reference_ddl;
EXECUTE voided_reference_change;
DEALLOCATE PREPARE voided_reference_change;
