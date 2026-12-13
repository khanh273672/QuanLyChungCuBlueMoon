-- Dành cho DB prototype đã tạo bằng schema.sql bản cũ (MySQL 8.0.16+).
-- Chạy một lần. Với DB chung của nhóm: chỉ dùng làm mẫu, đối chiếu tên cột thật trước khi chạy.

ALTER TABLE apartments
  ADD COLUMN area DECIMAL(10,2) NULL,
  ADD CONSTRAINT chk_apartment_area CHECK (area IS NULL OR area > 0);

ALTER TABLE fee_types
  ADD COLUMN pricing_method ENUM('PER_APARTMENT','PER_M2') NOT NULL DEFAULT 'PER_APARTMENT' AFTER is_mandatory;

-- Phí tính theo m² (nếu không gán, phí cũ bị tính theo căn):
UPDATE fee_types SET pricing_method = 'PER_M2' WHERE category IN ('SERVICE', 'MANAGEMENT');

-- Mở rộng ENUM rồi đổi dữ liệu PARKING cũ (nếu có) sang loại mới
ALTER TABLE fee_types
  MODIFY category ENUM('SERVICE','MANAGEMENT','PARKING','MOTORBIKE_PARKING','CAR_PARKING','UTILITY','CONTRIBUTION') NOT NULL;
UPDATE fee_types SET category = 'MOTORBIKE_PARKING' WHERE category = 'PARKING';  -- xem lại từng dòng nếu có xe ô tô
ALTER TABLE fee_types
  MODIFY category ENUM('SERVICE','MANAGEMENT','MOTORBIKE_PARKING','CAR_PARKING','UTILITY','CONTRIBUTION') NOT NULL;


-- Đợt thu chỉ có OPEN/CLOSED (không có CANCELLED). Nếu DB đã tạo bằng schema cũ có CANCELLED:
-- UPDATE fee_campaigns SET status = 'CLOSED' WHERE status = 'CANCELLED';
-- ALTER TABLE fee_campaigns MODIFY status ENUM('OPEN','CLOSED') NOT NULL DEFAULT 'OPEN';
