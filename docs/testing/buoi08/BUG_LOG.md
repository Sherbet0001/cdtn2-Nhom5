# Nhật ký lỗi Buổi 8

## BUG-FR23-001 — Cho phép đóng tuyển khi chưa đủ hồ sơ được nhận

| Trường | Nội dung |
|---|---|
| Chức năng | FR-23 – Cập nhật trạng thái công việc |
| Mức độ | High |
| Trạng thái | Đã khắc phục; hồi quy H2 PASS |
| Thành phần | `JobService.changeJobStatus` |
| Trạng thái liên quan | `OPEN → FILLED` |

### Trước sửa

Với tin có `slots=2` và `acceptedCount=0`, nhà tuyển dụng gửi yêu cầu chuyển sang FILLED nhưng API trả HTTP 200 và lưu trạng thái FILLED. Quy tắc mong đợi yêu cầu HTTP 409 Conflict cho đến khi số hồ sơ ACCEPTED bằng slots.

Kết quả kiểm thử trước sửa được ghi nhận là 36/37 PASS, 1 FAIL, 0 ERROR, 0 SKIPPED. Surefire XML trước sửa không còn trong workspace nên số liệu này là kết quả lịch sử.

### Khắc phục

Trước khi lưu trạng thái FILLED, `JobService` đếm hồ sơ ACCEPTED của tin:

- `acceptedCount < slots`: từ chối với HTTP 409.
- `acceptedCount == slots`: cho phép nhà tuyển dụng chuyển tin sang FILLED.
- `acceptedCount > slots`: từ chối với HTTP 409 và ghi log ERROR có `jobId`, `acceptedCount`, `slots` để đánh dấu dữ liệu bất thường.

Không tự động chuyển trạng thái tin. API contract tiếp tục sử dụng lỗi `INVALID_STATUS_TRANSITION`.

### Sau sửa

- Bốn test FR-23 trọng tâm: 4/4 PASS trong lượt chạy method riêng được ghi nhận.
- `Sprint4WorkflowIntegrationTests`: 10/10 PASS theo XML hiện tại.
- Năm suite H2 được chọn: 39/39 PASS theo các XML hiện tại.

Hai test mới bao phủ trường hợp bằng slots và vượt slots. Trường hợp nhỏ hơn slots là regression test vốn thất bại trước sửa. Danh sách method và lệnh chạy nằm trong [EVIDENCE_GUIDE.md](EVIDENCE_GUIDE.md).

### Giới hạn xác minh

Không chạy MySQL trong lượt này; chưa xác minh sự khác nhau về locking/constraint giữa H2 và MySQL. Lỗi cạnh tranh nhiều request được để cho giai đoạn tiếp theo.

## BUG-FR27-001 — Khôi phục tin OPEN đã đủ chỉ tiêu thành FILLED

- **Mức độ** HIGH. Tạo tin OPEN với một slot, duyệt một ứng viên, sau đó Admin ẩn và khôi phục. Test trước sửa trả `FILLED` khi kỳ vọng `OPEN`.
- **Nguyên nhân** Khi ẩn, `AdminService` ghi đè trạng thái thành `HIDDEN`. Nhánh khôi phục dùng số ứng viên đã duyệt để suy ra trạng thái, khiến Admin có thể vô tình chốt tuyển thay chủ tin.
- **Khắc phục** Lưu và đọc lại `status_before_hidden` trong giao dịch hiện có. Sau khi khôi phục, xóa giá trị lưu. Tin ẩn cũ thiếu trạng thái gốc nhận `409 INVALID_STATUS_TRANSITION` và giữ trạng thái `HIDDEN` đến khi dữ liệu được xác minh.
- **Theo dõi** Kiểm thử migration và thống kê tin ẩn cũ trước triển khai. Race FR-12/FR-23 trên MySQL độc lập vẫn `NOT_VERIFIED`.

### Xác minh trước phát hành

Suite H2 chạy lại với 86/86 test đạt. Ca tin ẩn cũ nhận `409 INVALID_STATUS_TRANSITION` và giữ trạng thái `HIDDEN`. Migration thực tế, nhánh bỏ qua khi cột đã tồn tại và so sánh dữ liệu MySQL vẫn `NOT_VERIFIED` vì chưa có instance độc lập khả dụng. Chưa có bằng chứng mới về race FR-12/FR-23. Xem [checklist phát hành](../../RELEASE_CHECKLIST.md) để tiếp tục xác minh.

## Phát hiện trên MySQL 8.4.13

Migration FR-27 thành công trên schema thử nghiệm. Dữ liệu cũ được bảo toàn và nhánh nhận diện migration đã áp dụng hoạt động. Tin HIDDEN cũ trả 409 trong lượt tích hợp chẩn đoán.

### BUG-MYSQL-VALIDATE-001 — Backend không khởi động với validate

`tbl_reviews.rating` là `TINYINT` trong schema MySQL, còn Hibernate yêu cầu `INTEGER`. Tái hiện bằng `MySqlReleaseVerificationTests` ở chế độ mặc định `validate` trên schema đã migration. Đề xuất xác minh phạm vi điểm đánh giá và đồng bộ mapping với kiểu cột, sau đó chạy lại khởi động. Việc tắt validate trong lượt chẩn đoán chỉ phục vụ thu bằng chứng.

### BUG-FR12-FR23-001 — Đơn được ghi sau khi đã chốt tuyển

Dùng test `apply_FR12_FR23_filledCommitsBetweenReadAndWrite_rejectsStaleApplication`. Tạm dừng request sinh viên sau khi đọc OPEN, đợi request chủ tin trả thành công và kết nối khác đọc được FILLED, rồi tiếp tục request sinh viên. Thực tế HTTP 201, tổng đơn tăng từ 1 lên 2 và thông báo tăng từ 0 lên 1. Job giữ FILLED và số ACCEPTED giữ 1/1.

Đề xuất để luồng nộp đơn lấy khóa ghi trên chính hàng Job bằng cơ chế hiện có trước khi kiểm tra trạng thái, rồi giữ khóa đến khi ghi đơn và thông báo hoàn tất. Giữ cùng thứ tự khóa với luồng chốt tuyển và chạy lại cả ba thứ tự giao dịch sau khi được duyệt. Chưa sửa production.

### Bản sửa đã triển khai

- **BUG-MYSQL-VALIDATE-001:** `Review.rating` dùng JDBC `TINYINT` và giữ kiểu Java `Integer`. Giới hạn API vẫn từ 1 đến 5. Không cần DDL hoặc cập nhật giá trị rating.
- **BUG-FR12-FR23-001:** `ApplicationService.applyJob` dùng khóa ghi trên hàng Job như luồng chốt và duyệt. Đọc trạng thái từ bản ghi đã khóa, trước khi truy cập hoặc ghi đơn. Dùng `READ_COMMITTED` để lượt nộp bị chặn thấy đơn trùng vừa commit khi được cấp khóa. Ghi đơn và thông báo cùng transaction hiện có. Quy tắc chủ tin chốt thủ công và giới hạn slots giữ nguyên.
- **Bằng chứng:** Ca đồng thời giữ transaction đầu ở trạng thái chưa commit, rồi xác nhận InnoDB ghi nhận request thứ hai chờ khóa đúng Job. Sau commit, các assertion tiếp tục kiểm tra mã lỗi, trạng thái Job, số ACCEPTED, số đơn và thông báo. Xem [kết quả kiểm thử](TEST_RESULTS.md).
