-- Chạy trên MySQL CHUNG của nhóm (sau khi sao lưu). Chạy từng khối, đối chiếu tên cột thật trước.
-- Mục đích: để Campaign đọc được dữ liệu chung (GET /api/fee-types không còn 500).

-- 1) Cột cách tính phí cho loại phí (Campaign đọc cột này)
ALTER TABLE fee_types
  ADD COLUMN pricing_method ENUM('PER_APARTMENT','PER_M2') NOT NULL DEFAULT 'PER_APARTMENT';

-- 2) Gán PER_M2 cho các loại phí tính theo diện tích. BẮT BUỘC chạy: nếu bỏ qua, mọi loại phí
--    cũ mang mặc định PER_APARTMENT và phí theo m² sẽ bị tính thiếu (60 m² x 10.000đ ra 10.000đ).
--    Mặc định: phí dịch vụ và phí quản lý. Nếu nhóm chỉ tính một loại theo m², bỏ loại còn lại khỏi danh sách.
UPDATE fee_types SET pricing_method = 'PER_M2' WHERE category IN ('SERVICE', 'MANAGEMENT');

-- Kiểm tra lại: SERVICE/MANAGEMENT phải là PER_M2, các loại khác PER_APARTMENT
SELECT id, name, category, unit_price, pricing_method FROM fee_types ORDER BY category;

-- 3) Phí tính theo m² cần diện tích căn hộ. Nếu bảng apartments chung đã có cột diện tích
--    tên khác, KHÔNG thêm cột mới: sửa @Column(name = "...") trong entity Apartment cho khớp.
-- ALTER TABLE apartments ADD COLUMN area DECIMAL(10,2) NULL;
