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

## Cài đặt và sử dụng

Chuẩn bị Git, JDK 17, Node.js từ 22.12 kèm npm và MySQL 8.4 kèm chương trình `mysql`.

```text
git clone --branch main https://github.com/khanh273672/QuanLyChungCuBlueMoon.git
cd QuanLyChungCuBlueMoon
```

1. **Khởi tạo database demo.** Nạp `database/bluemoon-test.sql` rồi `database/seed-demo.sql` để tạo schema `bluemoon_test`, tài khoản và dữ liệu mẫu. Schema tạo mới đã có cấu trúc v2. [Lệnh nạp SQL và cấp quyền MySQL](docs/demo.md#2-khởi-tạo-dữ-liệu-demo)
2. **Khởi động hai phần của ứng dụng.** Chạy backend trên cổng 8080 với cấu hình MySQL vừa tạo. Trong terminal thứ hai, dựng và chạy frontend trên cổng 5173. [Lệnh chạy trên Windows, macOS và Linux](docs/demo.md#3-khởi-động-ứng-dụng)
3. **Mở BlueMoon.** Vào trang đăng nhập và dùng tài khoản mẫu của Ban quản trị hoặc cư dân A102. [Mở trang đăng nhập](http://localhost:5173/login) · [Tài khoản demo](docs/demo.md#4-tài-khoản-demo) · [Cách sử dụng theo vai trò](docs/demo.md#7-sử-dụng-bluemoon)

Nếu đã có database v1 và muốn giữ dữ liệu, sao lưu schema hiện có rồi áp dụng các migration còn thiếu đến `004` trước khi chạy backend từ `main`. [Hướng dẫn nâng cấp database](docs/demo.md#5-nâng-cấp-database-đã-có)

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
