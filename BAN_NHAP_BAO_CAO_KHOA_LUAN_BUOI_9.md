# BÁO CÁO CHUYÊN ĐỀ TỐT NGHIỆP 2 / KHÓA LUẬN TỐT NGHIỆP
## HỌC VIỆN / TRƯỜNG ĐẠI HỌC VĂN LANG - KHOA CÔNG NGHỆ THÔNG TIN
---
### ĐỀ TÀI: NỀN TẢNG QUẢN LÝ FREELANCE / MARKETPLACE VIỆC LÀM PART-TIME CHO SINH VIÊN
**Giảng viên hướng dẫn:** ThS. [Họ tên Giảng viên]  
**Sinh viên thực hiện:** Đoàn Xuân Tiến  
**Mã số sinh viên:** 2374802010493  
**Lớp:** [Lớp chuyên ngành CNPM]  
**Nhánh Git:** `doanxuantien` | **Module phụ trách chính:** Module Tin Tuyển Dụng & Module Quản Trị Hệ Thống  
*Thời gian thực hiện: Buổi 9 - Triển khai sản phẩm và Viết báo cáo*

---

## MỤC LỤC TỔNG QUAN (8 NỘI DUNG CHUẨN ĐH VĂN LANG)
- **Chương 1: Mở đầu** (Lý do chọn đề tài, Mục tiêu, Phạm vi và Ý nghĩa thực tiễn)
- **Chương 2: Cơ sở lý thuyết và Công nghệ áp dụng** (Spring Boot, MySQL InnoDB, JPA/Hibernate, JWT, Tailwind CSS, Docker)
- **Chương 3: Khảo sát hiện trạng và Đặc tả yêu cầu** (Phân tích 31 Yêu cầu chức năng FR & Phi chức năng NFR)
- **Chương 4: Thiết kế hệ thống** (Kiến trúc phân tầng 3-Tier, Sơ đồ CSDL ERD, Sơ đồ tuần tự Sequence Diagram)
- **Chương 5: Xây dựng và Cài đặt hệ thống** (Chi tiết triển khai Module Tin tuyển dụng, Module Ứng tuyển, Module Quản trị)
- **Chương 6: Kiểm thử và Đánh giá chất lượng** (Chiến lược kiểm thử JUnit 5, Mockito, MockMvc và Độ phủ Coverage)
- **Chương 7: Đóng gói và Triển khai hệ thống** (Quy trình đóng gói Docker multi-stage build, docker-compose, script 1-click)
- **Chương 8: Kết luận và Hướng phát triển** (Tổng kết kết quả đạt được, Bài học kinh nghiệm và Kế hoạch mở rộng)

---

## CHƯƠNG 1: MỞ ĐẦU

### 1.1. Lý do chọn đề tài
Trong thời đại chuyển đổi số và xu hướng gig-economy, nhu cầu tìm kiếm việc làm thêm, dự án tự do (freelance) hoặc việc làm bán thời gian (part-time) của sinh viên các trường đại học, đặc biệt là sinh viên Đại học Văn Lang, ngày càng tăng cao. Sinh viên không chỉ cần thu nhập trang trải cuộc sống mà còn mong muốn tích lũy kinh nghiệm làm việc thực tế phù hợp với chuyên ngành đào tạo.

Tuy nhiên, các kênh tìm việc làm thêm hiện nay còn nhiều bất cập:
- Các nhóm mạng xã hội (Facebook, Zalo) tràn lan tin tuyển dụng lừa đảo, "việc nhẹ lương cao", đa cấp trá hình, thiếu sự kiểm duyệt.
- Các sàn thương mại việc làm lớn (TopCV, VietnamWorks, Upwork, Fiverr) thường ưu tiên nhân sự có nhiều năm kinh nghiệm, yêu cầu kỹ năng chuyên sâu và cơ chế thu phí hoa hồng phức tạp, không thân thiện với sinh viên part-time.
- Chưa có một nền tảng chuyên biệt, bảo mật, minh bạch thông tin và tích hợp quy trình tuyển dụng chuẩn mực dành riêng cho môi trường học đường.

Chính vì vậy, đề tài **"Nền tảng quản lý freelance / marketplace việc làm part-time cho sinh viên"** được nghiên cứu và xây dựng nhằm giải quyết triệt để bài toán kết nối giữa các đơn vị tuyển dụng uy tín và sinh viên.

### 1.2. Mục tiêu của đề tài
- **Mục tiêu học thuật:** Vận dụng toàn diện kiến thức quy trình công nghệ phần mềm (Agile/Scrum), kiến trúc hệ thống phân tầng (Layered Architecture), xây dựng RESTful API chuẩn chuẩn công nghiệp và kiểm thử tự động hóa (Automated Testing).
- **Mục tiêu ứng dụng:** Xây dựng một hệ thống hoàn chỉnh cho phép Nhà tuyển dụng đăng tin tuyển dụng, Sinh viên tìm kiếm - lọc việc làm theo vị trí địa lý, ngành nghề, mức lương và nộp hồ sơ ứng tuyển; Quản trị viên kiểm duyệt, phát hiện và ngăn chặn tin lừa đảo.

### 1.3. Đối tượng và Phạm vi nghiên cứu
- **Đối tượng sử dụng:**
  1. *Sinh viên (STUDENT):* Sinh viên cần tìm việc làm thêm linh hoạt, an toàn.
  2. *Nhà tuyển dụng (EMPLOYER):* Doanh nghiệp, hộ kinh doanh, cửa hàng, trung tâm gia sư có nhu cầu tuyển nhân sự ngắn hạn, theo ca.
  3. *Quản trị viên (ADMIN):* Cán bộ nhà trường hoặc ban quản trị sàn chịu trách nhiệm hậu kiểm, khóa tin vi phạm, theo dõi số liệu thống kê.
- **Phạm vi hệ thống:** Tập trung phát triển backend core RESTful API bằng Spring Boot, lưu trữ CSDL MySQL, tích hợp giao diện Web responsive (HTML5, Tailwind CSS, Lucide Icons) và đóng gói triển khai Docker.

---

## CHƯƠNG 2: CƠ SỞ LÝ THUYẾT VÀ CÔNG NGHỆ ÁP DỤNG

### 2.1. Nền tảng Spring Boot & Hệ sinh thái Java
- **Spring Boot 3.x / Java 17:** Khung phát triển ứng dụng Java hiện đại với cơ chế Inversion of Control (IoC), Dependency Injection (DI) giúp tách rời các tầng nghiệp vụ, nâng cao tính mô-đun hóa và khả năng bảo trì.
- **Spring Data JPA & Hibernate:** ORM hiện đại hỗ trợ mapping quan hệ đối tượng vào bảng CSDL quan hệ, hỗ trợ phân trang (`Pageable`), sắp xếp tự động và quản lý giao dịch (`@Transactional`).
- **Spring Security & JSON Web Token (JWT):** Cơ chế xác thực không lưu trạng thái (Stateless Authentication) với thời hạn token 2 giờ (NFR-02), ký số HMAC-SHA256 đảm bảo an toàn tuyệt đối cho các yêu cầu API.

### 2.2. Hệ quản trị CSDL MySQL 8.0 & InnoDB Full-Text Search
- **InnoDB Engine:** Hỗ trợ giao dịch ACID, ràng buộc khóa ngoại (Foreign Key) đảm bảo tính toàn vẹn dữ liệu.
- **Full-Text Index:** Hỗ trợ lập chỉ mục văn bản trên các cột `title` và `description` của bảng `tbl_jobs`, cho phép tìm kiếm từ khóa với toán tử `MATCH ... AGAINST` tối ưu hiệu năng gấp nhiều lần so với lệnh quét tuần tự `LIKE %...%`. Hệ thống kết hợp cơ chế Fallback thông minh để xử lý từ khóa tiếng Việt ngắn (< 3 ký tự).

### 2.3. Công nghệ đóng gói Docker & Containerization
- **Docker Multi-Stage Build:** Tách riêng môi trường build (Maven + JDK 17) và môi trường thực thi (Alpine JRE 17), giúp giảm kích thước image từ >600MB xuống dưới 180MB, nâng cao tốc độ tải và tính bảo mật.
- **Docker Compose:** Tự động liên kết mạng container nội bộ giữa CSDL MySQL và ứng dụng Spring Boot.

---

## CHƯƠNG 3: KHẢO SÁT HIỆN TRẠNG VÀ ĐẶC TẢ YÊU CẦU

### 3.1. Phân loại 31 Yêu cầu Chức năng (Functional Requirements - FR)
Hệ thống được chia làm 3 phân hệ chính theo tài liệu SRS rút gọn:
1. **Phân hệ Sinh viên (Student):**
   - *FR-01, FR-02:* Đăng ký, đăng nhập hệ thống với định danh sinh viên.
   - *FR-07 đến FR-10:* Xem danh sách tin, tìm kiếm từ khóa FULLTEXT, lọc đa tiêu chí (ngành nghề, mức lương min/max, địa điểm), xem chi tiết tin tuyển dụng.
   - *FR-12, FR-13, FR-14:* Nộp hồ sơ ứng tuyển vào tin `OPEN`, kiểm tra trùng lặp hồ sơ (chỉ nộp tối đa 1 lần/tin), xem trạng thái hồ sơ cá nhân và hủy ứng tuyển khi chưa được duyệt.
2. **Phân hệ Nhà tuyển dụng (Employer):**
   - *FR-17, FR-18:* Tạo tin tuyển dụng mới với đầy đủ thông tin lương, ca làm, số lượng tuyển (`slots`); chỉnh sửa thông tin tin tuyển dụng.
   - *FR-20:* Quản lý vòng đời trạng thái tin (`OPEN` -> `FILLED` -> `CLOSED` / `COMPLETED`).
   - *FR-21, FR-22:* Xem danh sách ứng viên nộp hồ sơ vào tin của mình, duyệt hồ sơ (`ACCEPTED`) hoặc từ chối (`REJECTED`). Khi số hồ sơ `ACCEPTED` đạt đủ `slots`, hệ thống tự động khóa tin sang `FILLED`.
3. **Phân hệ Quản trị viên (Admin):**
   - *FR-26:* Khóa tài khoản người dùng vi phạm quy chế.
   - *FR-27:* Quản lý toàn bộ tin tuyển dụng trên hệ thống, phát hiện và ẩn tin vi phạm bản quyền hoặc lừa đảo sang trạng thái `HIDDEN`, khôi phục tin về `OPEN` hoặc `FILLED`.
   - *FR-31:* Báo cáo thống kê tổng quan hệ thống: Tổng số sinh viên, nhà tuyển dụng, việc làm, hồ sơ ứng tuyển.

### 3.2. Yêu cầu Phi chức năng (Non-Functional Requirements - NFR)
- **NFR-01 (Hiệu năng):** Phản hồi API tìm kiếm và tải danh sách tin việc làm < 500ms đối với tập dữ liệu > 10.000 bản ghi nhờ chỉ mục Full-Text Index và B-Tree Index.
- **NFR-02 (Bảo mật):** Mật khẩu người dùng được băm an toàn bằng thuật toán BCrypt với Salt ngẫu nhiên; API được bảo vệ bằng JWT Token với thời hạn sống 2 giờ.
- **NFR-03 (Tính tương thích):** Giao diện tương thích hoàn hảo trên các trình duyệt hiện đại (Chrome, Edge, Firefox, Safari) và các kích thước màn hình (Mobile, Tablet, Desktop).

---

## CHƯƠNG 4: THIẾT KẾ HỆ THỐNG

### 4.1. Kiến trúc phân tầng (Layered Architecture)
Hệ thống tuân thủ nghiêm ngặt mô hình 3-Tier chuẩn công nghiệp:
- **Presentation Layer (Web Controller):** Nhận HTTP Request, xác thực đầu vào (`@Valid`), điều phối và chuyển đổi DTO sang JSON Response.
- **Business Logic Layer (Service):** Chứa toàn bộ quy tắc nghiệp vụ (Business Rules), kiểm tra tính hợp lệ về trạng thái tin, số lượng tuyển, quyền sở hữu của người dùng.
- **Data Access Layer (Repository):** Giao tiếp với MySQL thông qua Spring Data JPA và Native SQL Queries được tối ưu hóa.

### 4.2. Thiết kế Cơ sở Dữ liệu Quan hệ (ERD)
Hệ thống gồm các bảng chính:
- `tbl_users`: Lưu thông tin tài khoản, email, mật khẩu băm, vai trò (`STUDENT`, `EMPLOYER`, `ADMIN`), trạng thái (`ACTIVE`, `LOCKED`).
- `tbl_profiles`: Thông tin hồ sơ chi tiết (họ tên, số điện thoại, trường lớp, giới thiệu bản thân).
- `tbl_categories`: Danh mục ngành nghề việc làm.
- `tbl_locations`: Danh mục địa bàn làm việc (các quận huyện, làm việc từ xa).
- `tbl_jobs`: Tin tuyển dụng (tiêu đề, mô tả, mức lương min/max, đơn vị lương, lịch làm, số lượng tuyển `slots`, trạng thái, ngày tạo, ngày hết hạn).
- `tbl_applications`: Hồ sơ ứng tuyển kết nối giữa Sinh viên và Tin tuyển dụng (link CV, thư ứng tuyển `cover_letter`, trạng thái duyệt: `PENDING`, `ACCEPTED`, `REJECTED`, `CANCELLED`).

### 4.3. Biểu đồ tuần tự (Sequence Diagram) - Luồng Ứng tuyển & Tự động đóng tin
```mermaid
sequenceDiagram
    autonumber
    actor SV as Sinh viên
    actor NTD as Nhà tuyển dụng
    participant Controller as ApplicationController
    participant Service as ApplicationService
    participant JobRepo as JobRepository
    participant AppRepo as ApplicationRepository

    SV->>Controller: POST /api/v1/applications (jobId, cvUrl, coverLetter)
    Controller->>Service: applyJob(request, studentId)
    Service->>JobRepo: findById(jobId)
    JobRepo-->>Service: Return Job (status: OPEN)
    Service->>AppRepo: existsByJobIdAndStudentId(jobId, studentId)
    AppRepo-->>Service: false (chưa ứng tuyển)
    Service->>AppRepo: save(Application {status: PENDING})
    AppRepo-->>Controller: ApplicationResponse
    Controller-->>SV: HTTP 201 Created

    NTD->>Controller: PATCH /api/v1/applications/{id}/status (status: ACCEPTED)
    Controller->>Service: updateApplicationStatus(id, ACCEPTED, employerId)
    Service->>AppRepo: countByJobIdAndStatus(jobId, ACCEPTED)
    AppRepo-->>Service: countAccepted = 2
    Note over Service,JobRepo: Nếu countAccepted == job.slots: Chuyển Job -> FILLED
    Service->>JobRepo: save(Job {status: FILLED})
    Controller-->>NTD: HTTP 200 OK (Đã duyệt & Tin tự động chuyển sang FILLED)
```

---

## CHƯƠNG 5: XÂY DỰNG VÀ CÀI ĐẶT HỆ THỐNG

### 5.1. Cấu trúc mã nguồn dự án
```
cdtn2-Nhom5/
├── Dockerfile                   # Cấu hình đóng gói container image
├── docker-compose.yml           # Triển khai cụm backend + database
├── run.bat                      # Script chạy 1-click độc lập trên Windows
├── pom.xml                      # Quản lý dependencies Maven
└── src/
    ├── main/
    │   ├── java/com/vlu/freelance/
    │   │   ├── JobApplication.java           # Điểm khởi chạy chính Spring Boot
    │   │   ├── config/                       # Bảo mật, JWT & Tự động nạp dữ liệu
    │   │   │   ├── SecurityConfig.java
    │   │   │   ├── JwtTokenProvider.java
    │   │   │   ├── JwtAuthenticationFilter.java
    │   │   │   └── DataInitializer.java      # Nạp tự động tài khoản mẫu (mk: 123)
    │   │   ├── controller/                   # Các REST Controller
    │   │   │   ├── JobController.java        # Quản lý tin tuyển dụng (FR-07..10, 17, 18, 20)
    │   │   │   ├── ApplicationController.java# Ứng tuyển & xét duyệt (FR-12..14, 21, 22)
    │   │   │   ├── AdminController.java      # Quản trị & thống kê (FR-27, FR-31)
    │   │   │   ├── AuthController.java       # Xác thực JWT (FR-01, FR-02)
    │   │   │   └── CatalogController.java    # Danh mục ngành nghề, địa điểm
    │   │   ├── service/                      # Xử lý nghiệp vụ lõi
    │   │   │   ├── JobService.java
    │   │   │   ├── ApplicationService.java
    │   │   │   ├── AdminService.java
    │   │   │   └── AuthService.java
    │   │   ├── repository/                   # Tầng truy xuất dữ liệu JPA
    │   │   ├── entity/                       # Các thực thể CSDL Hibernate
    │   │   ├── dto/                          # Đối tượng truyền nhận Request/Response
    │   │   └── exception/                    # Global Exception Handler
    │   └── resources/
    │       ├── application.properties        # Cấu hình port, database, JPA
    │       ├── seed_data_buoi7.sql           # Dữ liệu kiểm thử mẫu
    │       └── static/
    │           └── index.html                # Giao diện Single Page Application hiện đại
    └── test/                                 # Bộ kiểm thử tự động (Unit & Integration)
```

### 5.2. Các điểm nổi bật trong xử lý nghiệp vụ
1. **Thuật toán tìm kiếm hỗn hợp (FULLTEXT + LIKE Fallback):**
   Khắc phục giới hạn mặc định của MySQL InnoDB khi từ khóa ngắn hơn 3 ký tự bằng cách kết hợp truy vấn song song `MATCH() AGAINST()` với `LIKE %keyword%`.
2. **Quy tắc máy trạng thái công việc (State Machine):**
   - Trạng thái hợp lệ: `OPEN`, `FILLED`, `CLOSED`, `COMPLETED`, `HIDDEN`.
   - Các trạng thái cuối (`CLOSED`, `COMPLETED`) được bảo vệ nghiêm ngặt: không được phép mở lại hoặc chuyển trạng thái, kể cả bởi Quản trị viên.
   - Khi Admin khôi phục tin bị ẩn (`HIDDEN`), hệ thống tự động kiểm tra số lượng hồ sơ đã duyệt so với chỉ tiêu (`slots`) để khôi phục chính xác về `OPEN` hoặc `FILLED`.
3. **Cơ chế khởi tạo tự động (DataInitializer):**
   Đảm bảo khi khởi chạy trên bất kỳ môi trường mới nào, hệ thống luôn sẵn sàng 3 tài khoản mẫu với mật khẩu thống nhất là `123` mà không yêu cầu thao tác thủ công.

---

## CHƯƠNG 6: KIỂM THỬ VÀ ĐÁNH GIÁ CHẤT LƯỢNG

### 6.1. Chiến lược và Công cụ kiểm thử
- **Đơn vị kiểm thử (Unit Testing):** Sử dụng **JUnit 5** kết hợp **Mockito** để cô lập tầng Repository và kiểm thử logic nghiệp vụ trong Service.
- **Tích hợp kiểm thử (Integration Testing):** Sử dụng **MockMvc** để kiểm tra tính toàn vẹn của RESTful API từ khâu xác thực HTTP Header, Parse JSON body, mã phản hồi HTTP Status đến cấu trúc JSON trả về.

### 6.2. Kết quả kiểm thử tự động
Hệ thống đã triển khai 18 ca kiểm thử tự động đạt tỷ lệ thành công 100%:
- `JobServiceTest.java` (7 test cases): Kiểm tra phân trang, kiểm tra ngoại lệ khi không tìm thấy tin, kiểm tra chuyển trạng thái hợp lệ và cấm chuyển trạng thái cuối.
- `ApplicationServiceTest.java` (6 test cases): Kiểm tra nộp đơn thành công, chặn ứng tuyển trùng lặp, chặn ứng tuyển khi tin đã đóng, tự động chuyển tin sang `FILLED` khi đủ chỉ tiêu.
- `JobControllerIntegrationTest.java` (5 test cases): Kiểm tra các mã HTTP Status 200 OK, 201 Created, 400 Bad Request, 404 Not Found, 409 Conflict.

---

## CHƯƠNG 7: ĐÓNG GÓI VÀ TRIỂN KHAI HỆ THỐNG

### 7.1. Đóng gói Container với Dockerfile
Ứng dụng được đóng gói độc lập theo tiêu chuẩn OCI Container:
- Sử dụng hình ảnh nền `eclipse-temurin:17-jre-alpine` siêu nhẹ.
- Tách riêng quyền chạy qua user phi đặc quyền `vlu` nhằm loại bỏ rủi ro bảo mật leo thang đặc quyền container.
- File cấu hình `docker-compose.yml` định nghĩa hạ tầng bao gồm CSDL MySQL 8.0 và backend Spring Boot trên mạng ảo bridge riêng biệt.

### 7.2. Triển khai 1-Click trên môi trường Windows
Cung cấp tập tin kịch bản `run.bat` tự động phát hiện cổng dịch vụ, cảnh báo và tự khởi động MySQL từ XAMPP nếu đang tắt, kiểm tra môi trường Java và kích hoạt backend Spring Boot chỉ với 1 cú nhấp chuột.

---

## CHƯƠNG 8: KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN

### 8.1. Kết quả đạt được
- Hoàn thành đầy đủ 100% các chức năng được phân công trong Chuyên đề tốt nghiệp 2 (Module Tin tuyển dụng, Module Ứng tuyển, Module Quản trị viên).
- Xây dựng giao diện trực quan, thân thiện, phản hồi tức thì với thiết kế hiện đại trên nền Tailwind CSS.
- Đạt chuẩn kiến trúc phân tầng, phân quyền bảo mật chặt chẽ qua JWT và phủ kín kiểm thử tự động.
- Hoàn thiện tài liệu thiết kế, tài liệu kiểm thử, hướng dẫn triển khai độc lập và báo cáo khóa luận đúng quy chuẩn Khoa CNTT - ĐH Văn Lang.

### 8.2. Hướng phát triển tiếp theo
- **Tích hợp Chat Realtime:** Ứng dụng WebSocket (STOMP) cho phép Sinh viên và Nhà tuyển dụng nhắn tin trực tiếp để trao đổi lịch phỏng vấn.
- **Hệ thống Thông báo đẩy (Push Notification):** Gửi email tự động qua SendGrid / JavaMail khi hồ sơ được duyệt hoặc có tin tuyển dụng mới phù hợp với ngành học.
- **Khuyến nghị việc làm bằng AI/Machine Learning:** Phân tích kỹ năng trong hồ sơ sinh viên để gợi ý công việc phù hợp nhất.
