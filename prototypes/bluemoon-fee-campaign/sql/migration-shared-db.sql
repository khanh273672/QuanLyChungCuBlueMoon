-- Chạy trên MySQL CHUNG của nhóm (sau khi sao lưu). Chạy từng khối, đối chiếu tên cột thật trước.
-- Mục đích: để Campaign đọc được dữ liệu chung (GET /api/fee-types không còn 500).

-- 1) Cột cách tính phí cho loại phí (Campaign đọc cột này)
ALTER TABLE fee_types
  ADD COLUMN pricing_method ENUM('PER_APARTMENT','PER_M2') NOT NULL DEFAULT 'PER_APARTMENT';

-- 2) Gán PER_M2 cho các loại phí thực sự tính theo diện tích (NHÓM QUYẾT ĐỊNH, sửa điều kiện cho đúng):
-- UPDATE fee_types SET pricing_method = 'PER_M2' WHERE category IN ('MANAGEMENT', 'SERVICE');

-- 3) Phí tính theo m² cần diện tích căn hộ. Nếu bảng apartments chung đã có cột diện tích
--    tên khác, KHÔNG thêm cột mới: sửa @Column(name = "...") trong entity Apartment cho khớp.
-- ALTER TABLE apartments ADD COLUMN area DECIMAL(10,2) NULL;
