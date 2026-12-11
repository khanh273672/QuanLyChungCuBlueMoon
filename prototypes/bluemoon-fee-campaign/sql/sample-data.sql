INSERT INTO users (username, full_name) VALUES ('admin', 'Ban quản trị');
INSERT INTO apartments (apartment_code) VALUES ('A101'), ('A102'), ('A103'), ('B201');
INSERT INTO fee_types (name, category, unit_price, is_mandatory, description) VALUES
 ('Phí quản lý', 'MANAGEMENT', 150000, TRUE, 'Phí quản lý hằng tháng'),
 ('Quỹ vì người nghèo', 'CONTRIBUTION', NULL, FALSE, 'Đóng góp tự nguyện');
