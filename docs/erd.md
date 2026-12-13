# ERD BlueMoon

Sơ đồ được đối chiếu với [schema MySQL](../database/bluemoon-test.sql) trên `main` sau PR #10. PK là khóa chính, FK là khóa ngoại, UK là giá trị duy nhất. Vòng tròn ở đầu liên kết biểu thị quan hệ tùy chọn.

```mermaid
erDiagram
    apartments ||--o{ residents : "có hồ sơ"
    apartments ||--o{ vehicles : "đăng ký xe"
    residents |o--o| users : "liên kết tài khoản"
    residents ||--o{ residence_changes : "có biến động"
    users |o--o{ residence_changes : "duyệt"
    fee_types ||--o{ fee_campaigns : "phân loại"
    users ||--o{ fee_campaigns : "tạo đợt"
    fee_campaigns ||--o{ apartment_charges : "phân bổ"
    apartments ||--o{ apartment_charges : "phải nộp"
    apartment_charges ||--o{ payments : "có lần nộp"
    users ||--o{ payments : "ghi nhận hoặc gửi"
    fee_types ||--o{ fee_rates : "có đơn giá"
    apartment_charges ||--o{ charge_items : "gồm chi tiết"
    fee_rates |o--o{ charge_items : "áp dụng đơn giá"
    vehicles |o--o{ charge_items : "phát sinh phí"
    users |o--o{ notifications : "gửi thông báo"
    fee_campaigns |o--o{ notifications : "liên quan"
    notifications ||--o{ notification_recipients : "gửi đến"
    residents ||--o{ notification_recipients : "nhận"

    apartments {
        bigint id PK
        varchar apartment_code UK
        int floor
        decimal area
        enum status
    }
    residents {
        bigint id PK
        bigint apartment_id FK
        varchar full_name
        date date_of_birth
        varchar cccd UK
        varchar gender
        varchar relationship
        enum residence_status
    }
    users {
        bigint id PK
        varchar username UK
        varchar password "Chuỗi băm BCrypt"
        varchar full_name
        varchar email UK
        varchar phone UK
        enum role
        enum status
        bigint resident_id FK, UK "Tùy chọn"
    }
    vehicles {
        bigint id PK
        bigint apartment_id FK
        varchar license_plate
        varchar plate_key "Biển số chuẩn hóa từ license_plate"
        enum vehicle_type
        date registered_date
        date unregistered_date "Tùy chọn"
    }
    residence_changes {
        bigint id PK
        bigint resident_id FK
        bigint approved_by FK "Tùy chọn"
        enum change_type
        date start_date
        date end_date "Tùy chọn"
        varchar reason
    }
    fee_types {
        bigint id PK
        varchar name
        enum category
        decimal unit_price "Tùy chọn"
        boolean is_mandatory
        enum pricing_method
        varchar description
    }
    fee_campaigns {
        bigint id PK
        bigint fee_type_id FK
        bigint created_by FK
        varchar name
        date start_date
        date end_date "Tùy chọn"
        enum status
    }
    apartment_charges {
        bigint id PK
        bigint campaign_id FK
        bigint apartment_id FK
        decimal amount_due "Để trống cho đóng góp tự nguyện"
        date due_date "Tùy chọn"
    }
    payments {
        bigint id PK
        bigint charge_id FK
        bigint recorded_by FK
        varchar receipt_no UK
        decimal amount
        datetime paid_at "Bắt buộc khi CONFIRMED"
        enum method
        enum status
        varchar transaction_ref UK "Tùy chọn"
        varchar voided_transaction_ref "Mã gốc của khoản Ban quản trị hủy"
    }
    fee_rates {
        bigint id PK
        bigint fee_type_id FK
        varchar unit
        decimal unit_price
        date valid_from
        date valid_to "Tùy chọn"
    }
    charge_items {
        bigint id PK
        bigint charge_id FK
        bigint rate_id FK "Tùy chọn"
        bigint vehicle_id FK "Tùy chọn"
        decimal quantity "Tùy chọn"
        decimal applied_unit_price "Tùy chọn"
        decimal amount
        varchar provider_name "Tùy chọn"
        varchar provider_ref "Tùy chọn"
        date billing_month "Ngày đầu kỳ của chi tiết v2"
        varchar billing_category "Nhóm phí của chi tiết v2"
    }
    notifications {
        bigint id PK
        bigint sender_id FK "Tùy chọn"
        bigint campaign_id FK "Tùy chọn"
        text message
        datetime sent_at
    }
    notification_recipients {
        bigint notification_id PK, FK
        bigint resident_id PK, FK
        datetime read_at "Tùy chọn"
    }
```

## Ràng buộc theo nhóm dữ liệu

| Nhóm | Quy tắc |
| --- | --- |
| Tài khoản | `username`, `email` và `phone` duy nhất. Mỗi hồ sơ cư dân gắn tối đa một tài khoản. Tài khoản cư dân có thể chưa được liên kết. |
| Loại phí | `CONTRIBUTION` là đóng góp tự nguyện. Các nhóm phí còn lại là phí bắt buộc. Hệ thống tạo khoản phải thu theo `PER_APARTMENT` hoặc `PER_M2`. |
| Khoản theo căn | Cặp `(campaign_id, apartment_id)` duy nhất. Trigger yêu cầu phí bắt buộc có `amount_due`. Đóng góp tự nguyện để trường này trống. |
| Biên nhận | `receipt_no` duy nhất. `transaction_ref` duy nhất khi có giá trị. Khoản `CONFIRMED` có `paid_at`. Khi Ban quản trị hủy khoản do mình ghi nhận, mã giao dịch gốc chuyển sang `voided_transaction_ref` để giữ lịch sử và cho phép ghi nhận lại giao dịch. |
| Bảng hỗ trợ | `fee_rates` có khóa duy nhất theo `(fee_type_id, unit, valid_from)`. `notification_recipients` có khóa chính ghép `(notification_id, resident_id)`. Các bảng xe, biến động cư trú, dòng chi tiết và thông báo được thể hiện theo schema. |

## Luồng nghiệp vụ trên main

| Luồng | Dữ liệu đi qua |
| --- | --- |
| Đăng ký và liên kết | Đăng ký tạo `users` vai trò `RESIDENT`. Ban quản trị gắn tài khoản với `residents` qua `users.resident_id`. Hồ sơ cư dân xác định căn hộ qua `residents.apartment_id`. |
| Tạo đợt thu | `fee_types` xác định tính chất và cách tính. Tạo `fee_campaigns` trạng thái `OPEN`. Phí bắt buộc tạo `apartment_charges` cho các căn áp dụng. Với đóng góp tự nguyện, tạo khoản theo căn khi ghi nhận lần đầu nếu chưa có. |
| Nộp và xác nhận | Mỗi lần nộp tạo `payments` trạng thái `PENDING`. Xác nhận chuyển thành `CONFIRMED` và ghi `paid_at`. Từ chối khoản chờ do cư dân gửi hoặc hủy khoản ghi nhầm của Ban quản trị chuyển biên nhận sang `VOID`. Đợt `CLOSED` vẫn xử lý được các khoản đã ghi nhận. |
| Thống kê | Nối `fee_campaigns` → `apartment_charges` → `payments` rồi nhóm theo `apartments`. Báo cáo chỉ cộng tiền `CONFIRMED`. Báo cáo đóng góp lọc theo `paid_at`. Báo cáo phí bắt buộc tính khoản còn phải thu theo từng căn. |
| Phí theo tháng | Tạo một `charge_items` cho mỗi xe hoặc hóa đơn, cộng các dòng theo căn vào `apartment_charges`. Một đăng ký xe chỉ được tính một lần mỗi kỳ. Mã hóa đơn duy nhất theo kỳ, nhóm phí và nhà cung cấp. |

Xem [hướng dẫn demo](demo.md) để theo dõi các luồng với dữ liệu mẫu.
