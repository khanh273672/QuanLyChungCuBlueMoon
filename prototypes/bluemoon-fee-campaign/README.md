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
| PATCH | `/api/fee-campaigns/{id}/status` | OPEN → CLOSED / CANCELLED |

### Ví dụ
```bash
# Phí bắt buộc: tạo khoản cho tất cả căn
curl -X POST localhost:8080/api/fee-campaigns -H 'Content-Type: application/json' -d '{
  "feeTypeId":1,"createdBy":1,"name":"Phí quản lý T12/2026",
  "startDate":"2026-12-01","dueDate":"2026-12-31","amountDue":150000}'

# Đóng góp tự nguyện: chỉ tạo đợt, chưa tạo khoản (amount_due = NULL, tạo ở luồng 3)
curl -X POST localhost:8080/api/fee-campaigns -H 'Content-Type: application/json' -d '{
  "feeTypeId":2,"createdBy":1,"name":"Quỹ vì người nghèo 2026","startDate":"2026-12-01"}'
```

## Quy tắc đã cài
- `CONTRIBUTION` ⇔ `is_mandatory = false` (kiểm tra ở service và CHECK trong DB).
- Phí bắt buộc: tạo `apartment_charges` cho từng căn, `amount_due` = `amountDue` của request hoặc `unit_price` của loại phí.
- Đợt tự nguyện: không tạo khoản, `amount_due = NULL`; khoản của căn do luồng 3 tạo khi nhận đóng góp đầu tiên.
- `UNIQUE (campaign_id, apartment_id)`: mỗi căn một khoản trong một đợt.
- Không có API sửa loại/tính bắt buộc của đợt đã tạo.

## Việc cần ghép với nhóm
- `createdBy` đang truyền trong request; khi có đăng nhập (luồng 1) thì lấy từ người dùng hiện tại và kiểm tra role quản trị.
- Entity `User`, `Apartment` ở đây là bản tối thiểu, thay bằng entity của nhóm.
- Chặn hủy đợt đã có `payments` CONFIRMED (xem TODO trong `FeeCampaignService.changeStatus`).
