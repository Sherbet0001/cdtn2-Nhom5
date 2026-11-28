# CHUẨN BỊ TỔNG DUYỆT & PHẢN BIỆN - BUỔI 10
**Đề tài:** Nền tảng quản lý freelance / marketplace việc làm part-time cho sinh viên  
**Sinh viên:** Đoàn Xuân Tiến (MSSV: 2374802010493)  

---

## 1. CHECKLIST RÀ SOÁT TRƯỚC KHI BẢO VỆ
- [x] **CSDL MySQL:** Chạy tại cổng `3306`, database `freelance_db`. `DataInitializer` tự động khởi tạo tài khoản mẫu (`mk: 123`) và danh mục.
- [x] **Backend Spring Boot:** Khởi chạy tại `http://localhost:8080`, Swagger UI hoạt động tại `/swagger-ui.html`.
- [x] **Luồng Demo chuẩn (3–5 phút):**
  1. **Nhà tuyển dụng (`cafegocpho@gmail.com` / `123`):** Đăng tin tuyển dụng mới (FR-17) -> Kiểm tra tin hiển thị trạng thái `OPEN`.
  2. **Sinh viên (`tien.sv@student.vlu.edu.vn` / `123`):** Tìm kiếm theo từ khóa/lọc ngành nghề/địa điểm/lương (FR-07..09) -> Xem chi tiết (FR-10) -> Nộp hồ sơ ứng tuyển (FR-12).
  3. **Nhà tuyển dụng:** Xem danh sách ứng viên (FR-19) -> Duyệt hồ sơ `ACCEPTED` (FR-21) -> Kiểm tra ràng buộc không vượt `slots`.
  4. **Quản trị viên (`admin@freelance.vlu.edu.vn` / `123`):** Kiểm tra API thống kê `GET /api/v1/admin/stats` (FR-31) và ẩn tin vi phạm `HIDDEN` / khôi phục tin (FR-27).
- [x] **Phương án dự phòng:** Có sẵn chế độ Demo UI offline trong `index.html`, file `run.bat`, và `docker-compose.yml`.

---

## 2. BỘ CÂU HỎI PHẢN BIỆN THƯỜNG GẶP & GỢI Ý TRẢ LỜI NGẮN GỌN

1. **Vì sao chọn kiến trúc phân lớp (Layered Architecture) thay vì Microservices?**
   - Hệ thống đang ở quy mô MVP phục vụ sinh viên với số lượng phân hệ vừa phải, các bảng có ràng buộc quan hệ chặt (`tbl_jobs` – `tbl_applications` – `tbl_users`). Kiến trúc phân lớp (`Controller -> Service -> Repository`) giúp phát triển nhanh, dễ kiểm soát giao dịch ACID (`@Transactional`), ít tốn chi phí vận hành hạ tầng và dễ bảo trì. Tuy nhiên code đã được tách module rõ ràng nên có thể nâng cấp lên Microservices khi lượng truy cập tăng cao.

2. **Tại sao tìm kiếm lại kết hợp `MATCH ... AGAINST` (FULLTEXT) với `LIKE %...%`?**
   - `FULLTEXT` index của MySQL InnoDB cho tốc độ rất nhanh trên dữ liệu lớn nhưng mặc định bỏ qua các từ ngắn dưới 3 ký tự (`innodb_ft_min_token_size=3`) hoặc các ký tự đặc biệt tiếng Việt. Việc bổ sung nhánh `LIKE` làm phương án dự phòng đảm bảo từ khóa ngắn vẫn trả về kết quả chính xác cho sinh viên.

3. **Hệ thống xử lý thế nào để tránh việc duyệt quá số lượng tuyển (`slots`) hoặc ứng tuyển trùng lặp?**
   - Tại tầng Database: bảng `tbl_applications` đặt ràng buộc `UNIQUE(job_id, student_id)`.
   - Tại tầng Service: `ApplicationService` kiểm tra trạng thái tin phải là `OPEN`, kiểm tra đã ứng tuyển chưa, và trước khi chuyển hồ sơ sang `ACCEPTED` sẽ đếm `countByJobIdAndStatus(jobId, "ACCEPTED") < job.getSlots()`. Nếu vi phạm, hệ thống trả về HTTP `409 Conflict`.

4. **Các trạng thái công việc được quản lý ra sao? Có cho phép sửa tin đã hoàn thành không?**
   - Tin tuân theo máy trạng thái: `OPEN`, `FILLED`, `CLOSED`, `COMPLETED`, `HIDDEN`. Tin đã `COMPLETED` là trạng thái kết thúc, cấm chỉnh sửa nội dung và cấm chuyển ngược trạng thái (kể cả Admin) để bảo toàn tính toàn vẹn lịch sử tuyển dụng.

5. **Cơ chế bảo mật mật khẩu và API được thiết kế như thế nào?**
   - Mật khẩu được băm bằng `BCryptPasswordEncoder` (Spring Security) với salt ngẫu nhiên. API sử dụng JWT Stateless ký bằng HMAC-SHA256 với thời hạn token 2 giờ (NFR-02).
