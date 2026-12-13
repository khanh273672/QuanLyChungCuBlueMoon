# Cài mới và chạy demo BlueMoon v2

Cài BlueMoon v2 trực tiếp từ nhánh `main` bằng một schema MySQL mới. Hai tệp SQL ở mục 2 cung cấp cấu trúc v2, tài khoản và dữ liệu để chạy demo.

## 1. Chuẩn bị

- Cài Git, JDK 17, Node.js từ 22.12 đi kèm npm và MySQL 8.4 đi kèm chương trình `mysql`. Kiểm tra bằng `git --version`, `java -version`, `node --version`, `npm --version` và `mysql --version`. [Yêu cầu Node.js của Vite](https://vite.dev/guide/)
- Khởi động MySQL trên máy. Hướng dẫn dùng địa chỉ `127.0.0.1` và cổng mặc định `3306`. Nếu MySQL dùng cổng khác, thêm tùy chọn `--port` vào các lệnh `mysql` và đổi cổng trong `SPRING_DATASOURCE_URL`.
- Tải repo và chạy các lệnh nạp dữ liệu từ thư mục gốc.

```text
git clone --branch main https://github.com/khanh273672/QuanLyChungCuBlueMoon.git
cd QuanLyChungCuBlueMoon
```

## 2. Khởi tạo dữ liệu demo

Nạp hai tệp theo thứ tự dưới đây. `database/bluemoon-test.sql` tạo schema `bluemoon_test` với đầy đủ cấu trúc v2 và dữ liệu nền. `database/seed-demo.sql` cấp tài khoản demo và thêm đợt tiền điện tháng 12. Dùng tài khoản MySQL có quyền tạo schema, bảng, thủ tục và trigger. [Cách nạp SQL bằng MySQL client](https://dev.mysql.com/doc/refman/8.4/en/batch-mode.html)

```text
mysql --host=127.0.0.1 --user=root --password --default-character-set=utf8mb4 --execute="SOURCE database/bluemoon-test.sql"
mysql --host=127.0.0.1 --user=root --password --default-character-set=utf8mb4 --database=bluemoon_test --execute="SOURCE database/seed-demo.sql"
```

Bộ dữ liệu mở rộng bổ sung 18 căn hộ từ B201 đến B504, 18 cư dân, 12 xe, 6 đợt thu và 31 biên nhận.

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

**Terminal 2 · Frontend.** Mở thêm terminal tại thư mục gốc để chạy bản dựng dùng cho demo trên máy.

```text
cd frontend
npm ci
npm run build
npm run preview -- --port 5173 --strictPort
```

Đợi backend báo `Started BackendApplication`, sau đó mở trang đăng nhập. Frontend chuyển tiếp `/api` sang backend trên cổng 8080. Nếu cổng 5173 hoặc 8080 đang bận, kiểm tra ứng dụng nào đang dùng cổng trước khi chạy lại. Nếu PowerShell chặn `npm.ps1`, dùng `npm.cmd` thay cho `npm`. [Trang đăng nhập](http://localhost:5173/login) · [Cách chạy bản dựng Vite trên máy](https://vite.dev/guide/static-deploy#testing-the-app-locally)

Khi phát triển giao diện, có thể chạy `npm run dev -- --strictPort`. Nếu hiện hộp thoại **Authorize Vite DevTools**, dùng lại các lệnh `npm run build` và `npm run preview` ở trên để demo.

## 4. Tài khoản demo

Các tài khoản này dành cho schema mẫu trên máy chạy demo. Mật khẩu ứng dụng tách riêng với mật khẩu MySQL.

| Vai trò | Tên đăng nhập | Mật khẩu demo |
| --- | --- | --- |
| Ban quản trị | `admin_demo` | `BlueMoonDemo2026!` |
| Cư dân căn A102 | `cudan_demo` | `BlueMoonResident2026!` |
| Cư dân căn B205 | `cudan_b205` | `BlueMoonResident2026!` |

## 5. Kiểm tra sau khi cài

Để chạy kiểm tra sau khi cài, dùng `.\mvnw.cmd verify` trên PowerShell hoặc `sh ./mvnw verify` trên macOS và Linux trong thư mục `backend` với cùng cấu hình MySQL. Trong `frontend`, chạy `npm run lint` và `npm run build`.

## 6. Lập phí theo tháng

1. Với phí gửi xe, đăng ký xe máy hoặc ô tô và căn hộ tại **Xe đăng ký**. Chọn **Lập phí theo tháng**, loại phí gửi xe và kỳ thu. Hệ thống tính trọn tháng cho xe đang gửi vào ngày đầu kỳ và bỏ qua xe đã có phí trong kỳ đó. Ngày cuối gửi xe vẫn tính là ngày gửi.
2. Với điện, nước hoặc Internet, chọn loại phí, nhập kỳ, nhà cung cấp và từng dòng hóa đơn gồm căn hộ, mã hóa đơn và số tiền. Có thể nhập nhiều hóa đơn cho cùng một căn. Mã hóa đơn phải duy nhất theo nhà cung cấp, loại dịch vụ và kỳ.
3. Chọn **Xem trước**, đối chiếu từng dòng và tổng tiền, rồi **Tạo đợt thu**. Mở đợt để kiểm tra chi tiết, ghi nhận và xác nhận biên nhận, sau đó xem **Thống kê phí bắt buộc**.

Cư dân thấy chi tiết các xe hoặc hóa đơn thuộc căn hộ đã liên kết. Thay đổi ngày cuối gửi xe chỉ ảnh hưởng việc lập phí sau đó. Số tiền của đợt đã tạo được lưu theo đơn giá hoặc hóa đơn tại lúc lập đợt.

## 7. Sử dụng BlueMoon

- **Ban quản trị.** Vào **Căn hộ**, **Cư dân** và **Liên kết cư dân** để quản lý hồ sơ và gán tài khoản vào đúng căn. Dùng **Loại phí** và **Đợt thu và thu phí** để tạo đợt thu, ghi nhận, xác nhận hoặc đóng đợt. Dùng **Thống kê đóng góp** cho các khoản tự nguyện và **Thống kê phí bắt buộc** để xem số phải thu, đã thu, còn phải thu theo đợt.
- **Cư dân.** Đăng nhập và chọn **Phí căn hộ** để xem khoản phải nộp và các biên nhận. Chọn **Nộp phí**, nhập số tiền đã chuyển và mã giao dịch, rồi chọn **Gửi để xác nhận**. Sau khi Ban quản trị xác nhận, mở lại **Phí căn hộ** để xem số còn phải nộp đã cập nhật.
- **Phí theo tháng.** Dùng **Xe đăng ký** để quản lý xe theo căn và **Lập phí theo tháng** để tạo phí gửi xe hay nhập hóa đơn điện, nước, Internet. [Các bước lập phí theo tháng](#6-lập-phí-theo-tháng)

Để thử ngay trên dữ liệu mới nạp, Ban quản trị mở đợt **Demo · Tiền điện tháng 12**. Căn A102 có biên nhận `DEMO-ELECTRIC-A102-02` trị giá **50.000 ₫** đang chờ đối chiếu. Chọn **Đối chiếu**, rồi chọn **Đã đối chiếu, xác nhận**. Sau khi xác nhận, **Thống kê phí bắt buộc** của đợt sẽ tăng số **Đã thu** từ **260.000 ₫** lên **310.000 ₫** và giảm **Còn phải thu** từ **280.000 ₫** xuống **230.000 ₫**. Dùng hai hồ sơ trình duyệt riêng nếu muốn mở hai tài khoản cùng lúc.

Tài khoản `cudan_b205` có khoản tiền điện **247.000 ₫** trong đợt **Demo mở rộng · Tiền điện tháng 12** để thử luồng cư dân nộp phí. Chọn kỳ **01/2027** nếu muốn lập thử một đợt phí gửi xe mới với danh sách xe mẫu.

## Nâng cấp database đã có

Dùng phần này khi cần giữ dữ liệu trên một schema BlueMoon cũ. Sao lưu schema trước khi nâng cấp. Nếu schema chưa có đầy đủ các thay đổi trước v2, chạy lần lượt những migration còn thiếu trong [001](../database/migrations/001-fee-type-pricing-method.sql), [002](../database/migrations/002-unique-user-phone.sql) và [003](../database/migrations/003-voided-payment-reference.sql). Nếu migration 002 báo trùng số điện thoại, đối chiếu các tài khoản trùng số trước khi chạy lại.

Khi schema đã đủ các thay đổi đến 003, chạy [migration 004](../database/migrations/004-monthly-billing.sql) để có cấu trúc lập phí theo tháng trước khi khởi động backend v2. Chạy từ thư mục gốc của repo và thay `TEN_SCHEMA` bằng tên schema cần nâng cấp.

```text
mysql --host=127.0.0.1 --user=root --password --default-character-set=utf8mb4 --database=TEN_SCHEMA --execute="SOURCE database/migrations/004-monthly-billing.sql"
```

Chạy [migration 005](../database/migrations/005-unique-resident-cccd.sql) để mỗi CCCD chỉ thuộc một hồ sơ cư dân. Nếu MySQL báo trùng, dùng truy vấn dưới đây trong schema cần nâng cấp để đối chiếu các hồ sơ với CCCD thực tế trước khi chạy lại.

`sql
SELECT cccd, COUNT(*) AS so_ho_so
FROM residents
GROUP BY cccd
HAVING COUNT(*) > 1;
`

`text
mysql --host=127.0.0.1 --user=root --password --default-character-set=utf8mb4 --database=TEN_SCHEMA --execute="SOURCE database/migrations/005-unique-resident-cccd.sql"
`
