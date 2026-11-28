# NHẬT KÝ THỰC HIỆN ĐỀ TÀI - BUỔI 10
## TỔNG DUYỆT SẢN PHẨM VÀ BÁO CÁO TRƯỚC KHI BẢO VỆ CHÍNH THỨC
---
**Học phần:** Chuyên đề tốt nghiệp 2 – Khoa Công nghệ Thông tin, Trường Đại học Văn Lang  
**Sinh viên thực hiện:** Đoàn Xuân Tiến  
**Mã số sinh viên:** 2374802010493  
**Nhánh Git:** `doanxuantien`  
**Thời gian thực hiện:** Buổi 10  

---

## 1. CÁC CÔNG VIỆC ĐÃ HOÀN THÀNH TRONG BUỔI 10
1. **Rà soát lần cuối sản phẩm và môi trường chạy thực tế:**
   - Kiểm tra đồng bộ toàn bộ mã nguồn giữa thư mục làm việc và repository chính thức `cdtn2-Nhom5`.
   - Sửa triệt để lỗi đường dẫn classpath và cập nhật cấu hình chạy Spring Boot, đảm bảo biên dịch sạch 100% cả `src/main` và `src/test`.
   - Kiểm tra toàn bộ luồng demo end-to-end: Đăng nhập 3 vai trò (Admin, Sinh viên, Nhà tuyển dụng với mật khẩu `123`), Đăng tin mới (FR-17), Tìm kiếm & Lọc (FR-07..09), Ứng tuyển (FR-12), Duyệt hồ sơ (FR-21), Kiểm duyệt & Thống kê Admin (FR-27, FR-31).
2. **Hoàn thiện tài liệu tổng duyệt & kịch bản phản biện:**
   - Soạn thảo [CHUAN_BI_PHAN_BIEN_BUOI_10.md](CHUAN_BI_PHAN_BIEN_BUOI_10.md) bao gồm kịch bản demo đúng thời lượng, bảng đối chiếu số liệu slide - báo cáo và các câu hỏi phản biện trọng tâm.
   - Cập nhật [README.md](README.md) hướng dẫn chạy rõ ràng cho người chấm và thành viên nhóm khi clone từ GitHub.
3. **Đẩy mã nguồn hoàn chỉnh lên GitHub:**
   - Commit và push toàn bộ mã nguồn, bộ test, cấu hình Docker và nhật ký buổi 1–10 lên nhánh `doanxuantien`.

---

## 2. TRẢ LỜI CÂU HỎI THẢO LUẬN NHANH (SLIDE 11 - BUỔI 10)

### Câu hỏi 1: Câu hỏi phản biện nào ở buổi tổng duyệt khiến nhóm bạn phải suy nghĩ lâu nhất trước khi trả lời?
**Trả lời:**
Câu hỏi khiến nhóm suy nghĩ kỹ nhất là: **"Vì sao hệ thống chọn kiến trúc phân lớp (Layered Architecture / Monolith) thay vì Microservices, và làm sao đảm bảo hiệu năng tìm kiếm khi dữ liệu tin tuyển dụng tăng lớn?"**
- *Hướng giải quyết:* Nhóm phân tích rõ phạm vi đề tài là MVP cho sinh viên VLU với 3 phân hệ liên kết chặt chẽ dữ liệu quan hệ (`tbl_jobs`, `tbl_applications`, `tbl_users`). Kiến trúc phân lớp 3 tầng (`Controller -> Service -> Repository`) giúp giảm độ phức tạp triển khai, đảm bảo giao dịch ACID bằng `@Transactional` (ví dụ khi duyệt ứng viên và kiểm tra `slots`), đồng thời tối ưu hiệu năng tìm kiếm bằng MySQL `FULLTEXT` index kết hợp fallback `LIKE` cho từ khóa ngắn. Khi quy mô vượt ngưỡng, các package `controller/service` đã tách rạch ròi theo module nên dễ dàng tách thành các service độc lập về sau.

### Câu hỏi 2: Nhìn lại cả 10 buổi, bài học lớn nhất nhóm bạn rút ra được trong quá trình làm đề tài là gì?
**Trả lời:**
Bài học lớn nhất là **tính kỷ luật trong quy trình kỹ thuật phần mềm và kiểm thử sớm**:
1. **Thiết kế rõ ràng trước khi code:** Việc chuẩn hóa đặc tả FR/NFR, sơ đồ ERD và máy trạng thái (`OPEN -> FILLED -> CLOSED/COMPLETED`, `HIDDEN`) ngay từ Buổi 4–5 giúp quá trình lập trình và viết Unit Test/Integration Test ở Buổi 6–8 nhất quán, tránh sửa đi sửa lại nghiệp vụ.
2. **Đồng bộ môi trường và đóng gói sớm:** Luôn kiểm tra sản phẩm chạy độc lập trên môi trường sạch (qua `DataInitializer`, `run.bat`, Docker) thay vì chỉ chạy trên IDE cá nhân, tránh sự cố cấu hình hoặc thiếu dữ liệu mẫu khi bảo vệ trước Hội đồng.
