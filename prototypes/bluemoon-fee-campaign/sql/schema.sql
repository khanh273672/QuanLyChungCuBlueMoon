-- BlueMoon · Luồng 2: Tạo khoản thu  (MySQL 8.0.16+)
-- users và apartments do luồng 1 / dữ liệu nền quản lý. Bản dưới đây là bản tối thiểu
-- để chạy độc lập; khi ghép với nhóm, bỏ 2 bảng này và dùng bảng của nhóm.

CREATE TABLE IF NOT EXISTS users (
  id        BIGINT AUTO_INCREMENT PRIMARY KEY,
  username  VARCHAR(50)  NOT NULL UNIQUE,
  full_name VARCHAR(100) NOT NULL
);

CREATE TABLE IF NOT EXISTS apartments (
  id             BIGINT AUTO_INCREMENT PRIMARY KEY,
  apartment_code VARCHAR(20) NOT NULL UNIQUE,
  area           DECIMAL(10,2) NULL,          -- m², dùng cho phí tính theo m²
  CONSTRAINT chk_apartment_area CHECK (area IS NULL OR area > 0)
);

CREATE TABLE IF NOT EXISTS fee_types (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  name         VARCHAR(100) NOT NULL,
  category     ENUM('SERVICE','MANAGEMENT','MOTORBIKE_PARKING','CAR_PARKING','UTILITY','WATER','ELECTRICITY','INTERNET','CONTRIBUTION') NOT NULL,
  unit_price   DECIMAL(18,2) NULL,
  is_mandatory BOOLEAN NOT NULL,
  pricing_method ENUM('PER_APARTMENT','PER_M2') NOT NULL DEFAULT 'PER_APARTMENT',
  description  VARCHAR(255) NULL,
  -- Quy ước: CONTRIBUTION <=> tự nguyện
  CONSTRAINT chk_fee_type_contribution
    CHECK ((category = 'CONTRIBUTION' AND is_mandatory = FALSE)
        OR (category <> 'CONTRIBUTION' AND is_mandatory = TRUE)),
  CONSTRAINT chk_fee_type_price CHECK (unit_price IS NULL OR unit_price >= 0)
);

CREATE TABLE IF NOT EXISTS fee_campaigns (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  fee_type_id BIGINT       NOT NULL,
  created_by  BIGINT       NOT NULL,
  name        VARCHAR(150) NOT NULL,
  start_date  DATE         NOT NULL,
  end_date    DATE         NULL,
  status      ENUM('DRAFT','OPEN','CLOSED') NOT NULL DEFAULT 'OPEN',
  CONSTRAINT fk_campaign_type FOREIGN KEY (fee_type_id) REFERENCES fee_types(id),
  CONSTRAINT fk_campaign_user FOREIGN KEY (created_by)  REFERENCES users(id),
  CONSTRAINT chk_campaign_dates CHECK (end_date IS NULL OR end_date >= start_date)
);

CREATE TABLE IF NOT EXISTS apartment_charges (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  campaign_id  BIGINT NOT NULL,
  apartment_id BIGINT NOT NULL,
  amount_due   DECIMAL(18,0) NULL,   -- NULL với đóng góp tự nguyện
  due_date     DATE NULL,
  CONSTRAINT fk_charge_campaign  FOREIGN KEY (campaign_id)  REFERENCES fee_campaigns(id),
  CONSTRAINT fk_charge_apartment FOREIGN KEY (apartment_id) REFERENCES apartments(id),
  CONSTRAINT uq_charge_campaign_apartment UNIQUE (campaign_id, apartment_id),
  CONSTRAINT chk_charge_amount CHECK (amount_due IS NULL OR amount_due > 0)
);
