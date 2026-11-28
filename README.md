# Nền tảng Quản lý Freelance / Marketplace Việc làm Part-time cho Sinh viên (VLU)

**Học phần:** Chuyên đề tốt nghiệp 2 – Khoa Công nghệ Thông tin, Trường Đại học Văn Lang  
**Nhóm thực hiện:** Nhóm 5 (`cdtn2-Nhom5`)  
**Nhánh phát triển:** `doanxuantien` (Đoàn Xuân Tiến – MSSV: `2374802010493`)  

---

## 1. Các phân hệ đã hoàn thiện
- **Xác thực & Phân quyền (JWT):** `AuthController`, `AuthService`, `SecurityConfig` (FR-01 đến FR-04).
- **Tin tuyển dụng:** `JobController`, `JobService`, `JobRepository` — Tìm kiếm `FULLTEXT` + `LIKE` fallback, lọc đa tiêu chí, quản lý trạng thái tin (FR-07 đến FR-10, FR-17, FR-18, FR-23).
- **Ứng tuyển & Xét duyệt:** `ApplicationController`, `ApplicationService` — Nộp hồ sơ, kiểm tra trùng lặp, duyệt/từ chối và tự động giới hạn theo `slots` (FR-12 đến FR-14, FR-19, FR-21, FR-22).
- **Quản trị viên (Admin):** `AdminController`, `AdminService` — Kiểm duyệt, ẩn/khôi phục tin (`HIDDEN`), thống kê hệ thống (FR-27, FR-31).
- **Tự động khởi tạo dữ liệu mẫu:** `DataInitializer` tự động tạo các tài khoản mẫu và danh mục ngành nghề/địa điểm ngay khi khởi chạy.

---

## 2. Tài khoản Demo mặc định (Mật khẩu: `123`)
| Vai trò | Email | Mật khẩu |
| :--- | :--- | :---: |
| **Quản trị viên (ADMIN)** | `admin@freelance.vlu.edu.vn` | `123` |
| **Sinh viên (STUDENT)** | `tien.sv@student.vlu.edu.vn` | `123` |
| **Nhà tuyển dụng (EMPLOYER)** | `cafegocpho@gmail.com` | `123` |

---

## 3. Hướng dẫn chạy dự án

### Cách 1: Chạy trực tiếp trên IDE (VS Code / IntelliJ / Eclipse)
1. Bật **MySQL** (port `3306`, ví dụ qua XAMPP Control Panel) và tạo database `freelance_db` (nếu chưa có).
2. Mở đúng thư mục **`cdtn2-Nhom5`** trong IDE.
3. Chạy file `src/main/java/com/vlu/freelance/JobApplication.java`.
4. Truy cập Web UI: `http://localhost:8080` | Swagger UI: `http://localhost:8080/swagger-ui.html`.

### Cách 2: Chạy bằng Maven / Script 1-Click
```bash
mvn spring-boot:run
```
Hoặc trên Windows nhấp đúp `run.bat`.

### Cách 3: Chạy độc lập bằng Docker Compose (Không cần cài Java/MySQL)
```bash
docker-compose up --build -d
```
