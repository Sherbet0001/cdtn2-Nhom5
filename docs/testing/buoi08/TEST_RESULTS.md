# Kết quả kiểm thử hồi quy Buổi 8

## Phạm vi

Kết quả sau sửa lấy từ Surefire XML của năm suite chạy trên H2 in-memory. `MySqlConfigurationIntegrationTests` không thuộc lượt chạy này; XML của lớp đó trong `target/surefire-reports` là kết quả cũ có 1 test SKIPPED, không được cộng vào thống kê H2.

## Đối chiếu trước và sau sửa

| Thời điểm | Tổng test | PASS | FAIL | ERROR | SKIPPED | Nguồn |
|---|---:|---:|---:|---:|---:|---|
| Trước sửa | 37 | 36 | 1 | 0 | 0 | Log Surefire lịch sử được ghi nhận trong phiên kiểm thử; XML trước sửa hiện không còn trong workspace. |
| Sau sửa | 39 | 39 | 0 | 0 | 0 | Surefire XML hiện có của 5 suite H2 bên dưới. |

Bộ sau sửa tăng thêm 2 test so với bộ trước sửa: `changeJobStatus_FR23_openToFilledWhenSlotsExactlyAccepted_succeeds` và `changeJobStatus_FR23_openToFilledWhenAcceptedExceedsSlots_returnsConflict`. Tổng số thay đổi từ 37 lên 39; do đó hai lượt không có cùng số lượng test.

## Kết quả Surefire XML sau sửa

| Surefire suite | Tests | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|
| `AuthAndProfileIntegrationTests` | 15 | 0 | 0 | 0 |
| `JobAndApplicationIntegrationTests` | 9 | 0 | 0 | 0 |
| `Sprint4WorkflowIntegrationTests` | 10 | 0 | 0 | 0 |
| `Sprint5AdminIntegrationTests` | 4 | 0 | 0 | 0 |
| `ParttimeMarketplaceApplicationTests` | 1 | 0 | 0 | 0 |
| **Tổng** | **39** | **0** | **0** | **0** |

Nguồn là `backend/target/surefire-reports/TEST-com.marketplace.{AuthAndProfileIntegrationTests,JobAndApplicationIntegrationTests,Sprint4WorkflowIntegrationTests,Sprint5AdminIntegrationTests,ParttimeMarketplaceApplicationTests}.xml` và các file `.txt` tương ứng. Các tổng số trong bảng là tổng số thuộc tính `tests`, `failures`, `errors`, `skipped` của năm XML trên.

## FR-23

Trước sửa, trường hợp tin có `slots=2`, `acceptedCount=0` được ghi nhận trả HTTP 200 và chuyển sang FILLED, trong khi mong đợi là HTTP 409. Kết quả sau sửa cho bốn test tập trung FR-23 là **4/4 PASS**; toàn bộ `Sprint4WorkflowIntegrationTests` là **10/10 PASS**. Bốn method cần chạy để tái xác minh được liệt kê trong [EVIDENCE_GUIDE.md](EVIDENCE_GUIDE.md).

Kết quả 4/4 là kết quả của lượt chạy method được ghi nhận trong phiên. XML hiện tại chỉ lưu kết quả của toàn suite Sprint 4 (10/10); XML không cung cấp tổng riêng cho nhóm bốn method.

## Giới hạn

- Không chạy MySQL integration hoặc database production trong lượt này. Kết quả trên chỉ xác nhận H2 in-memory.
- XML trước sửa không còn trong workspace. Số liệu 36/37 được giữ dưới dạng kết quả lịch sử, không được trình bày như thể đã đối chiếu với XML có sẵn.
- Không có ảnh minh chứng được tạo trong workspace. Ảnh báo cáo phải do người dùng chụp từ lần chạy thực tế theo hướng dẫn.

## Hồi quy FR-23/FR-27 sau khi sửa khôi phục tin

Trên working tree tại HEAD `4663040`, trước sửa ca khôi phục trả `FILLED` thay vì `OPEN`. Sau sửa, suite H2 chạy **86 test, 0 failures, 0 errors, 0 skipped**. Maven báo `BUILD SUCCESS`. Suite Sprint 4 đạt **12/12** và Sprint 5 đạt **8/8**. Lần chạy dùng Maven 3.10.0 từ cache và loại riêng `MySqlConfigurationIntegrationTests`.

- FR-27 bao phủ khôi phục tin vốn OPEN khi thiếu hoặc vừa đủ chỉ tiêu, tin vốn FILLED, tin ẩn cũ thiếu trạng thái gốc, chuyển trạng thái không hợp lệ và từ chối STUDENT hoặc EMPLOYER.
- FR-23 bao phủ chốt thủ công, đối chiếu số ứng viên với chỉ tiêu và ứng tuyển sau FILLED bị từ chối với `409 JOB_NOT_OPEN`. Số đơn và thông báo giữ nguyên sau yêu cầu bị từ chối.
- `npm run build` thành công trong 7,89 giây. Migration MySQL, race FR-12/FR-23 và bằng chứng Postman thủ công vẫn `NOT_VERIFIED`.

## Xác minh trước phát hành

| Hạng mục | Kết quả | Bằng chứng |
|---|---|---|
| Đối chiếu migration và schema MySQL | PASS qua rà soát tĩnh | Hai schema MySQL và migration có cùng kiểu enum, nullable và default. Schema tại `4663040` chưa có cột mới và có chỉ mục FULLTEXT. H2 lưu cùng giá trị dưới dạng chuỗi. |
| Hồi quy backend trên H2 | PASS | 86 test, 0 failures, 0 errors, 0 skipped. Maven báo `BUILD SUCCESS`. Sprint 4 đạt 12/12 và Sprint 5 đạt 8/8, gồm FR-23/FR-27, phân quyền và dữ liệu sau lỗi. Lượt H2 loại riêng `MySqlConfigurationIntegrationTests`. |
| Production build frontend | PASS | `npm run build` thành công trong 8,72 giây. |
| Migration thực tế và chạy lại trên MySQL 8.4 | NOT_VERIFIED | Docker chưa truy cập được và chưa xác minh được instance độc lập. Chưa so sánh dữ liệu hay chạy nhánh bỏ qua migration trên MySQL. |
| Race FR-12/FR-23 và Postman | NOT_VERIFIED | Chưa có lần chạy trên InnoDB độc lập hoặc bằng chứng Postman mới. |

Xem [checklist phát hành](../../RELEASE_CHECKLIST.md) để thực hiện kiểm tra metadata, so sánh dữ liệu và chạy các ca đồng thời khi có môi trường độc lập.

## Xác minh MySQL 8.4.13 độc lập

Đích là instance cục bộ riêng trên loopback cổng 33384, schema `cdtn2_migration_test`. Schema ban đầu lấy từ `4663040`. Chỉ dùng fixture tổng hợp.

| Hạng mục | Kết quả | Bằng chứng |
|---|---|---|
| Migration và phát hiện đã áp dụng | PASS | DDL chạy trong khoảng 413 ms tính cả lời gọi client. Cột mới có đúng enum, nullable và default SQL NULL. Kiểm tra metadata lần sau nhận diện cột đúng và bỏ qua DDL. |
| Bảo toàn dữ liệu | PASS | So sánh trước/sau cho 3 Job, 3 đơn và 3 thông báo. Mọi trường cũ, khóa liên kết và số dòng khớp. Số dòng các bảng còn lại giữ nguyên. Tin HIDDEN cũ vẫn HIDDEN và được truy vấn phát hiện đúng. |
| Khởi động backend với JPA `validate` | FAIL | Hibernate báo `tbl_reviews.rating` là `TINYINT` nhưng mapping đòi `INTEGER`. Lượt validate có 4 lỗi khởi tạo context, chưa chạy được thân test. |
| FR-27 qua backend MySQL | PASS trong lượt chẩn đoán | Với `ddl-auto=none` riêng cho lượt này, JPA ghi và đọc cột mới. Tin vốn OPEN/FILLED khôi phục đúng trạng thái. Tin HIDDEN cũ trả 409 và giữ nguyên dữ liệu. |
| Race FR-12/FR-23 | FAIL | Hai ca đối chứng đạt. Khi đơn đọc OPEN rồi chờ trước ghi, chủ tin commit FILLED, sau đó đơn vẫn nhận HTTP 201. Trước khi thả chốt có 1 đơn, 0 thông báo. Sau khi giao dịch đơn hoàn tất có 2 đơn, 1 thông báo, 1 ACCEPTED trên 1 slot. Job vẫn FILLED. |

Lượt MySQL chẩn đoán chạy **4 test, 3 đạt, 1 thất bại, 0 lỗi**. Thất bại là ca đọc OPEN rồi ghi sau khi FILLED commit. Test đồng bộ bằng latch có deadline, không dùng sleep. Xem [MySqlReleaseVerificationTests.java](../../../backend/src/test/java/com/marketplace/MySqlReleaseVerificationTests.java).

Lượt hồi quy H2 cuối chạy riêng sau MySQL: **86 test đạt, 0 thất bại, 0 lỗi, 0 skipped**. Hai suite dành riêng cho MySQL được loại khỏi lượt H2. Production build React thành công trong **8,06 giây**.

## Hồi quy sau khi sửa race FR-12/FR-23 và mapping rating

| Lượt chạy | Tổng | PASS | FAIL | ERROR | SKIPPED |
|---|---:|---:|---:|---:|---:|
| MySQL 8.4.13 độc lập với Hibernate `validate` | 7 | 7 | 0 | 0 | 0 |
| Backend H2, loại hai suite dành riêng cho MySQL | 86 | 86 | 0 | 0 | 0 |

MySQL gồm 6 ca của `MySqlReleaseVerificationTests` và 1 ca của `MySqlConfigurationIntegrationTests` trên hai schema test độc lập. Trước sửa, Hibernate không khởi động ở `tbl_reviews.rating`. Sau sửa, Hibernate khởi động với `validate`. DDL vẫn là `TINYINT NOT NULL`. Đánh giá hai chiều ghi và đọc đúng điểm 1 và 5, từ chối điểm 0 và 6, và giữ nguyên điểm khi ẩn đánh giá.

Trước sửa, giao dịch ứng tuyển đọc `OPEN` rồi ghi sau khi `FILLED` commit, trả HTTP 201 và tạo một đơn cùng một thông báo. Sau sửa, InnoDB ghi nhận request chờ trên khóa của đúng Job trong lúc transaction chốt chưa commit. Sau commit, request nhận `409 JOB_NOT_OPEN`. Tổng đơn vẫn 1, thông báo phát sinh vẫn 0, số `ACCEPTED` vẫn 1/1 và Job giữ `FILLED`. Hai ca thứ tự tuần tự và ca nộp trùng đồng thời đều đạt. Không ghi nhận deadlock hoặc timeout trong các ca đã chạy.

Hồi quy FR-23/FR-27, đánh giá hai chiều và phân quyền đạt. `npm run build` thành công trong **8,21 giây**. Postman thủ công chưa có bằng chứng mới. MySQL test đã dừng sau lượt chạy.
