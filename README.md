# Nền tảng quản lý Freelance / Marketplace việc làm Part-time cho Sinh viên

- **Môn học**: Chuyên đề tốt nghiệp 2 (Track Công nghệ phần mềm - SE)
- **Giảng viên hướng dẫn**: ThS. Hà Đồng Hưng
- **Nhóm thực hiện (Nhóm 5)**:
  - **Bùi Đăng Khoa** (`2374802013428`) — Backend 1 (Spring Security, JWT, Auth, Profile, Review, Notification)
  - **Đoàn Xuân Tiến** (`2374802010493`) — Backend 2 (Database, Jobs, Applications, Full-text Search, Admin)
  - **Viên Thành Đạt** (`2374802010107`) — Frontend (ReactJS 18, Tailwind CSS 3.4, Axios Client, Admin Dashboard & UI 3 trạng thái)

---

## 1. Kiến trúc & Cấu trúc thư mục dự án (Sprint 1 – Sprint 5)

```text
cdtn2-Nhom5/
├── backend/                  # Spring Boot 3.4 (Java 17) + Spring Security 6 + JPA + MySQL 8.0
│   ├── Dockerfile            # Multi-stage build (Maven JDK 17 -> Eclipse Temurin JRE 17)
│   ├── src/main/java/com/marketplace/
│   │   ├── controllers/      # AuthController, ProfileController, CatalogController, JobController, ApplicationController, ReviewController, NotificationController, AdminController
│   │   ├── services/         # AuthService, ProfileService, CatalogService, JobService, ApplicationService, ReviewService, NotificationService, AdminService
│   │   ├── repositories/     # 8 Spring Data JPA Repositories tương ứng 8 bảng
│   │   ├── entities/         # User, Profile, Category, Location, Job, JobApplication, Review, Notification + Enums
│   │   ├── dtos/             # ApiResponse, PageResponse, Request/Response DTOs
│   │   ├── security/         # SecurityConfig, JwtAuthenticationFilter, JwtProvider, UserPrincipal
│   │   └── exceptions/       # AppException, GlobalExceptionHandler (@RestControllerAdvice)
│   └── src/main/resources/
│       ├── schema.sql        # Chuẩn hóa 8 bảng MySQL 8.0 (InnoDB, utf8mb4, ON DELETE RESTRICT, FULLTEXT)
│       ├── data.sql          # Dữ liệu mẫu: 8 ngành nghề, 10 địa điểm, 6 tài khoản, 4 việc làm, 1 đơn ứng tuyển
│       └── application.properties
├── frontend/                 # ReactJS 18 (Vite) + React Router v6 + Tailwind CSS 3.4 + Lucide Icons + Axios 1.6
│   ├── Dockerfile            # Multi-stage build (Node 20 -> Nginx 1.27 Alpine)
│   ├── nginx.conf            # Cấu hình SPA fallback và reverse-proxy /api/v1 sang backend
│   └── src/
│       ├── services/         # axiosClient.js, authService.js, profileService.js, jobService.js, reviewService.js, notificationService.js, adminService.js
│       ├── contexts/         # AuthContext.jsx
│       ├── components/       # Navbar.jsx, NotificationBell.jsx (polling 30s), JobCard.jsx, FilterBar.jsx, ReviewModal.jsx
│       └── pages/            # RegisterPage.jsx, LoginPage.jsx, ProfilePage.jsx, JobListPage.jsx, JobDetailPage.jsx, JobFormPage.jsx, EmployerJobsPage.jsx, JobApplicantsPage.jsx, MyApplicationsPage.jsx, AdminDashboardPage.jsx
├── database/                 # schema.sql + seed.sql (8 bảng chuẩn MySQL 8.0)
├── docs/                     # Tài liệu thiết kế, Postman Collection (Sprint 2 -> 5), Benchmark NFR-01
└── docker-compose.yml        # Đóng gói 3 dịch vụ: mysql (8.0), backend (8080), frontend (5173 -> 80)
```

---

## 2. Tài khoản Demo kèm Dữ liệu mẫu (`database/seed.sql` & `backend/src/main/resources/data.sql`)

Tất cả tài khoản mẫu đều được băm mật khẩu bằng **BCrypt** với mật khẩu chung là: **`Abc@12345`**

| Vai trò (Role) | Email đăng nhập | Họ và tên / Đơn vị | Mật khẩu | Ghi chú dữ liệu mẫu |
| :--- | :--- | :--- | :--- | :--- |
| **STUDENT (Demo chính)** | `sv1@vanlanguni.vn` | Lê Hoàng Nam | `Abc@12345` | Đã có CV đầy đủ và 1 đơn ứng tuyển `PENDING` vào Tin #1 |
| **STUDENT** | `sv2@vanlanguni.vn` | Phạm Minh Châu | `Abc@12345` | Đã có CV đầy đủ, sẵn sàng ứng tuyển mới |
| **STUDENT** | `sv3@vanlanguni.vn` | Võ Quốc Bảo | `Abc@12345` | Đã có CV đầy đủ, sẵn sàng kiểm thử khóa/mở khóa tài khoản |
| **EMPLOYER (Demo chính)** | `hr@cafegocpho.vn` | Nguyễn Minh Hoàng (Cafe Góc Phố) | `Abc@12345` | Sở hữu Tin #1 (`slots=2`) và Tin #3 (`slots=1`) |
| **EMPLOYER** | `tuyendung@eduviet.vn` | Trần Thu Hà (Trung tâm EduViet) | `Abc@12345` | Sở hữu Tin #2 (`slots=3`) và Tin #4 (`slots=2`) |
| **ADMIN (Demo chính)** | `admin@vlu.edu.vn` | Quản trị viên Hệ thống | `Abc@12345` | Toàn quyền truy cập `/admin` (`FR-25` → `FR-31`) |

---

## 3. Hướng dẫn cài đặt và khởi chạy

Chọn **Docker Compose** để trình diễn cho giảng viên, **H2** để phát triển nhanh, hoặc **MySQL local** để kiểm tra với MySQL. Cả ba đường chạy đều có thể dùng mà không cần cấu hình IntelliJ cá nhân hoặc Gemini API key.

### A. Quick Start — Docker Compose

Yêu cầu Docker Desktop chạy Linux containers, Docker Compose v2 và Git. Trong PowerShell:

```powershell
git clone --branch buidangkhoa https://github.com/Sherbet0001/cdtn2-Nhom5.git
Set-Location cdtn2-Nhom5
Copy-Item .env.example .env
$jwtBytes = New-Object byte[] 32
$jwtRng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
try { $jwtRng.GetBytes($jwtBytes) } finally { $jwtRng.Dispose() }
$jwtSecret = [Convert]::ToBase64String($jwtBytes)
(Get-Content -LiteralPath .env) -replace '^JWT_SECRET=$', "JWT_SECRET=$jwtSecret" |
    Set-Content -LiteralPath .env -Encoding ascii
Remove-Variable jwtSecret, jwtBytes, jwtRng
```

Mở `.env` trong trình soạn thảo. Đặt hai mật khẩu riêng cho `MYSQL_ROOT_PASSWORD` và `DB_PASSWORD`. Giữ `DB_USERNAME=cdtn2` hoặc chọn tên tài khoản ứng dụng khác ngoài `root`. MySQL tạo tài khoản này với `DB_PASSWORD` và quyền trên `DB_NAME` khi khởi tạo volume mới. Để trống Gemini nếu chỉ trình diễn chức năng thông thường. Giữ `.env` ngoài Git.

```powershell
docker compose -p cdtn2-demo config --quiet
docker compose -p cdtn2-demo up -d --build --wait
docker compose -p cdtn2-demo ps
```

Mở **http://127.0.0.1:5173**, chọn **Đăng nhập** và dùng tài khoản Student, Employer hoặc Admin ở [mục tài khoản demo](#2-tài-khoản-demo-kèm-dữ-liệu-mẫu-databaseseedsql--backendsrcmainresourcesdatasql). Sau khi đăng nhập Student, mở **Tìm việc làm** để xem dữ liệu mẫu. Nếu cổng `5173` bận, đặt `COMPOSE_FRONTEND_PORT` trong `.env` sang cổng trống và mở URL tương ứng. Chỉ frontend lắng nghe trên loopback của máy. Nginx chuyển tiếp `/api/v1` đến `backend:8080`, còn backend kết nối `mysql:3306` trên mạng Compose.

MySQL nạp `database/schema.sql` rồi `database/seed.sql` khi volume còn mới. Backend đợi MySQL kiểm tra được schema, khởi động với Hibernate `validate` và tắt SQL init. Frontend đợi backend trả thành công từ API danh mục. Nếu `cdtn2-demo` đã có volume, đổi **tên project** nếu muốn tạo một bản demo riêng. Thay mật khẩu hoặc username trong `.env` không provision lại tài khoản trên volume cũ. Dùng mục C để xử lý database hiện có.

Dừng bằng `docker compose -p cdtn2-demo stop`. Lần sau chạy lại lệnh `up` với cùng tên project để dùng lại dữ liệu. Tránh `down -v` vì tùy chọn đó xóa volume.

### B. Local Development — H2

Trên Windows, xem [Hướng dẫn chạy và demo bằng VS Code](docs/VSCODE_LOCAL_DEMO.md) để dùng launcher PowerShell, VS Code Tasks và Java Debugger với MySQL hoặc H2.

Yêu cầu Java 17 và Node.js 20. Từ root repository, mở PowerShell chạy backend:

```powershell
$jwtBytes = New-Object byte[] 32
$jwtRng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
try { $jwtRng.GetBytes($jwtBytes) } finally { $jwtRng.Dispose() }
$env:JWT_SECRET = [Convert]::ToBase64String($jwtBytes)
$env:SERVER_PORT = '8081'
$env:GEMINI_API_KEY = ''
$env:GEMINI_MODEL = ''
Set-Location backend
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=h2"
```

Mở PowerShell thứ hai ở root repository:

```powershell
Set-Location frontend
npm.cmd ci
npm.cmd run dev -- --host 127.0.0.1
```

Mở URL Vite in ra và đăng nhập bằng tài khoản demo ở mục 2. Để `VITE_API_BASE_URL` ở mặc định `/api/v1`. Nếu cổng backend `8081` bận, chọn cổng trống, ví dụ `8082`, trong `SERVER_PORT`. Ở terminal frontend, đặt `$env:CDTN2_BACKEND_URL = 'http://127.0.0.1:8082'` trước khi chạy lại Vite. Nếu cổng frontend bận, dùng URL mà Vite in ra hoặc chỉ định cổng bằng `--port`.

Có thể dùng IntelliJ để chạy `ParttimeMarketplaceApplication` với active profile `h2` và cùng các biến trong **Run → Edit Configurations → Environment variables**. Spring Boot không tự nạp `backend/.env`. File `backend/.env.example` là danh sách tham chiếu. Các biến đặt trong terminal chỉ truyền cho tiến trình con chạy từ terminal đó.

H2 chạy trong bộ nhớ và dựng lại dữ liệu demo khi backend khởi động lại. Dùng H2 để phát triển nhanh. Dùng MySQL và các suite tích hợp MySQL riêng để kiểm tra migration và hành vi MySQL.

### C. Local Development — MySQL

Trong MySQL Workbench, kết nối tới instance local, tạo một schema riêng, ví dụ `cdtn2_local`, và cấp cho tài khoản ứng dụng quyền trên schema đó. Xác nhận schema đang chọn bằng `SELECT DATABASE();` trước khi chạy script.

- **Schema mới.** Chạy [database/schema.sql](database/schema.sql) trong schema đã chọn. File này có cả cột `status_before_hidden` và bảng `tbl_application_cvs`. Chạy thêm [database/seed.sql](database/seed.sql) nếu muốn tài khoản và dữ liệu demo. Với schema mới đã dùng file hiện hành, bỏ qua hai migration bổ sung.
- **Schema cũ.** Sao lưu toàn bộ schema và dữ liệu bằng `mysqldump`, kiểm tra khả năng restore trên schema thử riêng và tạm dừng các thao tác ghi. Kiểm tra metadata rồi áp dụng theo thứ tự [001](database/migrations/001_add_job_status_before_hidden.sql) nếu thiếu cột, [002](database/migrations/002_add_application_cvs.sql) nếu thiếu bảng. Nếu đối tượng đã tồn tại, đối chiếu định nghĩa trước khi bỏ qua. Giữ `status_before_hidden=NULL` cho các tin cũ chưa có bằng chứng về trạng thái trước khi ẩn. Xem [checklist](docs/RELEASE_CHECKLIST.md) và [ERD](docs/ERD.md).

Trong PowerShell chạy backend, sinh `$env:JWT_SECRET` bằng lệnh ở mục B, rồi cấu hình kết nối. Ví dụ nhập mật khẩu riêng tại prompt:

```powershell
$env:SERVER_PORT = '8081'
$env:DB_HOST = '127.0.0.1'
$env:DB_PORT = '3306'
$env:DB_NAME = 'cdtn2_local'
$env:DB_USERNAME = 'cdtn2'
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Mật khẩu MySQL' -AsSecureString)).Password
$env:SPRING_JPA_HIBERNATE_DDL_AUTO = 'validate'
$env:SPRING_SQL_INIT_MODE = 'never'
Set-Location backend
.\mvnw.cmd spring-boot:run
```

Chạy frontend như mục B. Nếu chọn profile `release`, đặt `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` và `JWT_SECRET`, rồi truyền `"-Dspring-boot.run.profiles=release"` cho Maven Wrapper. Profile này mặc định dùng `validate`, tắt SQL init và SQL log.

**Admin đầu tiên cho release không seed.** Chạy [Initialize-ReleaseFoundation.ps1](database/Initialize-ReleaseFoundation.ps1) sau khi tạo schema bằng tài khoản đã được cấp quyền nạp dữ liệu nền. Chuẩn bị BCrypt hash của mật khẩu Admin bằng công cụ local như `htpasswd -nBC 12 cdtn2_admin`, nhập mật khẩu tại prompt và lấy phần hash sau dấu hai chấm. Cung cấp hash tại prompt của script. Ví dụ dùng MySQL login path đã thiết lập cục bộ:

```powershell
.\database\Initialize-ReleaseFoundation.ps1 -Database cdtn2_local -HostName 127.0.0.1 -Port 3306 `
    -User cdtn2 -AdminEmail '<email-admin>' -LoginPath '<login-path>'
```

Script tạo Admin đầu tiên khi chưa có Admin và nạp danh mục, địa điểm. Dùng mật khẩu đã chọn để đăng nhập. Với database đã nạp seed demo, dùng tài khoản ở mục 2.

### Gemini tùy chọn và xử lý lỗi

- **Bật Gemini.** Đặt `GEMINI_API_KEY` và `GEMINI_MODEL` trên backend rồi khởi động lại. Với Compose, cập nhật `.env` và chạy lại `docker compose -p cdtn2-demo up -d`. Với PowerShell hoặc IntelliJ, đặt trong môi trường của backend. Khi thiếu key, yêu cầu AI hợp lệ trả `503 AI_UNAVAILABLE`. Đăng nhập, tìm việc và ứng tuyển vẫn dùng được.
- **Thiếu `JWT_SECRET`.** Sinh khóa riêng tối thiểu 32 ký tự và cấp cho đúng tiến trình. Giữ cùng giá trị qua các lần khởi động nếu muốn token đã cấp tiếp tục hợp lệ. `JWT_EXPIRATION_SECONDS` mặc định là 7200, tính bằng giây.
- **MySQL báo `Access denied`.** Kiểm tra đúng schema, tài khoản và mật khẩu của instance đích. Với Compose, các giá trị cấp khi tạo volume lần đầu phải khớp với tài khoản hiện có. Với database đang sử dụng, kiểm tra quyền hoặc cập nhật tài khoản theo quy trình quản trị.
- **Cổng bị chiếm hoặc Vite gọi nhầm backend.** Với Compose, đổi `COMPOSE_FRONTEND_PORT`. Với local, ghép đúng `SERVER_PORT` và `CDTN2_BACKEND_URL`. Kiểm tra biến trong PowerShell đang chạy tiến trình và khởi động lại dịch vụ vừa đổi cấu hình.
- **Hibernate báo thiếu cột hoặc bảng.** Xác nhận datasource trỏ đúng schema. Đối chiếu hai migration ở mục C trước khi thay đổi schema. Giữ `validate` và SQL init `never` cho MySQL đã khởi tạo.
- **Chạy test tự động.** Từ `backend`, chạy `.\mvnw.cmd test '-Dtest=*,!MySqlConfigurationIntegrationTests,!MySqlReleaseVerificationTests'`. Từ `frontend`, chạy `npm.cmd run build`. Chỉ bật suite MySQL trên schema kiểm thử độc lập.


---

## 4. Tài liệu Postman Collection
- `docs/postman-sprint5-admin-full.json`: Collection tổng hợp toàn bộ API từ Sprint 1 đến Sprint 5 (Auth, Profile, Jobs, Applications, Reviews, Notifications, Admin Users/Jobs/Catalogs/Reviews/Stats).
- `docs/postman-sprint2-auth-profile.json`: Collection chi tiết Sprint 2.
- `docs/postman-sprint3-jobs-applications.json`: Collection chi tiết Sprint 3.

---

## 5. Danh sách Hạn chế kỹ thuật đã biết (Known Limitations)

1. **Lưu trữ JWT trong `localStorage`**:
   - Hiện tại Frontend lưu `accessToken` trong `localStorage` (`vlu_parttime_token`) để gắn vào header `Authorization: Bearer <JWT>` qua Axios Interceptor. Cách tiếp cận này đơn giản cho kiến trúc SPA stateless nhưng có rủi ro nếu ứng dụng bị tấn công XSS. Hướng nâng cấp trong tương lai là chuyển sang `HttpOnly, Secure, SameSite=Strict Cookie` kết hợp CSRF token.
2. **Tìm kiếm toàn văn (`MySQL FULLTEXT`) với từ tiếng Việt ngắn**:
   - InnoDB FULLTEXT mặc định của MySQL 8.0 có cấu hình `innodb_ft_min_token_size = 3`, dẫn đến các từ tiếng Việt đơn âm tiết dưới 3 ký tự (như `"ca"`, `"in"`, `"vẽ"`) không được lập chỉ mục trong chế độ `NATURAL LANGUAGE MODE`. Hệ thống đã giảm thiểu bằng cơ chế tự động fallback sang `JPA Specification LIKE` khi từ khóa ngắn `< 3` ký tự hoặc khi chạy trên H2; hướng tối ưu triệt để trên MySQL sản xuất là bật `WITH PARSER ngram` (`ngram_token_size = 2`).
3. **Kênh thông báo chỉ hoạt động nội bộ (In-App Polling)**:
   - Hệ thống thông báo (`tbl_notifications` + chuông thông báo polling mỗi 30 giây trên thanh điều hướng) chỉ gửi thông báo bên trong ứng dụng Web, **chưa tích hợp dịch vụ gửi Email (SMTP/SendGrid) hoặc WebSocket/Push Notification thời gian thực**.
4. **Hồ sơ CV dạng văn bản (`cv_content` TEXT)**:
   - Để giữ kiến trúc gọn nhẹ trong phạm vi môn học, CV của sinh viên được lưu trực tiếp dưới dạng văn bản có cấu trúc trong cột `cv_content` thay vì tải tệp PDF/DOCX lên dịch vụ lưu trữ đám mây (S3/Cloudinary).
