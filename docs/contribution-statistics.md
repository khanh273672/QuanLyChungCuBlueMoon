# Chạy phần thống kê đóng góp

Trang đăng nhập ở `/login` và trang đăng ký ở `/register`. Sau khi đăng nhập bằng tài khoản quản trị, trang **Đợt thu và thu phí** mở tại `/admin/fee-campaigns`. Trang **Thống kê đóng góp** nằm ở `/admin/contribution-reports`.

Mục **Thống kê phí bắt buộc** ở `/admin/mandatory-fee-reports` hiển thị tổng phải thu, số đã xác nhận và số còn phải thu theo đợt và theo căn. Tiền đóng vượt của một căn không bù khoản còn thiếu của căn khác. Có thể mở trực tiếp báo cáo từ **Xem thống kê đợt này** trong màn hình thu phí.

## MySQL

`database/bluemoon-test.sql` tạo schema `bluemoon_test` kèm dữ liệu mẫu và cột `fee_types.pricing_method`. Với schema BlueMoon chung đã có dữ liệu, chọn schema đó và chạy [migration pricing_method](../database/migrations/001-fee-type-pricing-method.sql) trước khi khởi động backend. Migration gán `PER_M2` cho phí dịch vụ và quản lý chưa có cấu hình, giữ các cách tính đã gán trước đó. Nếu chỉ một trong hai loại phí tính theo diện tích theo quy định của nhóm, chỉnh danh sách loại phí trong migration trước khi chạy lần đầu.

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

Đăng nhập một lần ở `/login`. Backend giữ phiên, trình duyệt gửi cookie `JSESSIONID` với các yêu cầu cùng nguồn. API loại phí, đợt thu, thu phí, báo cáo và kích hoạt tài khoản yêu cầu quyền `ADMIN`.

Khi gọi API trực tiếp, lấy `headerName` và `token` từ `GET /api/auth/csrf`, rồi gửi token trong header tương ứng khi đăng ký, đăng nhập, đăng xuất hoặc gửi yêu cầu thay đổi dữ liệu. Giữ cookie giữa các lần gọi và lấy token mới sau đăng nhập. `POST /api/auth/logout` kết thúc phiên.

Trang **Tài khoản** cho cư dân và Ban quản trị cập nhật họ tên, email và số điện thoại. Đổi email hoặc mật khẩu cần xác minh bằng mật khẩu hiện tại. Sau khi đổi mật khẩu, các phiên cũ hết hiệu lực và người dùng đăng nhập lại bằng mật khẩu mới.

Với database đã tạo trước tính năng này, chạy `database/migrations/002-unique-user-phone.sql` trong schema BlueMoon để bảo đảm mỗi số điện thoại thuộc một tài khoản. Nếu migration báo trùng, đối chiếu các tài khoản trùng số trước khi chạy lại.

## API đợt thu và thanh toán

| Yêu cầu | Kết quả |
| --- | --- |
| `GET /api/fee-types`, `POST /api/fee-types`, `PUT /api/fee-types/{id}` | Xem, tạo hoặc sửa loại phí. `pricingMethod` nhận `PER_APARTMENT` hoặc `PER_M2`. |
| `GET /api/fee-campaigns`, `POST /api/fee-campaigns` | Xem hoặc tạo đợt thu. Gửi `feeTypeId`, `name`, `startDate` và các thông tin phân bổ nếu có. Đợt mới ở trạng thái `OPEN`. |
| `GET /api/fee-campaigns/{id}/charges` | Xem các khoản phải thu theo căn hộ. Phí bắt buộc tạo khoản trước, đóng góp tự nguyện tạo khoản khi ghi nhận lần đầu. |
| `PUT /api/fee-campaigns/{id}` | Sửa tên, ngày bắt đầu và ngày kết thúc của đợt đang mở. Với phí bắt buộc, gửi `dueDateUpdate.date` để cập nhật hạn đóng cho các căn trong đợt. |
| `POST /api/payments` | Ghi nhận khoản thu `PENDING` bằng `campaignId`, `apartmentId`, `receiptNo`, `amount` và `method`. |
| `GET /api/payments?campaignId={id}` | Xem các biên nhận và trạng thái theo đợt. |
| `PATCH /api/payments/{id}/confirm` | Xác nhận khoản đang chờ. Báo cáo bắt đầu tính khoản thu từ lúc xác nhận. |
| `PATCH /api/payments/{id}/reject` | Ban quản trị từ chối khoản đang chờ do cư dân gửi. Biên nhận chuyển sang `VOID` và giải phóng số tiền đang giữ. |
| `PATCH /api/fee-campaigns/{id}/status` | Gửi trạng thái `CLOSED` để đóng đợt đang mở. |

Backend lấy người tạo đợt và người ghi nhận khoản thu từ phiên. Chỉ đợt `OPEN` nhận khoản mới. Đợt `CLOSED` vẫn cho xác nhận khoản đã ghi nhận, còn đợt `DRAFT` chỉ dùng để đọc. API xác nhận từ chối khoản `VOID`.

Gửi lại cùng mã biên nhận với cùng dữ liệu sẽ nhận về khoản đã lưu. Nếu đợt, căn hộ, số tiền, phương thức hoặc mã giao dịch thay đổi, API trả `409 Conflict`. Số tiền ghi nhận dùng đơn vị đồng nguyên.

## Kiểm tra kết quả

Trong trang **Đợt thu và thu phí**, chọn loại phí và tạo đợt. Chọn căn hộ, nhập số tiền và mã biên nhận, rồi bấm **Ghi nhận khoản thu**. Bấm **Xác nhận** ở dòng biên nhận vừa tạo. Với đợt đóng góp tự nguyện, bấm **Xem thống kê đợt này** để mở đúng báo cáo.

Ở mục **Quản lý đợt thu**, chọn đợt đang mở rồi bấm **Sửa thông tin** để cập nhật tên hoặc ngày. Với phí bắt buộc, chọn **Cập nhật hạn đóng cho các căn trong đợt** để đặt hạn chung hoặc bỏ hạn đóng. Mức phí và biên nhận giữ theo dữ liệu đã ghi. Sau khi bấm **Đóng đợt thu** và xác nhận, đợt ngừng tiếp nhận khoản nộp mới. Các khoản đang chờ vẫn có thể được xác nhận.

Trong mục **Loại phí**, có thể thêm hoặc sửa tên, nhóm, cách tính, đơn giá mặc định và mô tả. Bấm **Tạo đợt với loại phí này** để mở form tạo đợt với loại vừa lưu. Đơn giá mới dùng cho các đợt tạo sau khi lưu. Nhóm của loại phí đã có đợt thu được khóa để giữ quy tắc thu phí và báo cáo hiện có.

Đợt mẫu “Quỹ vì người nghèo tháng 12” ban đầu có **350.000 đồng, 2 căn, 3 lần đóng**. Lọc riêng ngày 04/12/2026 cho kết quả **50.000 đồng, 1 căn, 1 lần đóng**. Khoản chờ xác nhận và khoản hủy được loại khỏi báo cáo.

Phần tạo khoản thu ghi `fee_campaigns` và `apartment_charges`. Phần thu phí ghi `payments`, dùng `CONFIRMED` và `paid_at` khi thu thành công. Các thay đổi này xuất hiện sau khi làm mới báo cáo.

## Cư dân gửi khoản nộp

Cư dân đăng ký và báo tên đăng nhập cho Ban quản trị. Ban quản trị dùng trang **Liên kết cư dân** để gắn tài khoản với hồ sơ có sẵn. Sau khi đăng nhập, cư dân vào `/resident/fees` và xem các khoản phí bắt buộc đã phân bổ cho căn hộ của mình.

Sau khi chuyển khoản theo thông tin Ban quản trị cung cấp, cư dân nhập số tiền và mã giao dịch. Trong **Đợt thu và thu phí**, Ban quản trị chọn đợt tương ứng, đối chiếu mã giao dịch với khoản chuyển tiền và xác nhận biên nhận. Khoản đang chờ được hiển thị riêng. Báo cáo chỉ cộng khoản đã xác nhận.

Cả khoản cư dân gửi và khoản Ban quản trị ghi nhận đều dùng số dư khả dụng của phí bắt buộc, sau khi trừ các khoản đã thu và đang chờ. Nếu mã giao dịch sai, Ban quản trị chọn **Từ chối khoản nộp** để cư dân gửi lại với mã đúng. Biên nhận bị từ chối giữ mã đã gửi để đối chiếu.

## Quản lý căn hộ và cư dân

Ban quản trị dùng các trang **Căn hộ** và **Cư dân** để thêm, sửa và tìm kiếm hồ sơ. Trang cư dân tìm theo họ tên, mã căn, CCCD hoặc tên đăng nhập. Khi một tài khoản được gắn nhầm hồ sơ, vào **Liên kết cư dân**, chọn tài khoản trong **Sửa liên kết đã gán**, kiểm tra căn hiện tại rồi chọn hồ sơ đúng. Khoản phải thu và biên nhận đã có tiếp tục thuộc về căn hộ đã ghi nhận.
