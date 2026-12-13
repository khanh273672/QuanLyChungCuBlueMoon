# BlueMoon

Ứng dụng web quản lý thu phí chung cư. Ban quản trị lập đợt thu, theo dõi khoản phải nộp theo căn hộ và đối chiếu các lần nộp. Cư dân xem phí của căn hộ đã liên kết và gửi thông tin chuyển khoản để Ban quản trị xác nhận.

## Phạm vi trên main

| Phần | Chức năng |
| --- | --- |
| Tài khoản | Đăng ký cư dân, đăng nhập, đăng xuất, sửa thông tin cá nhân và đổi mật khẩu. |
| Căn hộ và cư dân | Thêm, sửa, tìm kiếm hồ sơ. Xóa căn hộ chưa có dữ liệu liên kết. Gắn và sửa liên kết tài khoản cư dân. Thêm, sửa và lọc lịch sử tạm trú, tạm vắng, chuyển đến và chuyển đi. |
| Loại phí và đợt thu | Thêm, sửa loại phí. Tạo đợt thu, phân bổ theo căn hoặc diện tích, sửa thông tin và đóng đợt. |
| Phí theo tháng | Đăng ký xe máy, ô tô và lập phí cho xe đang gửi vào ngày đầu kỳ. Nhập hóa đơn điện, nước, Internet theo căn, xem trước và tạo đợt thu hộ. |
| Thu phí | Ban quản trị ghi nhận lần nộp và hủy khoản ghi nhầm. Cư dân gửi số tiền và mã giao dịch cho phí bắt buộc. Ban quản trị xác nhận hoặc từ chối khoản cư dân gửi. |
| Thống kê | Báo cáo đóng góp tự nguyện theo đợt, khoảng ngày và căn hộ. Báo cáo phí bắt buộc theo đợt và căn hộ với số phải thu, đã thu và còn phải thu. |

Khoản nộp đi qua trạng thái chờ trước khi được cộng vào thống kê. Khi đóng đợt, Ban quản trị vẫn xử lý được các khoản đã ghi nhận. Web dùng mã giao dịch để đối chiếu chuyển khoản thực hiện bên ngoài ứng dụng.

## Cài đặt và demo

Backend dùng Java 17, Spring Boot, Spring Security và Maven Wrapper. Frontend dùng React và Vite. Cơ sở dữ liệu dùng MySQL.

1. Chuẩn bị JDK 17, Node.js từ 22.12 và MySQL 8.4.
2. Nạp tệp tạo schema và tệp dữ liệu trình diễn bằng [hướng dẫn cài đặt và khởi tạo demo](docs/demo.md#2-khởi-tạo-dữ-liệu-demo).
3. Khởi động backend trên cổng 8080 và frontend trên cổng 5173, rồi mở [BlueMoon trên máy chạy demo](http://localhost:5173/login). [Lệnh chạy backend và frontend](docs/demo.md#3-khởi-động-ứng-dụng)

Trang demo có tài khoản Ban quản trị và cư dân A102. [Tài khoản đăng nhập demo](docs/demo.md#4-tài-khoản-demo)

## Tài liệu bàn giao

| Tài liệu | Nội dung |
| --- | --- |
| [ERD BlueMoon](docs/erd.md) | Bảng, khóa và quan hệ theo SQL hiện tại, kèm quy tắc tính báo cáo. |
| [Cài đặt và demo](docs/demo.md) | Khởi tạo schema, nạp dữ liệu mẫu, chạy ứng dụng và nâng cấp database đã có. |
| [API và cách kiểm tra thống kê](docs/contribution-statistics.md) | Phiên đăng nhập, API đợt thu, thu phí và báo cáo. |

## Thành viên nhóm

| Họ tên | Mã sinh viên | Phần phụ trách |
| --- | --- | --- |
| Nguyễn Quang Khánh | 202516818 | Đăng ký và đăng nhập |
| Đinh Đức Hùng | 202416924 | Thống kê các khoản đóng góp |
| Nguyễn Hoàng Hiệp | 20235708 | Thu phí |
| Trương Đại Minh | 202416979 | Database, ERD, báo cáo và thuyết trình |
| Cao Thành Đạt | 20225803 | Tạo khoản thu |
