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

## 4. Tài khoản demo

Các tài khoản này dành cho schema mẫu trên máy chạy demo. Mật khẩu ứng dụng tách riêng với mật khẩu MySQL.

| Vai trò | Tên đăng nhập | Mật khẩu demo |
| --- | --- | --- |
| Ban quản trị | `admin_demo` | `BlueMoonDemo2026!` |
| Cư dân căn A102 | `cudan_demo` | `BlueMoonResident2026!` |

## 5. Nâng cấp database đã có

Dừng backend rồi chạy lệnh sau trong PowerShell tại thư mục gốc của repo. Thay `bluemoon_test` bằng tên database đang dùng và nhập mật khẩu MySQL khi được hỏi.

```powershell
.\database\upgrade.ps1 -Database bluemoon_test
```

Script chạy các migration theo thứ tự. Dùng `-Port`, `-DatabaseHost` hoặc `-User` nếu kết nối khác mặc định. Nếu PowerShell chưa tìm thấy `mysql`, dùng `-MysqlPath` với đường dẫn đầy đủ đến `mysql.exe`. Nếu đã dùng `mysql_config_editor` để lưu mật khẩu, có thể thêm `-LoginPath` với tên cấu hình đã lưu. Khởi động backend sau khi script báo nâng cấp thành công.

Trên macOS hoặc Linux, chạy lần lượt [migration cách tính phí](../database/migrations/001-fee-type-pricing-method.sql), [migration số điện thoại duy nhất](../database/migrations/002-unique-user-phone.sql) và [migration lưu mã giao dịch của biên nhận đã hủy](../database/migrations/003-voided-payment-reference.sql) bằng `mysql --database=TÊN_SCHEMA --execute="SOURCE đường/dẫn/tệp.sql"`. Nếu migration số điện thoại báo trùng, đối chiếu các tài khoản trùng số trước khi chạy lại. Database mới tạo theo mục 2 đã có cấu trúc mới nhất.

Để chạy kiểm tra sau khi cài, dùng `.\mvnw.cmd verify` trên PowerShell hoặc `sh ./mvnw verify` trên macOS và Linux trong thư mục `backend` với cùng cấu hình MySQL. Trong `frontend`, chạy `npm run lint` và `npm run build`.
