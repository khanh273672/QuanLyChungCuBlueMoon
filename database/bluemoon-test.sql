-- BlueMoon | MySQL 8.0.16+ | Cơ sở dữ liệu thử nghiệm theo docs/erd.md.
-- Chạy toàn bộ tệp bằng MySQL ở chế độ batch, dừng khi gặp lỗi.
-- Tệp tạo schema mới; mỗi bảng có khóa chính, bảng nghiệp vụ dùng InnoDB.
CREATE DATABASE bluemoon_test CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE bluemoon_test;
SET NAMES utf8mb4;

CREATE TABLE apartments (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    apartment_code VARCHAR(32) NOT NULL UNIQUE,
    floor INT NOT NULL,
    area DECIMAL(10,2) NOT NULL CHECK (area > 0),
    status ENUM('OCCUPIED','VACANT','RENT') NOT NULL
) ENGINE=InnoDB;

CREATE TABLE residents (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    apartment_id BIGINT NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    date_of_birth DATE NOT NULL,
    cccd VARCHAR(32) NOT NULL,
    gender VARCHAR(32) NOT NULL,
    relationship VARCHAR(64) NOT NULL,
    residence_status ENUM('PERMANENT','TEMPORARY','ABSENT') NOT NULL,
    CONSTRAINT uq_residents_cccd UNIQUE (cccd),
    FOREIGN KEY (apartment_id) REFERENCES apartments(id)
) ENGINE=InnoDB;

CREATE TABLE users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(64) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(254) NOT NULL UNIQUE,
    phone VARCHAR(32) NOT NULL,
    role ENUM('RESIDENT','ADMIN') NOT NULL DEFAULT 'RESIDENT',
    status ENUM('PENDING','ACTIVE','DISABLED') NOT NULL DEFAULT 'PENDING',
    resident_id BIGINT UNIQUE,
    CONSTRAINT uq_users_phone UNIQUE (phone),
    FOREIGN KEY (resident_id) REFERENCES residents(id)
) ENGINE=InnoDB;

CREATE TABLE vehicles (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    apartment_id BIGINT NOT NULL,
    license_plate VARCHAR(32) NOT NULL,
    plate_key VARCHAR(32) GENERATED ALWAYS AS (
        UPPER(REPLACE(REPLACE(REPLACE(license_plate, '-', ''), '.', ''), ' ', ''))
    ) STORED,
    vehicle_type ENUM('MOTORBIKE','CAR') NOT NULL,
    registered_date DATE NOT NULL,
    unregistered_date DATE,
    CHECK (unregistered_date IS NULL OR unregistered_date >= registered_date),
    INDEX vehicle_plate_period (plate_key, registered_date),
    FOREIGN KEY (apartment_id) REFERENCES apartments(id)
) ENGINE=InnoDB;

CREATE TABLE residence_changes (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    resident_id BIGINT NOT NULL,
    approved_by BIGINT,
    change_type ENUM('MOVE_IN','MOVE_OUT','TEMPORARY_STAY','TEMPORARY_ABSENCE') NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE,
    reason VARCHAR(500) NOT NULL,
    CHECK (end_date IS NULL OR end_date >= start_date),
    FOREIGN KEY (resident_id) REFERENCES residents(id),
    FOREIGN KEY (approved_by) REFERENCES users(id)
) ENGINE=InnoDB;

CREATE TABLE fee_types (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(150) NOT NULL,
    category ENUM('CONTRIBUTION','MANAGEMENT','SERVICE','MOTORBIKE_PARKING','CAR_PARKING','ELECTRICITY','WATER','INTERNET') NOT NULL,
    unit_price DECIMAL(18,4),
    is_mandatory BOOLEAN NOT NULL,
    pricing_method ENUM('PER_APARTMENT','PER_M2') NOT NULL DEFAULT 'PER_APARTMENT',
    description VARCHAR(500) NOT NULL,
    CHECK (unit_price IS NULL OR unit_price >= 0),
    CHECK ((category = 'CONTRIBUTION' AND is_mandatory = 0)
        OR (category <> 'CONTRIBUTION' AND is_mandatory = 1))
) ENGINE=InnoDB;

CREATE TABLE fee_campaigns (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    fee_type_id BIGINT NOT NULL,
    created_by BIGINT NOT NULL,
    name VARCHAR(180) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE,
    status ENUM('DRAFT','OPEN','CLOSED') NOT NULL DEFAULT 'DRAFT',
    CHECK (end_date IS NULL OR end_date >= start_date),
    FOREIGN KEY (fee_type_id) REFERENCES fee_types(id),
    FOREIGN KEY (created_by) REFERENCES users(id)
) ENGINE=InnoDB;

CREATE TABLE apartment_charges (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    campaign_id BIGINT NOT NULL,
    apartment_id BIGINT NOT NULL,
    amount_due DECIMAL(18,0),
    due_date DATE,
    CHECK (amount_due IS NULL OR amount_due >= 0),
    UNIQUE (campaign_id, apartment_id),
    FOREIGN KEY (campaign_id) REFERENCES fee_campaigns(id),
    FOREIGN KEY (apartment_id) REFERENCES apartments(id)
) ENGINE=InnoDB;

CREATE TABLE payments (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    charge_id BIGINT NOT NULL,
    recorded_by BIGINT NOT NULL,
    receipt_no VARCHAR(64) NOT NULL UNIQUE,
    amount DECIMAL(18,0) NOT NULL CHECK (amount > 0),
    paid_at DATETIME,
    method ENUM('CASH','TRANSFER') NOT NULL,
    status ENUM('PENDING','CONFIRMED','VOID') NOT NULL DEFAULT 'PENDING',
    transaction_ref VARCHAR(120) UNIQUE,
    voided_transaction_ref VARCHAR(120),
    CHECK (status <> 'CONFIRMED' OR paid_at IS NOT NULL),
    INDEX payment_report (charge_id, status, paid_at),
    FOREIGN KEY (charge_id) REFERENCES apartment_charges(id),
    FOREIGN KEY (recorded_by) REFERENCES users(id)
) ENGINE=InnoDB;

CREATE TABLE fee_rates (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    fee_type_id BIGINT NOT NULL,
    unit VARCHAR(40) NOT NULL,
    unit_price DECIMAL(18,4) NOT NULL CHECK (unit_price >= 0),
    valid_from DATE NOT NULL,
    valid_to DATE,
    UNIQUE (fee_type_id, unit, valid_from),
    CHECK (valid_to IS NULL OR valid_to >= valid_from),
    FOREIGN KEY (fee_type_id) REFERENCES fee_types(id)
) ENGINE=InnoDB;

CREATE TABLE charge_items (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    charge_id BIGINT NOT NULL,
    rate_id BIGINT,
    vehicle_id BIGINT,
    quantity DECIMAL(12,3),
    applied_unit_price DECIMAL(18,4),
    amount DECIMAL(18,0) NOT NULL CHECK (amount >= 0),
    provider_name VARCHAR(160),
    provider_ref VARCHAR(120),
    billing_month DATE,
    billing_category VARCHAR(32),
    UNIQUE KEY uq_monthly_vehicle (vehicle_id, billing_month),
    UNIQUE KEY uq_monthly_invoice (billing_month, billing_category, provider_name, provider_ref),
    CHECK (quantity IS NULL OR quantity > 0),
    CHECK (applied_unit_price IS NULL OR applied_unit_price >= 0),
    FOREIGN KEY (charge_id) REFERENCES apartment_charges(id),
    FOREIGN KEY (rate_id) REFERENCES fee_rates(id),
    FOREIGN KEY (vehicle_id) REFERENCES vehicles(id)
) ENGINE=InnoDB;

CREATE TABLE notifications (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    sender_id BIGINT,
    campaign_id BIGINT,
    message TEXT NOT NULL,
    sent_at DATETIME NOT NULL,
    FOREIGN KEY (sender_id) REFERENCES users(id),
    FOREIGN KEY (campaign_id) REFERENCES fee_campaigns(id)
) ENGINE=InnoDB;

CREATE TABLE notification_recipients (
    notification_id BIGINT NOT NULL,
    resident_id BIGINT NOT NULL,
    read_at DATETIME,
    PRIMARY KEY (notification_id, resident_id),
    FOREIGN KEY (notification_id) REFERENCES notifications(id),
    FOREIGN KEY (resident_id) REFERENCES residents(id)
) ENGINE=InnoDB;

-- Ràng buộc số tiền phải thu theo tính chất bắt buộc hoặc tự nguyện của đợt.
DELIMITER $$
CREATE PROCEDURE check_charge_amount(IN campaign BIGINT, IN due DECIMAL(18,0))
READS SQL DATA
BEGIN
    DECLARE mandatory_fee BOOLEAN;
    SELECT ft.is_mandatory INTO mandatory_fee
    FROM fee_campaigns c JOIN fee_types ft ON ft.id = c.fee_type_id
    WHERE c.id = campaign;
    IF (mandatory_fee = TRUE AND due IS NULL)
       OR (mandatory_fee = FALSE AND due IS NOT NULL) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'amount_due must match the fee type';
    END IF;
END$$
CREATE TRIGGER charges_before_insert BEFORE INSERT ON apartment_charges
FOR EACH ROW CALL check_charge_amount(NEW.campaign_id, NEW.amount_due)$$
CREATE TRIGGER charges_before_update BEFORE UPDATE ON apartment_charges
FOR EACH ROW CALL check_charge_amount(NEW.campaign_id, NEW.amount_due)$$
DELIMITER ;

-- Dữ liệu giả lập. Đặt @bluemoon_admin_hash bằng chuỗi BCrypt trước khi nạp để kích hoạt admin_demo.
-- Mật khẩu MySQL được quản lý riêng ở máy chạy thử.
START TRANSACTION;
SET @demo_hash = CASE
    WHEN CONVERT(@bluemoon_admin_hash USING utf8mb4)
         REGEXP '^[$]2[aby][$][0-9]{2}[$][./A-Za-z0-9]{53}$'
    THEN @bluemoon_admin_hash
    ELSE NULL
END;

INSERT INTO apartments (id, apartment_code, floor, area, status) VALUES
(1,'A101',1,60,'OCCUPIED'), (2,'A102',1,72,'OCCUPIED'),
(3,'A103',1,55,'OCCUPIED'), (4,'A104',1,80,'VACANT');
INSERT INTO residents (id,apartment_id,full_name,date_of_birth,cccd,gender,relationship,residence_status) VALUES
(1,1,'Cư dân mẫu A101','1993-03-08','TEST-A101','Nữ','Chủ hộ','PERMANENT'),
(2,2,'Cư dân mẫu A102','1987-06-15','TEST-A102','Nam','Chủ hộ','PERMANENT'),
(3,3,'Cư dân mẫu A103','1995-09-23','TEST-A103','Nữ','Chủ hộ','TEMPORARY');
INSERT INTO users (id,username,password,full_name,email,phone,role,status,resident_id) VALUES
(1,'admin_demo',COALESCE(@demo_hash,'!'),'Quản trị mẫu','admin@example.test','TEST-001','ADMIN',IF(@demo_hash IS NULL,'DISABLED','ACTIVE'),NULL),
(2,'resident_a101','!','Cư dân mẫu A101','a101@example.test','TEST-101','RESIDENT','DISABLED',1),
(3,'signup_demo','!','Tài khoản chờ OTP','pending@example.test','TEST-003','RESIDENT','PENDING',NULL);
INSERT INTO vehicles (id,apartment_id,license_plate,vehicle_type,registered_date) VALUES
(1,1,'TEST-M01','MOTORBIKE','2026-11-01');
INSERT INTO residence_changes (id,resident_id,approved_by,change_type,start_date,end_date,reason) VALUES
(1,3,1,'TEMPORARY_STAY','2026-11-01','2027-01-31','Đăng ký tạm trú mẫu');

INSERT INTO fee_types (id,name,category,unit_price,is_mandatory,pricing_method,description) VALUES
(1,'Quỹ vì người nghèo','CONTRIBUTION',NULL,FALSE,'PER_APARTMENT','Đóng góp tự nguyện theo đợt'),
(2,'Phí dịch vụ','SERVICE',10000,TRUE,'PER_M2','Tính theo diện tích căn hộ mỗi tháng'),
(3,'Phí gửi xe máy','MOTORBIKE_PARKING',70000,TRUE,'PER_APARTMENT','Theo xe đăng ký mỗi tháng'),
(4,'Thu hộ tiền nước','WATER',NULL,TRUE,'PER_APARTMENT','Theo thông báo của đơn vị cung cấp');
INSERT INTO fee_campaigns (id,fee_type_id,created_by,name,start_date,end_date,status) VALUES
(1,1,1,'Quỹ vì người nghèo tháng 12','2026-12-01','2026-12-31','OPEN'),
(2,1,1,'Đợt đóng góp chưa phát sinh','2027-01-01','2027-01-31','DRAFT'),
(3,1,1,'Quỹ vì người nghèo tháng 11','2026-11-01','2026-11-30','CLOSED'),
(4,2,1,'Phí dịch vụ tháng 12','2026-12-01','2026-12-31','OPEN'),
(5,3,1,'Gửi xe tháng 12','2026-12-01','2026-12-31','OPEN'),
(6,4,1,'Tiền nước tháng 12','2026-12-01','2026-12-31','OPEN');
INSERT INTO apartment_charges (id,campaign_id,apartment_id,amount_due,due_date) VALUES
(11,1,1,NULL,NULL),(12,1,2,NULL,NULL),(13,1,3,NULL,NULL),(31,3,1,NULL,NULL),
(41,4,1,600000,'2026-12-25'),(51,5,1,70000,'2026-12-25'),(61,6,2,95000,'2026-12-25');
INSERT INTO payments (id,charge_id,recorded_by,receipt_no,amount,paid_at,method,status,transaction_ref) VALUES
(1,11,1,'DEMO-001',100000,'2026-12-02 09:00:00','CASH','CONFIRMED',NULL),
(2,11,1,'DEMO-002', 50000,'2026-12-04 15:30:00','TRANSFER','CONFIRMED','BANK:DEMO-002'),
(3,12,1,'DEMO-003',200000,'2026-12-05 10:00:00','CASH','CONFIRMED',NULL),
(4,13,1,'DEMO-004', 80000,NULL,'TRANSFER','PENDING','BANK:DEMO-004'),
(5,11,1,'DEMO-005', 90000,NULL,'CASH','VOID',NULL),
(6,31,1,'DEMO-006', 40000,'2026-11-15 10:00:00','CASH','CONFIRMED',NULL),
(7,41,1,'DEMO-007',600000,'2026-12-05 11:00:00','TRANSFER','CONFIRMED','BANK:DEMO-007');
INSERT INTO fee_rates (id,fee_type_id,unit,unit_price,valid_from) VALUES
(1,2,'m²/tháng',10000,'2026-12-01'),(2,3,'xe/tháng',70000,'2026-12-01');
INSERT INTO charge_items (id,charge_id,rate_id,vehicle_id,quantity,applied_unit_price,amount,provider_name,provider_ref) VALUES
(1,41,1,NULL,60,10000,600000,NULL,NULL),(2,51,2,1,1,70000,70000,NULL,NULL),
(3,61,NULL,NULL,NULL,NULL,95000,'Đơn vị nước mẫu','WATER-DEMO-A102');
INSERT INTO notifications (id,sender_id,campaign_id,message,sent_at) VALUES
(1,1,1,'Mời cư dân tham gia đợt đóng góp tháng 12.','2026-12-01 08:00:00');
INSERT INTO notification_recipients (notification_id,resident_id,read_at) VALUES
(1,1,'2026-12-02 07:00:00'),(1,2,NULL),(1,3,NULL);
COMMIT;
