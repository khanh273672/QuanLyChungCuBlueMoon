# BlueMoon · Luồng 2 — Tạo khoản thu

Người thực hiện: Ban quản trị. Bảng: `fee_types`, `fee_campaigns`, `apartment_charges` (đọc `users`, `apartments`).

## Chạy
```bash
mysql -u root -p -e "CREATE DATABASE bluemoon CHARACTER SET utf8mb4"
mysql -u root -p bluemoon < sql/schema.sql
mysql -u root -p bluemoon < sql/sample-data.sql   # tùy chọn
DB_USER=root DB_PASS=root mvn spring-boot:run
mvn test
```

## API
| Method | URL | Mô tả |
|---|---|---|
| POST | `/api/fee-types` | Tạo loại khoản thu |
| GET | `/api/fee-types` | Danh sách loại |
| POST | `/api/fee-campaigns` | Lập đợt thu (+ khoản theo căn nếu bắt buộc) |
| GET | `/api/fee-campaigns` | Danh sách đợt |
| GET | `/api/fee-campaigns/{id}` | Chi tiết đợt |
| GET | `/api/fee-campaigns/{id}/charges` | Khoản theo căn của đợt |
| PATCH | `/api/fee-campaigns/{id}/status` | OPEN → CLOSED |

### Ví dụ
```bash
# Phí bắt buộc: tạo khoản cho tất cả căn. Người tạo lấy từ tài khoản đăng nhập
# (prototype: header X-Username). Phí quản lý là PER_M2 nên mỗi căn = 10.000đ × diện tích.
curl -X POST localhost:8080/api/fee-campaigns -H 'Content-Type: application/json' -H 'X-Username: admin' -d '{
  "feeTypeId":1,"name":"Phí quản lý T12/2026",
  "startDate":"2026-12-01","dueDate":"2026-12-31"}'

# Đóng góp tự nguyện: chỉ tạo đợt, chưa tạo khoản (amount_due = NULL, tạo ở luồng 3)
curl -X POST localhost:8080/api/fee-campaigns -H 'Content-Type: application/json' -H 'X-Username: admin' -d '{
  "feeTypeId":2,"name":"Quỹ vì người nghèo 2026","startDate":"2026-12-01"}'
```

## Quy tắc đã cài
- Mã loại phí (`FeeCategory`): `SERVICE, MANAGEMENT, MOTORBIKE_PARKING, CAR_PARKING, UTILITY, WATER, ELECTRICITY, INTERNET, CONTRIBUTION` — dùng chung cho Java và MySQL.
- `CONTRIBUTION` ⇔ `is_mandatory = false` (kiểm tra ở service và CHECK trong DB).
- Cách tính (`pricing_method` của loại phí):
  - `PER_APARTMENT`: mỗi căn = đơn giá.
  - `PER_M2`: mỗi căn = đơn giá × diện tích căn, làm tròn về đồng (VD 10.000đ/m² × 50 m² = 500.000đ). Căn thiếu diện tích → 400, không tạo đợt.
  - Đơn giá lấy từ `amountDue` của request (nếu có), không thì từ `unit_price` của loại phí.
- Đợt tự nguyện: không tạo khoản, `amount_due = NULL`; khoản của căn do luồng 3 tạo khi nhận đóng góp đầu tiên.
- `UNIQUE (campaign_id, apartment_id)`: mỗi căn một khoản trong một đợt.
- Người tạo đợt (`created_by`) lấy từ tài khoản quản trị đang đăng nhập (`CurrentUserProvider`), không nhận từ request.
- Trạng thái đợt: `DRAFT`, `OPEN`, `CLOSED`. Đợt `DRAFT` (dữ liệu chung) chỉ để đọc; API chỉ cho `OPEN → CLOSED`; không có hủy đợt, không mở lại đợt đã đóng. (`VOID` bên Payment dùng để hủy một lần nộp.)
- Không có API sửa loại/tính bắt buộc của đợt đã tạo.

## Nâng cấp DB cũ
Đã tạo DB bằng schema cũ: chạy `sql/migration-from-v1.sql` (thêm `apartments.area`, `fee_types.pricing_method`, đổi `PARKING` → `MOTORBIKE_PARKING`/`CAR_PARKING`).

## Việc cần làm khi ghép vào backend chung
- Chuyển code vào module backend chung (package, entity `FeeType`/`FeeCampaign`/`ApartmentCharge`), bỏ `prototypes/bluemoon-fee-campaign` và `users`/`apartments` bản tối thiểu.
- Thay `HeaderCurrentUserProvider` bằng bản đọc từ SecurityContext + kiểm tra role quản trị.
- Đối chiếu `fee_types.pricing_method`, `apartments.area` và ENUM `fee_campaigns.status` (`DRAFT`, `OPEN`, `CLOSED`) với schema chung, rồi thống nhất một bản.
- Màn hình tạo đợt và liên kết chi tiết đợt → Payment với `campaignId` thuộc phía frontend/Payment của nhóm.
