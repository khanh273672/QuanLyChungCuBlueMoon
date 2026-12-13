# Chạy phần thống kê đóng góp

Trang quản trị ở `/admin/contribution-reports`. Trang đăng nhập ở `/login` và trang đăng ký ở `/register`.

## MySQL

`database/bluemoon-test.sql` tạo schema `bluemoon_test` kèm dữ liệu mẫu. Chạy tệp trên máy chưa có schema đó. Nếu đã có schema thử nghiệm theo ERD của nhóm, dùng lại schema hiện có.

Báo cáo yêu cầu một tài khoản trong `users` có `role = 'ADMIN'`, `status = 'ACTIVE'` và mật khẩu được băm bằng BCrypt. Khi nạp dữ liệu lần đầu, có thể tạo mã băm bằng `htpasswd -nBC 12 admin_demo` nếu đã cài công cụ Apache. Lấy chuỗi BCrypt sau dấu hai chấm, đặt vào biến phiên MySQL trước khi chạy tệp trong cùng kết nối.

```sql
SET @bluemoon_admin_hash = '<chuỗi BCrypt của mật khẩu quản trị thử nghiệm>';
SOURCE database/bluemoon-test.sql
```

## Khởi động

Đặt các biến môi trường sau cho backend. Điều chỉnh cổng MySQL và tài khoản theo máy đang chạy.

```
SPRING_DATASOURCE_URL=jdbc:mysql://127.0.0.1:3306/bluemoon_test
SPRING_DATASOURCE_USERNAME=<tài khoản MySQL>
SPRING_DATASOURCE_PASSWORD=<mật khẩu MySQL>
SPRING_JPA_HIBERNATE_DDL_AUTO=validate
```

Trong `backend`, dùng `mvn spring-boot:run` hoặc Maven Wrapper. Trong `frontend`, chạy `npm install` và `npm run dev`. Vite chuyển tiếp `/api` đến backend ở cổng 8080. Khi triển khai frontend đã build, cấu hình cùng nguồn cho `/api` và phục vụ `index.html` cho đường dẫn trang React. Dùng HTTPS và đặt `SERVER_SERVLET_SESSION_COOKIE_SECURE=true` khi triển khai.

## Phiên đăng nhập

Đăng nhập một lần ở `/login`. Backend giữ phiên, trình duyệt gửi cookie `JSESSIONID` với các yêu cầu cùng nguồn. Báo cáo, API thu phí và kích hoạt tài khoản yêu cầu quyền `ADMIN`.

Khi gọi API trực tiếp, lấy `headerName` và `token` từ `GET /api/auth/csrf`, rồi gửi token trong header tương ứng khi đăng ký, đăng nhập, đăng xuất hoặc gửi yêu cầu thay đổi dữ liệu. Giữ cookie giữa các lần gọi và lấy token mới sau đăng nhập. `POST /api/auth/logout` kết thúc phiên.

## Kiểm tra kết quả

Đăng nhập bằng tài khoản quản trị để mở `/admin/contribution-reports`. Đợt “Quỹ vì người nghèo tháng 12” cho kết quả **350.000 đồng, 2 căn, 3 lần đóng**. Lọc riêng ngày 04/12/2026 cho kết quả **50.000 đồng, 1 căn, 1 lần đóng**. Khoản chờ xác nhận và khoản hủy được loại khỏi báo cáo.

Phần tạo khoản thu ghi `fee_campaigns` và `apartment_charges`. Phần thu phí ghi `payments`, dùng `CONFIRMED` và `paid_at` khi thu thành công. Các thay đổi này xuất hiện sau khi làm mới báo cáo.
