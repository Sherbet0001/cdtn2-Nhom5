# HƯỚNG DẪN TRIỂN KHAI VÀ CHẠY ỨNG DỤNG ĐỘC LẬP (BUỔI 9)
**Đề tài:** Nền tảng quản lý freelance / marketplace việc làm part-time cho sinh viên  
**Học phần:** Chuyên đề tốt nghiệp 2 – Khoa Công nghệ Thông tin, Trường Đại học Văn Lang  
**Sinh viên thực hiện:** Đoàn Xuân Tiến (MSSV: 2374802010493)  
**Nhánh Git:** `doanxuantien` | **Module phụ trách:** Tin tuyển dụng & Quản trị hệ thống  

---

## 1. THÔNG TIN HỆ THỐNG VÀ CÁC ĐƯỜNG DẪN TRUY CẬP
- **Trang chủ giao diện Web:** [http://localhost:8080](http://localhost:8080)
- **Tài liệu API Swagger UI:** [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
- **OpenAPI Schema JSON:** [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)

### Danh sách tài khoản demo mặc định (Tất cả mật khẩu thống nhất là `123`):
| Vai trò | Email đăng nhập | Mật khẩu | Quyền hạn và Chức năng kiểm thử |
| :--- | :--- | :---: | :--- |
| **Quản trị viên (ADMIN)** | `admin@freelance.vlu.edu.vn` | **`123`** | Quản trị tin tuyển dụng (FR-27), ẩn tin vi phạm (`HIDDEN`), khôi phục tin, xem thống kê hệ thống (FR-31). |
| **Sinh viên (STUDENT)** | `tien.sv@student.vlu.edu.vn` | **`123`** | Tìm kiếm tin tuyển dụng (FR-07..10), nộp hồ sơ ứng tuyển kèm CV & cover letter (FR-12), xem lịch sử ứng tuyển. |
| **Nhà tuyển dụng (EMPLOYER)** | `cafegocpho@gmail.com` | **`123`** | Đăng tin mới (FR-17), đổi trạng thái tin (`OPEN`, `FILLED`, `CLOSED`, `COMPLETED`), duyệt/từ chối ứng viên (FR-21). |

---

## 2. PHƯƠNG ÁN 1: CHẠY NHANH 1-CLICK TRÊN MÁY LOCAL (WINDOWS)

### Bước 1: Khởi động MySQL
- Mở **XAMPP Control Panel**, bấm nút **Start** tại mục **MySQL** (cổng 3306).
- Mở phpMyAdmin ([http://localhost/phpmyadmin](http://localhost/phpmyadmin)), kiểm tra đã có CSDL `freelance_db` (nếu chưa có, tạo CSDL tên `freelance_db` với bảng mã `utf8mb4_unicode_ci`).
- *(Tùy chọn)* Import file `src/main/resources/seed_data_buoi7.sql` nếu muốn nạp trước dữ liệu mẫu (Lưu ý: Hệ thống đã tích hợp `DataInitializer` tự động nạp tài khoản và danh mục khi khởi động).

### Bước 2: Chạy ứng dụng
- **Cách A (1-click script):** Nhấp đúp chuột vào file `run.bat` trong thư mục `cdtn2-Nhom5`.
- **Cách B (Chạy bằng IDE):** Mở project trong VS Code / IntelliJ / Eclipse, mở file `JobApplication.java` (`src/main/java/com/vlu/freelance/JobApplication.java`) và nhấn **Run / Debug**.
- **Cách C (Dòng lệnh Maven):** Mở PowerShell tại thư mục dự án và chạy:
  ```powershell
  mvn spring-boot:run
  ```

### Bước 3: Mở trình duyệt trải nghiệm
- Truy cập [http://localhost:8080](http://localhost:8080).
- Nhấp nút **Đăng nhập**, chọn 1 trong 3 nút **Đăng nhập ngay (1-Click)** (Admin, Sinh viên, NTD) để tự động đăng nhập với mật khẩu `123`.

---

## 3. PHƯƠNG ÁN 2: TRIỂN KHAI BẰNG DOCKER & DOCKER-COMPOSE (CHẠY ĐỘC LẬP TỰ ĐỘNG)
Phương án triển khai đóng gói hoàn chỉnh theo tiêu chuẩn Buổi 9, không phụ thuộc vào việc máy tính đã cài đặt Java hay MySQL cục bộ.

### Yêu cầu:
- Máy tính đã cài đặt **Docker Desktop** (đang bật).

### Các bước thực hiện:
1. Mở PowerShell hoặc Terminal tại thư mục `cdtn2-Nhom5`.
2. Khởi động toàn bộ cụm dịch vụ (MySQL 8.0 + Spring Boot Backend) bằng 1 câu lệnh:
   ```bash
   docker-compose up --build -d
   ```
3. Docker sẽ tự động:
   - Tải image MySQL 8.0 và cấu hình database `freelance_db`.
   - Nạp tự động dữ liệu khởi tạo `seed_data_buoi7.sql`.
   - Multi-stage build ứng dụng Spring Boot từ file `Dockerfile`.
   - Khởi chạy container trên cổng `8080`.
4. Xem log hoạt động:
   ```bash
   docker-compose logs -f backend
   ```
5. Khi muốn dừng hệ thống:
   ```bash
   docker-compose down
   ```

---

## 4. XỬ LÝ SỰ CỐ THƯỜNG GẶP (TROUBLESHOOTING)
- **Lỗi: "Email hoặc mật khẩu không chính xác":**
  1. Đảm bảo xóa trắng ô mật khẩu và nhập đúng `123` (Tránh để trình duyệt tự điền autofill mật khẩu cũ dài hơn).
  2. Bấm nút biểu tượng mắt 👁️ trong ô mật khẩu để kiểm tra đã hiển thị số `123`.
  3. Hoặc bấm trực tiếp vào nút màu tím **"🛡️ Quản trị viên (ADMIN) - Đăng nhập ngay"** trên modal để hệ thống tự động xử lý.
- **Lỗi cổng 8080 bị chiếm dụng:**
  - Kiểm tra tiến trình đang chạy port 8080: `netstat -ano | findstr :8080`
  - Đóng tiến trình chiếm cổng: `taskkill /PID <PID> /F`
- **Lỗi kết nối MySQL port 3306:**
  - Kiểm tra xem XAMPP MySQL đã bật (Start màu xanh) chưa.
