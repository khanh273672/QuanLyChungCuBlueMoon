# Cài đặt và chạy demo BlueMoon

## 1. Chuẩn bị

- Cài Git, JDK 17, Node.js từ 22.12 đi kèm npm và MySQL 8.4 đi kèm chương trình `mysql`. Kiểm tra bằng `git --version`, `java -version`, `node --version`, `npm --version` và `mysql --version`. [Yêu cầu Node.js của Vite](https://v8.vite.dev/guide/)
- Khởi động MySQL trên máy. Hướng dẫn dùng địa chỉ `127.0.0.1` và cổng mặc định `3306`.
- Tải repo và chạy các lệnh nạp dữ liệu từ thư mục gốc.

```text
git clone https://github.com/khanh273672/QuanLyChungCuBlueMoon.git
cd QuanLyChungCuBlueMoon
```

## 2. Khởi tạo dữ liệu demo

Nạp hai tệp theo thứ tự dưới đây. Tệp đầu tạo schema `bluemoon_test` và dữ liệu kiểm thử nền. Tệp thứ hai cấp tài khoản demo và thêm đợt tiền điện. Dùng tài khoản MySQL có quyền tạo schema, bảng, thủ tục và trigger. [Cách nạp SQL bằng MySQL client](https://dev.mysql.com/doc/refman/8.4/en/batch-mode.html)

```text
mysql --host=127.0.0.1 --user=root --password --default-character-set=utf8mb4 --execute="SOURCE database/bluemoon-test.sql"
mysql --host=127.0.0.1 --user=root --password --default-character-set=utf8mb4 --database=bluemoon_test --execute="SOURCE database/seed-demo.sql"
```

Chạy lệnh thứ hai khi lệnh thứ nhất đã thành công. Mỗi bộ dữ liệu demo được nạp một lần vào schema mới. Để chạy lại từ số liệu ban đầu khi `bluemoon_test` đã có dữ liệu, dùng một MySQL thử nghiệm khác, hoặc đổi tên schema ở hai câu lệnh `CREATE DATABASE` và `USE` trong **bản sao** của tệp đầu. Sau đó dùng cùng tên mới trong tùy chọn `--database`, câu lệnh `GRANT` và URL JDBC bên dưới.

Để cấp riêng một tài khoản MySQL cho ứng dụng, mở `mysql --host=127.0.0.1 --user=root --password` và chạy. Thay giá trị trong `IDENTIFIED BY` bằng mật khẩu MySQL bạn chọn.

```sql
CREATE USER 'bluemoon_demo'@'127.0.0.1' IDENTIFIED BY 'MAT_KHAU_MYSQL_CUA_BAN';
GRANT SELECT, INSERT, UPDATE, DELETE ON bluemoon_test.* TO 'bluemoon_demo'@'127.0.0.1';
```

Nếu máy đã có tài khoản MySQL dùng cho BlueMoon, dùng tài khoản đó sau khi cấp các quyền trên.

## 3. Khởi động ứng dụng

**Terminal 1 · Backend.** Chạy từ thư mục gốc của repo. Maven Wrapper tải Maven ở lần chạy đầu. [Hướng dẫn Maven Wrapper](https://maven.apache.org/tools/mavenwrapper.html)

PowerShell

```powershell
cd backend
$env:SPRING_DATASOURCE_URL = 'jdbc:mysql://127.0.0.1:3306/bluemoon_test'
$env:SPRING_DATASOURCE_USERNAME = 'bluemoon_demo'
$env:SPRING_DATASOURCE_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Mật khẩu MySQL của bluemoon_demo' -AsSecureString)).Password
.\mvnw.cmd spring-boot:run
```

Bash trên macOS hoặc Linux

```bash
cd backend
export SPRING_DATASOURCE_URL='jdbc:mysql://127.0.0.1:3306/bluemoon_test'
export SPRING_DATASOURCE_USERNAME='bluemoon_demo'
read -rs -p 'Mật khẩu MySQL của bluemoon_demo: ' SPRING_DATASOURCE_PASSWORD
export SPRING_DATASOURCE_PASSWORD
sh ./mvnw spring-boot:run
```

Nếu đã có Maven, có thể thay dòng cuối bằng `mvn spring-boot:run`.

**Terminal 2 · Frontend.** Mở thêm terminal tại thư mục gốc.

```text
cd frontend
npm ci
npm run dev -- --strictPort
```

Mở [trang đăng nhập](http://localhost:5173/login). Vite chuyển tiếp `/api` sang backend trên cổng 8080. Nếu cổng 5173 hoặc 8080 đang bận, kiểm tra tiến trình đang dùng cổng trước khi khởi động.

## 4. Tài khoản và kịch bản trình bày

Các tài khoản này dành cho schema mẫu trên máy chạy demo. Mật khẩu ứng dụng tách riêng với mật khẩu MySQL.

| Vai trò | Tên đăng nhập | Mật khẩu demo |
| --- | --- | --- |
| Ban quản trị | `admin_demo` | `BlueMoonDemo2026!` |
| Cư dân căn A102 | `cudan_demo` | `BlueMoonResident2026!` |

### Xác nhận khoản nộp cư dân đã gửi

1. Đăng nhập Ban quản trị và chọn [đợt **Demo · Tiền điện tháng 12**](http://localhost:5173/admin/fee-campaigns?campaignId=7). Căn A102 có khoản **50.000 ₫** chờ xác nhận, mã giao dịch `BANK-DEMO-ELECTRIC-A102`.
2. Bấm **Đối chiếu**, rồi **Đã đối chiếu, xác nhận**.
3. Mở **Xem thống kê đợt này**. Tổng phải thu là **540.000 ₫**. Số đã thu tăng từ **260.000 ₫ lên 310.000 ₫**, số còn phải thu giảm từ **280.000 ₫ xuống 230.000 ₫**.

### Thử từ phía cư dân

1. Đăng nhập `cudan_demo`. Trong **Phí căn hộ**, chọn **Nộp phí** ở đợt **Tiền nước tháng 12**, nhập **40.000 ₫** và một mã giao dịch mẫu mới.
2. Đăng xuất, đăng nhập Ban quản trị rồi mở [đợt tiền nước](http://localhost:5173/admin/fee-campaigns?campaignId=6) để đối chiếu và xác nhận. Báo cáo sẽ hiển thị đã thu **40.000 ₫** và còn phải thu **55.000 ₫** trên tổng **95.000 ₫**.

### Trình bày thống kê đóng góp tự nguyện

Mở [Quỹ vì người nghèo tháng 12](http://localhost:5173/admin/contribution-reports?campaignId=1). Với dữ liệu mới nạp, tổng đã thu là **350.000 ₫**, từ **2 căn hộ** qua **3 lượt đóng**. Lọc riêng ngày **04/12/2026** cho kết quả **50.000 ₫**, **1 căn hộ**, **1 lượt đóng**. Các bước xác nhận làm thay đổi dữ liệu theo thời gian. Các con số trên là mốc để đối chiếu khi vừa nạp mẫu.

## 5. Nâng cấp database đã có

Chọn đúng schema hiện có và chạy lần lượt [migration cách tính phí](../database/migrations/001-fee-type-pricing-method.sql) và [migration số điện thoại duy nhất](../database/migrations/002-unique-user-phone.sql) trước khi khởi động phiên bản mới. Có thể dùng `--database=TÊN_SCHEMA --execute="SOURCE đường/dẫn/tệp.sql"` như bước nạp ở trên. Nếu migration số điện thoại báo trùng, đối chiếu các tài khoản trùng số trước khi chạy lại.

Để chạy kiểm tra sau khi cài, dùng `.\mvnw.cmd verify` trên PowerShell hoặc `sh ./mvnw verify` trên macOS và Linux trong thư mục `backend` với cùng cấu hình MySQL. Trong `frontend`, chạy `npm run lint` và `npm run build`.
