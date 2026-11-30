# Chạy và demo CDTN2 bằng VS Code

Mở thư mục repository `cdtn2-Nhom5` trong VS Code. Máy cần JDK 17 trở lên, Node.js 20 trở lên, Maven Wrapper và MySQL local cho chế độ MySQL. Kiểm tra Extension Pack for Java (`vscjava.vscode-java-pack`) và Spring Boot Extension Pack (`vmware.vscode-boot-dev-pack`) nếu dùng debug.

## Thiết lập một lần

Tại root repository, chạy lệnh tạo file cấu hình. Nếu file đã có, launcher giữ lại toàn bộ nội dung. Lệnh tạo JWT secret ngẫu nhiên một lần khi tạo file.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File backend/run-backend.ps1 -Initialize
```

Mở `backend/.env` trong VS Code. Nhập `DB_NAME` của database demo đã xác nhận, `DB_USERNAME` và `DB_PASSWORD` của tài khoản ứng dụng. Giữ `DB_HOST=127.0.0.1`, `DB_PORT=3306`, `SERVER_PORT=8081`, `JWT_EXPIRATION_SECONDS=7200`, `SPRING_JPA_HIBERNATE_DDL_AUTO=validate` và `SPRING_SQL_INIT_MODE=never` theo cấu hình mặc định. Với file cũ có `JWT_SECRET` trống, tự điền một chuỗi ngẫu nhiên riêng ít nhất 32 ký tự. Giữ lại secret hiện có để token đã cấp tiếp tục hợp lệ tới khi hết hạn. Khi cần Gemini, điền key và model trực tiếp trong file. Hai trường có thể để trống cho demo phần nghiệp vụ chính.

Dùng `KEY=value`, mỗi dòng một biến. Dòng trống và comment bắt đầu bằng `#` được bỏ qua. Dấu `=` và `#` trong giá trị được giữ nguyên. Dùng một cặp nháy đơn hoặc kép bao quanh nếu giá trị cần giữ khoảng trắng ở hai đầu. Launcher đọc giá trị theo nghĩa đen, kể cả ký tự `$` và dấu gạch chéo ngược. `backend/.env` và `backend/.env.h2` đều được Git ignore.

### Xác nhận database demo

Mở MySQL Client bằng tài khoản có quyền xem metadata. Dùng `--password` để nhập mật khẩu tại prompt. Nếu `mysql.exe` chưa có trong PATH, dùng đường dẫn đến thư mục `bin` của bản MySQL đã cài.

```powershell
mysql.exe --no-defaults --host=127.0.0.1 --port=3306 --user=YOUR_MYSQL_USER --password
```

Chạy truy vấn chỉ đọc này để tìm schema có đủ các bảng chính và cột cần cho bản hiện tại. Hibernate sẽ xác minh mapping chi tiết khi khởi động.

```sql
SELECT t.TABLE_SCHEMA AS candidate_schema
FROM information_schema.TABLES AS t
WHERE t.TABLE_TYPE = 'BASE TABLE'
  AND t.TABLE_NAME IN (
    'tbl_users', 'tbl_profiles', 'tbl_categories', 'tbl_locations', 'tbl_jobs',
    'tbl_applications', 'tbl_reviews', 'tbl_notifications', 'tbl_application_cvs'
  )
  AND EXISTS (
    SELECT 1 FROM information_schema.COLUMNS AS c
    WHERE c.TABLE_SCHEMA = t.TABLE_SCHEMA
      AND c.TABLE_NAME = 'tbl_jobs'
      AND c.COLUMN_NAME = 'status_before_hidden'
  )
GROUP BY t.TABLE_SCHEMA
HAVING COUNT(DISTINCT t.TABLE_NAME) = 9;
```

Xác nhận database dành riêng cho demo, chứa dữ liệu giả lập, rồi điền tên vào `DB_NAME`. Chỉ chọn schema diễn tập `cdtn2_rehearsal_20261128014202_c762eddc` khi nhóm xác nhận dùng schema đó cho demo. Nếu Hibernate báo thiếu bảng hoặc cột, dùng H2 trong lúc xác nhận lại database. Launcher MySQL dùng profile `release`, kết nối tới schema đã có và chạy Hibernate validate.

## Chạy hằng ngày và khi báo cáo

Mở **Tasks: Run Task**, chọn **CDTN2: Start All (MySQL)** và chờ terminal frontend in địa chỉ [http://127.0.0.1:5173](http://127.0.0.1:5173). VS Code mở hai terminal riêng. Terminal backend xác nhận Spring Boot đã khởi động đúng main class CDTN2 và API danh mục phản hồi trước khi terminal frontend bắt đầu. Nếu launcher yêu cầu cài lại dependencies, chạy `npm.cmd ci` trong `frontend` rồi chạy lại task.

Có thể chạy bằng hai terminal PowerShell ở root repository. Chờ `CDTN2 READY` ở terminal đầu, sau đó chạy lệnh thứ hai.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File backend/run-backend.ps1
powershell.exe -NoProfile -ExecutionPolicy Bypass -File frontend/run-frontend.ps1
```

Để dừng, dùng **Tasks: Terminate Task** cho backend và frontend, hoặc `Ctrl+C` trong từng terminal. Chạy lại task để khởi động lại. Khi backend báo cổng bận, xác định tiến trình bằng `netstat -ano`, rồi dừng task CDTN2 tương ứng hoặc đổi `SERVER_PORT` trong file env của profile. Launcher frontend đọc cùng cổng đó. Vite cố định cổng 5173, nên cần giải phóng cổng này trước khi chạy.

## Debug và H2 dự phòng

Dừng backend thường trước khi bấm **F5** với **CDTN2: Debug Backend (MySQL)** hoặc **CDTN2: Debug Backend (H2)**. VS Code chạy launcher trong thư mục `backend`, rồi attach vào JVM ở `127.0.0.1:5005`. Tất cả cấu hình môi trường vẫn do launcher nạp. Nếu cần UI, chạy task frontend hoặc chạy launcher frontend với cùng profile. Dừng debug sẽ ngắt debugger. Dùng **Tasks: Terminate Task** để dừng JVM nếu task debug vẫn đang chạy.

Nếu MySQL gặp sự cố, dừng các task đang chạy rồi chọn **CDTN2: Start All (H2)**. Với hai terminal, thêm `-Profile H2` vào cả hai lệnh. H2 tự tạo `backend/.env.h2` khi chạy lần đầu và nạp dữ liệu mẫu vào bộ nhớ. Các thay đổi dữ liệu mất khi dừng backend. Tài khoản mẫu nằm trong mục 2 của README. H2 dùng JWT secret riêng, nên đăng nhập lại sau khi đổi profile.

## Checklist trước buổi báo cáo

- [ ] Xác nhận MySQL service đang chạy, schema demo phù hợp và tài khoản ứng dụng đăng nhập được.
- [ ] Chạy **CDTN2: Run Backend Tests** và **CDTN2: Build Frontend**.
- [ ] Chạy **Start All (MySQL)**, mở trang chủ và danh sách việc làm. Kiểm tra tìm kiếm và bộ lọc.
- [ ] Trên database demo đã xác nhận, đăng nhập Student, Employer, Admin. Thử sửa hồ sơ, ứng tuyển với PDF giả lập, tải CV, xét duyệt, đổi trạng thái tuyển dụng và ẩn/khôi phục tin.
- [ ] Nếu Gemini trống, kiểm tra UI xử lý trạng thái AI không khả dụng. Chỉ thử Gemini thật sau khi được duyệt và dùng dữ liệu giả lập.
- [ ] Thử **Start All (H2)** và đăng nhập tài khoản mẫu. Chạy lại profile dự định dùng để báo cáo.
