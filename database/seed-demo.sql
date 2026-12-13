-- Nạp một lần sau database/bluemoon-test.sql, trong schema demo vừa tạo.
-- Các chuỗi BCrypt bên dưới dành cho tài khoản mẫu trong docs/demo.md.
SET NAMES utf8mb4;
START TRANSACTION;

INSERT INTO users (id, username, password, full_name, email, phone, role, status, resident_id) VALUES
(4, 'cudan_demo', '$2a$12$OiMjvp3lfi.60cW/5PLHB.3pldXgtIm0LGdXMYVf55ehfYpDDFLEO',
 'Cư dân mẫu A102', 'cudan-a102-demo@example.test', '0900000102', 'RESIDENT', 'ACTIVE', 2);

INSERT INTO fee_types (id, name, category, unit_price, is_mandatory, pricing_method, description) VALUES
(5, 'Thu hộ tiền điện', 'ELECTRICITY', 180000, TRUE, 'PER_APARTMENT', 'Dữ liệu tháng 12 cho buổi demo'),
(6, 'Phí gửi ô tô', 'CAR_PARKING', 800000, TRUE, 'PER_APARTMENT', 'Dùng khi lập phí gửi ô tô theo tháng'),
(7, 'Thu hộ Internet', 'INTERNET', NULL, TRUE, 'PER_APARTMENT', 'Theo thông báo của đơn vị cung cấp');

INSERT INTO fee_campaigns (id, fee_type_id, created_by, name, start_date, end_date, status) VALUES
(7, 5, 1, 'Demo · Tiền điện tháng 12', '2026-12-01', '2026-12-31', 'OPEN');

INSERT INTO apartment_charges (id, campaign_id, apartment_id, amount_due, due_date) VALUES
(71, 7, 1, 180000, '2026-12-25'),
(72, 7, 2, 180000, '2026-12-25'),
(73, 7, 3, 180000, '2026-12-25');

INSERT INTO payments (id, charge_id, recorded_by, receipt_no, amount, paid_at, method, status, transaction_ref) VALUES
(8, 71, 1, 'DEMO-ELECTRIC-A101', 180000, '2026-12-06 09:00:00', 'CASH', 'CONFIRMED', NULL),
(9, 72, 1, 'DEMO-ELECTRIC-A102-01', 80000, '2026-12-07 09:00:00', 'CASH', 'CONFIRMED', NULL),
(10, 72, 4, 'DEMO-ELECTRIC-A102-02', 50000, NULL, 'TRANSFER', 'PENDING', 'BANK-DEMO-ELECTRIC-A102');

UPDATE users
SET password = '$2a$12$ja7GcmaaoOh9MRekSJnj6ukcQG7jvJqelvP7ZbYLxz3K20e1/Tqwu', status = 'ACTIVE', phone = '0900000001'
WHERE id = 1 AND username = 'admin_demo' AND status = 'DISABLED' AND password = '!';

COMMIT;
