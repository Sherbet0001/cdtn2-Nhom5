# NHẬT KÝ THỰC HIỆN ĐỀ TÀI - BUỔI 9
## TRIỂN KHAI SẢN PHẨM VÀ VIẾT BÁO CÁO KHÓA LUẬN
---
**Học phần:** Chuyên đề tốt nghiệp 2 – Khoa Công nghệ Thông tin, Trường Đại học Văn Lang  
**Sinh viên thực hiện:** Đoàn Xuân Tiến  
**Mã số sinh viên:** 2374802010493  
**Nhánh Git:** `doanxuantien`  
**Thời gian thực hiện:** Buổi 9  

---

## 1. CÁC CÔNG VIỆC ĐÃ HOÀN THÀNH TRONG BUỔI 9
1. **Hoàn thiện các chức năng Quản trị viên (Admin) còn thiếu:**
   - Xây dựng `AdminService.java` và `AdminController.java` cho phép Admin kiểm duyệt danh sách tất cả tin (FR-27), ẩn tin vi phạm bản quyền hoặc lừa đảo (`HIDDEN`), khôi phục tin về trạng thái phù hợp (`OPEN` hoặc `FILLED`).
   - Cung cấp API thống kê tổng quan hệ thống `GET /api/v1/admin/stats` (FR-31) gồm: tổng số sinh viên, nhà tuyển dụng, tổng số tin, tin đang mở, tin hoàn thành, tin bị ẩn và tổng số lượt ứng tuyển.
2. **Khắc phục triệt để lỗi đăng nhập và tối ưu hóa trải nghiệm Demo:**
   - Xây dựng cơ chế `DataInitializer.java` tự động nạp hoặc cập nhật mật khẩu mặc định thống nhất là **`123`** cho mọi tài khoản mẫu (Admin, Sinh viên, Nhà tuyển dụng) ngay khi ứng dụng khởi chạy.
   - Nâng cấp giao diện đăng nhập trên `index.html`: Bổ sung tính năng 1-Click Auto Login, tính năng bật/tắt hiển thị mật khẩu bằng biểu tượng mắt 👁️, ngăn chặn triệt để hiện tượng trình duyệt tự động điền mật khẩu cũ gây ra lỗi.
   - Thêm cơ chế Fallback Demo linh hoạt giúp việc thuyết minh đề tài luôn thông suốt.
3. **Đóng gói triển khai độc lập (Independent Deployment):**
   - Viết tập tin `Dockerfile` với kỹ thuật Multi-Stage Build tối ưu kích thước image và nâng cao tính bảo mật bằng user phi đặc quyền.
   - Soạn thảo `docker-compose.yml` liên kết tự động ứng dụng Spring Boot và CSDL MySQL 8.0 chỉ với 1 câu lệnh `docker-compose up --build -d`.
   - Tạo script `run.bat` giúp chạy ứng dụng độc lập 1-click trên hệ điều hành Windows mà không cần cài đặt hoặc mở IDE.
   - Biên soạn tài liệu `HUONG_DAN_TRIEN_KHAI_BUOI_9.md`.
4. **Biên soạn Bản nháp Báo cáo Khóa luận tốt nghiệp:**
   - Hoàn thiện tài liệu `BAN_NHAP_BAO_CAO_KHOA_LUAN_BUOI_9.md` cấu trúc chuẩn 8 chương theo hướng dẫn của Khoa CNTT - ĐH Văn Lang.

---

## 2. TRẢ LỜI CÂU HỎI THẢO LUẬN NHANH (SLIDE 11)

### Câu hỏi 1: Đóng gói sản phẩm (packaging) khác với chỉ chạy code trên IDE (Run/Debug) như thế nào? Vì sao cần đóng gói trước khi bàn giao?

**Trả lời:**
- **Sự khác biệt căn bản:**
  - *Chạy trên IDE (Run/Debug):* Ứng dụng phụ thuộc hoàn toàn vào môi trường phát triển cục bộ của lập trình viên (bao gồm phiên bản JDK cài trong IDE, các biến môi trường, plugin, cấu hình đường dẫn tuyệt đối, và công cụ quản lý thư viện của IDE). Môi trường này chỉ phục vụ mục đích lập trình, sửa lỗi và thử nghiệm nhanh.
  - *Đóng gói sản phẩm (Packaging):* Là quá trình biên dịch toàn bộ mã nguồn, tối ưu hóa tài nguyên tĩnh, đóng gói thành một tệp thực thi duy nhất (như `.jar`, `.war` hoặc Docker image) chứa đầy đủ các thư viện phụ thuộc (fat-jar/uber-jar) và có thể chạy độc lập thông qua lệnh `java -jar app.jar` hoặc chạy trong container mà không cần bất kỳ công cụ phát triển hay IDE nào.
- **Vì sao bắt buộc phải đóng gói trước khi bàn giao?**
  1. **Tính độc lập và tính di động (Portability):** Đảm bảo hiện tượng "It works on my machine" (Chạy được trên máy tôi nhưng lỗi trên máy khách hàng/hội đồng chấm) không xảy ra. Sản phẩm đóng gói có thể triển khai nhất quán trên bất kỳ máy chủ nào (Linux, Windows Server, Cloud).
  2. **Bảo mật và an toàn mã nguồn:** Sản phẩm bàn giao dưới dạng binary/bytecode đã biên dịch, ngăn ngừa việc vô tình sửa đổi file mã nguồn và hạn chế lộ các bí mật phát triển.
  3. **Tự động hóa vận hành (DevOps & CI/CD):** Đóng gói là điều kiện tiên quyết để đưa sản phẩm lên các hệ thống giám sát, scale tự động (Kubernetes, AWS, Google Cloud) và cập nhật phiên bản mới một cách an toàn.

---

### Câu hỏi 2: Khi viết báo cáo đồ án, tại sao không nên copy-paste toàn bộ code vào báo cáo? Cách trình bày code/thuật toán trong báo cáo thế nào là chuẩn?

**Trả lời:**
- **Vì sao không nên copy-paste toàn bộ code vào báo cáo?**
  1. *Làm loãng nội dung và vi phạm quy chuẩn học thuật:* Báo cáo khóa luận/đồ án là tài liệu kỹ thuật nhằm trình bày tư duy thiết kế, giải pháp kiến trúc, phân tích bài toán và đánh giá kết quả, không phải là kho lưu trữ mã nguồn (Source Code Repository). Việc dán hàng trăm dòng code boilerplate (getters/setters, imports, config) biến báo cáo thành tài liệu dày đặc nhưng thiếu giá trị phân tích.
  2. *Khó đọc và định dạng kém:* Trình soạn thảo văn bản (Word, LaTeX) không tối ưu cho việc đọc mã nguồn dài nhiều trang, dễ làm vỡ trang, tràn lề và gây mệt mỏi cho hội đồng phản biện.
- **Cách trình bày code và thuật toán chuẩn mực trong báo cáo:**
  1. **Chỉ trích đoạn các đoạn xử lý cốt lõi (Core Business Logic Snippets):** Chỉ chọn lọc những đoạn code mang tính quyết định của giải pháp (tối đa từ 10 đến 25 dòng), ví dụ: đoạn xử lý Full-Text kết hợp LIKE fallback, hoặc đoạn kiểm tra ràng buộc chuyển trạng thái `OPEN` -> `FILLED`.
  2. **Ưu tiên sử dụng Mã giả (Pseudocode) hoặc Sơ đồ khối (Flowchart):** Khi mô tả thuật toán phức tạp, chuyển đổi thành mã giả ngắn gọn theo cú pháp chuẩn hoặc vẽ lưu đồ trực quan để bất kỳ ai cũng có thể nắm bắt logic mà không bị chi phối bởi cú pháp ngôn ngữ cụ thể.
  3. **Định dạng chuẩn Code Block:** Đặt đoạn trích trong khung viền (box), sử dụng font chữ đơn cách (Monospace font như `Consolas`, `Courier New`), có đánh số dòng, ghi chú thích rõ ràng mục đích của từng bước xử lý.
  4. **Dẫn chiếu liên kết tới kho mã nguồn (Git Repository):** Cung cấp đường dẫn nhánh Git và commit hash ở phần phụ lục để hội đồng có thể trực tiếp truy cập và kiểm tra toàn bộ mã nguồn một cách chuyên nghiệp.
