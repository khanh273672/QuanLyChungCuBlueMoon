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

-- Dữ liệu demo mở rộng cho các căn B201 đến B504. Dùng ID từ 101 cho bộ mở rộng.

INSERT INTO apartments (id, apartment_code, floor, area, status) VALUES
(101, 'B201', 2, 64, 'OCCUPIED'),
(102, 'B202', 2, 72, 'OCCUPIED'),
(103, 'B203', 2, 58, 'RENT'),
(104, 'B204', 2, 83, 'OCCUPIED'),
(105, 'B205', 2, 67, 'OCCUPIED'),
(106, 'B301', 3, 76, 'OCCUPIED'),
(107, 'B302', 3, 61, 'OCCUPIED'),
(108, 'B303', 3, 89, 'RENT'),
(109, 'B304', 3, 70, 'OCCUPIED'),
(110, 'B305', 3, 55, 'OCCUPIED'),
(111, 'B401', 4, 78, 'OCCUPIED'),
(112, 'B402', 4, 65, 'OCCUPIED'),
(113, 'B403', 4, 82, 'RENT'),
(114, 'B404', 4, 71, 'OCCUPIED'),
(115, 'B501', 5, 92, 'OCCUPIED'),
(116, 'B502', 5, 63, 'OCCUPIED'),
(117, 'B503', 5, 75, 'RENT'),
(118, 'B504', 5, 57, 'OCCUPIED');

INSERT INTO residents (id, apartment_id, full_name, date_of_birth, cccd, gender, relationship, residence_status) VALUES
(101, 101, 'Nguyễn Minh An', '1984-01-08', 'MO-PHONG-B201', 'Nam', 'Chủ hộ', 'PERMANENT'),
(102, 102, 'Trần Thu Hà', '1985-02-09', 'MO-PHONG-B202', 'Nữ', 'Chủ hộ', 'PERMANENT'),
(103, 103, 'Lê Hoàng Nam', '1986-03-10', 'MO-PHONG-B203', 'Nam', 'Chủ hộ', 'TEMPORARY'),
(104, 104, 'Phạm Ngọc Mai', '1987-04-11', 'MO-PHONG-B204', 'Nữ', 'Chủ hộ', 'PERMANENT'),
(105, 105, 'Vũ Thanh Bình', '1988-05-12', 'MO-PHONG-B205', 'Nam', 'Chủ hộ', 'PERMANENT'),
(106, 106, 'Đặng Mỹ Linh', '1989-06-13', 'MO-PHONG-B301', 'Nữ', 'Chủ hộ', 'PERMANENT'),
(107, 107, 'Bùi Quốc Huy', '1990-07-14', 'MO-PHONG-B302', 'Nam', 'Chủ hộ', 'PERMANENT'),
(108, 108, 'Đỗ Thùy Trang', '1991-08-15', 'MO-PHONG-B303', 'Nữ', 'Chủ hộ', 'TEMPORARY'),
(109, 109, 'Hồ Gia Bảo', '1992-09-16', 'MO-PHONG-B304', 'Nam', 'Chủ hộ', 'PERMANENT'),
(110, 110, 'Ngô Phương Anh', '1993-01-17', 'MO-PHONG-B305', 'Nữ', 'Chủ hộ', 'PERMANENT'),
(111, 111, 'Đinh Quang Vinh', '1994-02-18', 'MO-PHONG-B401', 'Nam', 'Chủ hộ', 'PERMANENT'),
(112, 112, 'Lý Bảo Ngọc', '1995-03-19', 'MO-PHONG-B402', 'Nữ', 'Chủ hộ', 'PERMANENT'),
(113, 113, 'Cao Đức Minh', '1996-04-20', 'MO-PHONG-B403', 'Nam', 'Chủ hộ', 'TEMPORARY'),
(114, 114, 'Hoàng Khánh Vy', '1997-05-21', 'MO-PHONG-B404', 'Nữ', 'Chủ hộ', 'ABSENT'),
(115, 115, 'Dương Nhật Long', '1998-06-22', 'MO-PHONG-B501', 'Nam', 'Chủ hộ', 'PERMANENT'),
(116, 116, 'Tạ Hương Giang', '1999-07-23', 'MO-PHONG-B502', 'Nữ', 'Chủ hộ', 'PERMANENT'),
(117, 117, 'Võ Trung Kiên', '2000-08-24', 'MO-PHONG-B503', 'Nam', 'Chủ hộ', 'TEMPORARY'),
(118, 118, 'Mai Lan Chi', '2001-09-25', 'MO-PHONG-B504', 'Nữ', 'Chủ hộ', 'PERMANENT');

INSERT INTO residence_changes (id, resident_id, approved_by, change_type, start_date, end_date, reason) VALUES
(103, 103, 1, 'TEMPORARY_STAY', '2026-12-01', '2027-02-28', 'Hồ sơ cư trú giả lập'),
(108, 108, 1, 'TEMPORARY_STAY', '2026-12-01', '2027-02-28', 'Hồ sơ cư trú giả lập'),
(113, 113, 1, 'TEMPORARY_STAY', '2026-12-01', '2027-02-28', 'Hồ sơ cư trú giả lập'),
(114, 114, 1, 'TEMPORARY_ABSENCE', '2026-12-01', '2027-02-28', 'Hồ sơ cư trú giả lập'),
(117, 117, 1, 'TEMPORARY_STAY', '2026-12-01', '2027-02-28', 'Hồ sơ cư trú giả lập');

INSERT INTO users (id, username, password, full_name, email, phone, role, status, resident_id) VALUES
(101, 'cudan_b205', '$2a$12$OiMjvp3lfi.60cW/5PLHB.3pldXgtIm0LGdXMYVf55ehfYpDDFLEO', 'Vũ Thanh Bình', 'cudan-b205-demo@example.test', '0900000205', 'RESIDENT', 'ACTIVE', 105);

INSERT INTO vehicles (id, apartment_id, license_plate, vehicle_type, registered_date) VALUES
(101, 101, 'BM-DEMO-B201', 'MOTORBIKE', '2026-11-01'),
(102, 102, 'BM-DEMO-B202', 'MOTORBIKE', '2026-11-01'),
(103, 103, 'BM-DEMO-B203', 'MOTORBIKE', '2026-11-01'),
(104, 104, 'BM-DEMO-B204', 'MOTORBIKE', '2026-11-01'),
(105, 105, 'BM-DEMO-B205', 'MOTORBIKE', '2026-11-01'),
(106, 106, 'BM-DEMO-B301', 'MOTORBIKE', '2026-11-01'),
(107, 107, 'BM-DEMO-B302', 'MOTORBIKE', '2026-11-01'),
(108, 108, 'BM-DEMO-B303', 'MOTORBIKE', '2026-11-01'),
(109, 109, 'BM-DEMO-B304', 'MOTORBIKE', '2026-11-01'),
(110, 110, 'BM-DEMO-B305', 'CAR', '2026-11-01'),
(111, 111, 'BM-DEMO-B401', 'CAR', '2026-11-01'),
(112, 112, 'BM-DEMO-B402', 'CAR', '2026-11-01');

INSERT INTO fee_campaigns (id, fee_type_id, created_by, name, start_date, end_date, status) VALUES
(101, 3, 1, 'Demo mở rộng · Gửi xe máy tháng 12', '2026-12-01', '2026-12-31', 'OPEN'),
(102, 6, 1, 'Demo mở rộng · Gửi ô tô tháng 12', '2026-12-01', '2026-12-31', 'OPEN'),
(103, 5, 1, 'Demo mở rộng · Tiền điện tháng 12', '2026-12-01', '2026-12-31', 'OPEN'),
(104, 4, 1, 'Demo mở rộng · Tiền nước tháng 12', '2026-12-01', '2026-12-31', 'OPEN'),
(105, 7, 1, 'Demo mở rộng · Internet tháng 12', '2026-12-01', '2026-12-31', 'OPEN'),
(106, 1, 1, 'Demo mở rộng · Quỹ hỗ trợ học sinh', '2026-12-01', '2026-12-31', 'OPEN');

INSERT INTO apartment_charges (id, campaign_id, apartment_id, amount_due, due_date) VALUES
(101, 101, 101, 70000, '2026-12-25'),
(102, 101, 102, 70000, '2026-12-25'),
(103, 101, 103, 70000, '2026-12-25'),
(104, 101, 104, 70000, '2026-12-25'),
(105, 101, 105, 70000, '2026-12-25'),
(106, 101, 106, 70000, '2026-12-25'),
(107, 101, 107, 70000, '2026-12-25'),
(108, 101, 108, 70000, '2026-12-25'),
(109, 101, 109, 70000, '2026-12-25'),
(110, 102, 110, 800000, '2026-12-25'),
(111, 102, 111, 800000, '2026-12-25'),
(112, 102, 112, 800000, '2026-12-25'),
(113, 103, 101, 146000, '2026-12-25'),
(114, 103, 102, 182000, '2026-12-25'),
(115, 103, 103, 215000, '2026-12-25'),
(116, 103, 104, 168000, '2026-12-25'),
(117, 103, 105, 247000, '2026-12-25'),
(118, 103, 106, 193000, '2026-12-25'),
(119, 104, 107, 69000, '2026-12-25'),
(120, 104, 108, 82000, '2026-12-25'),
(121, 104, 109, 105000, '2026-12-25'),
(122, 104, 110, 73000, '2026-12-25'),
(123, 104, 111, 98000, '2026-12-25'),
(124, 104, 112, 91000, '2026-12-25'),
(125, 105, 113, 150000, '2026-12-25'),
(126, 105, 114, 170000, '2026-12-25'),
(127, 105, 115, 180000, '2026-12-25'),
(128, 105, 116, 150000, '2026-12-25'),
(129, 105, 117, 200000, '2026-12-25'),
(130, 105, 118, 170000, '2026-12-25'),
(131, 106, 102, NULL, NULL),
(132, 106, 105, NULL, NULL),
(133, 106, 108, NULL, NULL),
(134, 106, 111, NULL, NULL),
(135, 106, 114, NULL, NULL),
(136, 106, 117, NULL, NULL);

INSERT INTO charge_items (id, charge_id, vehicle_id, quantity, applied_unit_price, amount,
    provider_name, provider_ref, billing_month, billing_category) VALUES
(101, 101, 101, 1, 70000, 70000, NULL, NULL, '2026-12-01', 'MOTORBIKE_PARKING'),
(102, 102, 102, 1, 70000, 70000, NULL, NULL, '2026-12-01', 'MOTORBIKE_PARKING'),
(103, 103, 103, 1, 70000, 70000, NULL, NULL, '2026-12-01', 'MOTORBIKE_PARKING'),
(104, 104, 104, 1, 70000, 70000, NULL, NULL, '2026-12-01', 'MOTORBIKE_PARKING'),
(105, 105, 105, 1, 70000, 70000, NULL, NULL, '2026-12-01', 'MOTORBIKE_PARKING'),
(106, 106, 106, 1, 70000, 70000, NULL, NULL, '2026-12-01', 'MOTORBIKE_PARKING'),
(107, 107, 107, 1, 70000, 70000, NULL, NULL, '2026-12-01', 'MOTORBIKE_PARKING'),
(108, 108, 108, 1, 70000, 70000, NULL, NULL, '2026-12-01', 'MOTORBIKE_PARKING'),
(109, 109, 109, 1, 70000, 70000, NULL, NULL, '2026-12-01', 'MOTORBIKE_PARKING'),
(110, 110, 110, 1, 800000, 800000, NULL, NULL, '2026-12-01', 'CAR_PARKING'),
(111, 111, 111, 1, 800000, 800000, NULL, NULL, '2026-12-01', 'CAR_PARKING'),
(112, 112, 112, 1, 800000, 800000, NULL, NULL, '2026-12-01', 'CAR_PARKING'),
(113, 113, NULL, NULL, NULL, 146000, 'Điện lực mẫu', 'HD-DEMO-DIEN-B201', '2026-12-01', 'ELECTRICITY'),
(114, 114, NULL, NULL, NULL, 182000, 'Điện lực mẫu', 'HD-DEMO-DIEN-B202', '2026-12-01', 'ELECTRICITY'),
(115, 115, NULL, NULL, NULL, 215000, 'Điện lực mẫu', 'HD-DEMO-DIEN-B203', '2026-12-01', 'ELECTRICITY'),
(116, 116, NULL, NULL, NULL, 168000, 'Điện lực mẫu', 'HD-DEMO-DIEN-B204', '2026-12-01', 'ELECTRICITY'),
(117, 117, NULL, NULL, NULL, 247000, 'Điện lực mẫu', 'HD-DEMO-DIEN-B205', '2026-12-01', 'ELECTRICITY'),
(118, 118, NULL, NULL, NULL, 193000, 'Điện lực mẫu', 'HD-DEMO-DIEN-B301', '2026-12-01', 'ELECTRICITY'),
(119, 119, NULL, NULL, NULL, 69000, 'Cấp nước mẫu', 'HD-DEMO-NUOC-B302', '2026-12-01', 'WATER'),
(120, 120, NULL, NULL, NULL, 82000, 'Cấp nước mẫu', 'HD-DEMO-NUOC-B303', '2026-12-01', 'WATER'),
(121, 121, NULL, NULL, NULL, 105000, 'Cấp nước mẫu', 'HD-DEMO-NUOC-B304', '2026-12-01', 'WATER'),
(122, 122, NULL, NULL, NULL, 73000, 'Cấp nước mẫu', 'HD-DEMO-NUOC-B305', '2026-12-01', 'WATER'),
(123, 123, NULL, NULL, NULL, 98000, 'Cấp nước mẫu', 'HD-DEMO-NUOC-B401', '2026-12-01', 'WATER'),
(124, 124, NULL, NULL, NULL, 91000, 'Cấp nước mẫu', 'HD-DEMO-NUOC-B402', '2026-12-01', 'WATER'),
(125, 125, NULL, NULL, NULL, 150000, 'Nhà mạng mẫu', 'HD-DEMO-NET-B403', '2026-12-01', 'INTERNET'),
(126, 126, NULL, NULL, NULL, 170000, 'Nhà mạng mẫu', 'HD-DEMO-NET-B404', '2026-12-01', 'INTERNET'),
(127, 127, NULL, NULL, NULL, 180000, 'Nhà mạng mẫu', 'HD-DEMO-NET-B501', '2026-12-01', 'INTERNET'),
(128, 128, NULL, NULL, NULL, 150000, 'Nhà mạng mẫu', 'HD-DEMO-NET-B502', '2026-12-01', 'INTERNET'),
(129, 129, NULL, NULL, NULL, 200000, 'Nhà mạng mẫu', 'HD-DEMO-NET-B503', '2026-12-01', 'INTERNET'),
(130, 130, NULL, NULL, NULL, 170000, 'Nhà mạng mẫu', 'HD-DEMO-NET-B504', '2026-12-01', 'INTERNET');

INSERT INTO payments (id, charge_id, recorded_by, receipt_no, amount, paid_at,
    method, status, transaction_ref, voided_transaction_ref) VALUES
(101, 101, 1, 'BM-DEMO-MOTO-B201', 70000, '2026-12-10 09:00:00', 'CASH', 'CONFIRMED', NULL, NULL),
(102, 102, 1, 'BM-DEMO-MOTO-B202', 35000, '2026-12-10 09:00:00', 'TRANSFER', 'CONFIRMED', 'BANK-DEMO-MOTO-B202', NULL),
(103, 103, 1, 'BM-DEMO-MOTO-B203', 70000, NULL, 'TRANSFER', 'PENDING', 'BANK-DEMO-MOTO-B203', NULL),
(104, 104, 1, 'BM-DEMO-MOTO-B204', 35000, NULL, 'TRANSFER', 'PENDING', 'BANK-DEMO-MOTO-B204', NULL),
(105, 106, 1, 'BM-DEMO-MOTO-B301', 35000, NULL, 'TRANSFER', 'VOID', NULL, 'BANK-DEMO-MOTO-B301'),
(106, 107, 1, 'BM-DEMO-MOTO-B302', 70000, '2026-12-10 09:00:00', 'CASH', 'CONFIRMED', NULL, NULL),
(107, 108, 1, 'BM-DEMO-MOTO-B303', 35000, '2026-12-10 09:00:00', 'TRANSFER', 'CONFIRMED', 'BANK-DEMO-MOTO-B303', NULL),
(108, 109, 1, 'BM-DEMO-MOTO-B304', 70000, NULL, 'TRANSFER', 'PENDING', 'BANK-DEMO-MOTO-B304', NULL),
(109, 110, 1, 'BM-DEMO-CAR-B305', 800000, '2026-12-10 09:00:00', 'CASH', 'CONFIRMED', NULL, NULL),
(110, 111, 1, 'BM-DEMO-CAR-B401', 400000, '2026-12-10 09:00:00', 'TRANSFER', 'CONFIRMED', 'BANK-DEMO-CAR-B401', NULL),
(111, 112, 1, 'BM-DEMO-CAR-B402', 800000, NULL, 'TRANSFER', 'PENDING', 'BANK-DEMO-CAR-B402', NULL),
(112, 113, 1, 'BM-DEMO-DIEN-B201', 146000, '2026-12-10 09:00:00', 'CASH', 'CONFIRMED', NULL, NULL),
(113, 114, 1, 'BM-DEMO-DIEN-B202', 91000, '2026-12-10 09:00:00', 'TRANSFER', 'CONFIRMED', 'BANK-DEMO-DIEN-B202', NULL),
(114, 115, 1, 'BM-DEMO-DIEN-B203', 215000, NULL, 'TRANSFER', 'PENDING', 'BANK-DEMO-DIEN-B203', NULL),
(115, 116, 1, 'BM-DEMO-DIEN-B204', 84000, NULL, 'TRANSFER', 'PENDING', 'BANK-DEMO-DIEN-B204', NULL),
(116, 118, 1, 'BM-DEMO-DIEN-B301', 96000, NULL, 'TRANSFER', 'VOID', NULL, 'BANK-DEMO-DIEN-B301'),
(117, 119, 1, 'BM-DEMO-NUOC-B302', 69000, '2026-12-10 09:00:00', 'CASH', 'CONFIRMED', NULL, NULL),
(118, 120, 1, 'BM-DEMO-NUOC-B303', 41000, '2026-12-10 09:00:00', 'TRANSFER', 'CONFIRMED', 'BANK-DEMO-NUOC-B303', NULL),
(119, 121, 1, 'BM-DEMO-NUOC-B304', 105000, NULL, 'TRANSFER', 'PENDING', 'BANK-DEMO-NUOC-B304', NULL),
(120, 122, 1, 'BM-DEMO-NUOC-B305', 36000, NULL, 'TRANSFER', 'PENDING', 'BANK-DEMO-NUOC-B305', NULL),
(121, 124, 1, 'BM-DEMO-NUOC-B402', 45000, NULL, 'TRANSFER', 'VOID', NULL, 'BANK-DEMO-NUOC-B402'),
(122, 125, 1, 'BM-DEMO-NET-B403', 150000, '2026-12-10 09:00:00', 'CASH', 'CONFIRMED', NULL, NULL),
(123, 126, 1, 'BM-DEMO-NET-B404', 85000, '2026-12-10 09:00:00', 'TRANSFER', 'CONFIRMED', 'BANK-DEMO-NET-B404', NULL),
(124, 127, 1, 'BM-DEMO-NET-B501', 180000, NULL, 'TRANSFER', 'PENDING', 'BANK-DEMO-NET-B501', NULL),
(125, 128, 1, 'BM-DEMO-NET-B502', 75000, NULL, 'TRANSFER', 'PENDING', 'BANK-DEMO-NET-B502', NULL),
(126, 130, 1, 'BM-DEMO-NET-B504', 85000, NULL, 'TRANSFER', 'VOID', NULL, 'BANK-DEMO-NET-B504'),
(127, 131, 1, 'BM-DEMO-QUY-B202', 100000, '2026-12-10 09:00:00', 'CASH', 'CONFIRMED', NULL, NULL),
(128, 132, 1, 'BM-DEMO-QUY-B205', 75000, '2026-12-10 09:00:00', 'TRANSFER', 'CONFIRMED', 'BANK-DEMO-QUY-B205', NULL),
(129, 133, 1, 'BM-DEMO-QUY-B303', 75000, NULL, 'TRANSFER', 'PENDING', 'BANK-DEMO-QUY-B303', NULL),
(130, 134, 1, 'BM-DEMO-QUY-B401', 25000, NULL, 'TRANSFER', 'PENDING', 'BANK-DEMO-QUY-B401', NULL),
(131, 136, 1, 'BM-DEMO-QUY-B503', 40000, NULL, 'TRANSFER', 'VOID', NULL, 'BANK-DEMO-QUY-B503');

COMMIT;
