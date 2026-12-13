-- Keep historical charges and add keys for new monthly parking and utility invoices.
SET @plate_exists = EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'vehicles' AND column_name = 'plate_key'
);
SET @plate_ddl = IF(@plate_exists, 'SELECT 1',
    'ALTER TABLE vehicles ADD COLUMN plate_key VARCHAR(32) GENERATED ALWAYS AS
       (UPPER(REPLACE(REPLACE(REPLACE(license_plate, ''-'', ''''), ''.'', ''''), '' '', ''''))) STORED,
     ADD INDEX vehicle_plate_period (plate_key, registered_date)');
PREPARE plate_migration FROM @plate_ddl;
EXECUTE plate_migration;
DEALLOCATE PREPARE plate_migration;

SET @billing_month_exists = EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'charge_items' AND column_name = 'billing_month'
);
SET @billing_ddl = IF(@billing_month_exists, 'SELECT 1',
    'ALTER TABLE charge_items ADD COLUMN billing_month DATE NULL,
     ADD COLUMN billing_category VARCHAR(32) NULL,
     ADD UNIQUE KEY uq_monthly_vehicle (vehicle_id, billing_month),
     ADD UNIQUE KEY uq_monthly_invoice (billing_month, billing_category, provider_name, provider_ref)');
PREPARE billing_migration FROM @billing_ddl;
EXECUTE billing_migration;
DEALLOCATE PREPARE billing_migration;
