INSERT INTO users (username, full_name) VALUES ('admin', 'Ban quản trị');
INSERT INTO apartments (apartment_code, area) VALUES ('A101', 50), ('A102', 65.5), ('A103', 80), ('B201', 45);
INSERT INTO fee_types (name, category, unit_price, is_mandatory, pricing_method, description) VALUES
 ('Phí quản lý', 'MANAGEMENT', 10000, TRUE, 'PER_M2', 'Phí quản lý hằng tháng, 10.000đ/m²'),
 ('Phí gửi xe máy', 'MOTORBIKE_PARKING', 70000, TRUE, 'PER_APARTMENT', 'Gửi xe máy hằng tháng'),
 ('Quỹ vì người nghèo', 'CONTRIBUTION', NULL, FALSE, 'PER_APARTMENT', 'Đóng góp tự nguyện');
