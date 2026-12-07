# Checklist phát hành CDTN2

Nhánh dự kiến là `origin/buidangkhoa`, với HEAD cục bộ tại `4663040` khi bắt đầu kiểm tra. Phiên bản và tag chờ xác minh lịch sử GitHub. Nếu đây là bản phát hành đầu tiên và nhóm phát hành ứng viên nghiệm thu, đề xuất `v1.0.0-rc.1`.

Nhóm chọn `buidangkhoa` là nhánh sản phẩm chính thức. Trước lượt cấu hình, working tree có 57 tệp thay đổi. Sau lượt này có 63 tệp thay đổi, gồm 28 modified, 35 untracked, 0 deleted và 0 staged.

Developer xác minh trực tiếp qua PowerShell rằng `git fetch origin` thành công với remote `https://github.com/Sherbet0001/cdtn2-Nhom5.git`. Local HEAD và remote `buidangkhoa` cùng SHA `46630402b33b2f32e1f8c434c3537ed9ed6c97ad`, ahead/behind là 0/0 và `git ls-remote --tags origin` không trả tag. Lượt bàn giao đối chiếu lại nhánh và SHA cục bộ. Lịch sử GitHub Release vẫn `NOT_VERIFIED` cho đến khi kiểm tra trực tiếp.

## Điều kiện phát hành

- [x] Chốt FR-23/FR-27 và triển khai lưu trạng thái trước khi ẩn. Tin vốn `OPEN` vẫn về `OPEN` khi đủ chỉ tiêu.
- [x] Thử migration [001_add_job_status_before_hidden.sql](../database/migrations/001_add_job_status_before_hidden.sql) trên MySQL 8.4.13 độc lập. DDL thành công, dữ liệu Job, đơn và thông báo mẫu giữ nguyên. Kiểm tra metadata sau DDL nhận diện đúng migration đã áp dụng.
- [x] Sửa mapping JDBC của `Review.rating` thành `TINYINT`. Backend khởi động trên MySQL 8.4.13 với `validate` và hai suite MySQL đạt 7/7.
- [ ] Kiểm tra tin `HIDDEN` có `status_before_hidden IS NULL`. Chỉ điền lại từng tin có bằng chứng về trạng thái trước khi ẩn. Các tin còn lại giữ `HIDDEN` và trả 409 nếu được yêu cầu khôi phục.
- [x] Sửa race FR-12/FR-23 bằng khóa ghi trên Job trong giao dịch ứng tuyển. Trên MySQL, đã xác nhận request thứ hai chờ đúng khóa Job và nhận `409 JOB_NOT_OPEN` sau khi FILLED commit. Ca nộp trùng đồng thời chỉ tạo một đơn và một thông báo.
- [ ] Đối chiếu bằng chứng MySQL/Postman thủ công đã che thông tin xác thực, ghi SHA, môi trường, ca thử và kết quả. Các ca thiếu bằng chứng giữ `NOT_VERIFIED`.
- [ ] Chạy lại backend suite và production build React trên SHA dự kiến phát hành, bao gồm test khôi phục tin từng tái hiện lỗi.
- [ ] Smoke test bằng dữ liệu tổng hợp trên môi trường riêng. Kiểm tra đăng nhập ba vai trò, tìm việc, ứng tuyển, duyệt, chốt tuyển, ẩn/khôi phục, đánh giá và thông báo.
- [x] Đồng bộ JWT theo giây và thêm profile release dùng Hibernate validate. Đã kiểm tra Compose và khởi động backend trên MySQL độc lập.
- [ ] Duyệt từng tệp và hunk trước khi stage. Nếu phát hiện dấu hiệu rò rỉ, dừng phát hành và chỉ báo tên tệp cùng loại rủi ro.
- [x] Developer xác minh SHA nhánh remote, ahead/behind và không có tag remote tại thời điểm kiểm tra.
- [ ] Xác minh trực tiếp lịch sử GitHub Release và kiểm tra lại SHA remote trước khi push. Trình danh sách stage để xin duyệt commit/push. Sau khi đối chiếu SHA đã push, trình tag và Release Notes để xin duyệt riêng.

## Cấu hình phát hành đã triển khai

| Hạng mục | Kết quả |
|---|---|
| JWT expiration | Compose và backend dùng `JWT_EXPIRATION_SECONDS`, mặc định 7200 giây. Đã loại fallback JWT chia sẻ. Giá trị cũ tính theo mili giây cần đổi sang giây khi nâng cấu hình. Claims `iat` và `exp` dùng giây, nên phép tính và thuật toán ký giữ nguyên. |
| Gemini | Key tùy chọn qua `GEMINI_API_KEY` ở backend. Thiếu key, backend khởi động và request hợp lệ đến bước gọi Gemini nhận `503 AI_UNAVAILABLE`. Giữ giới hạn upload 5 MB/tệp và 6 MB/request. |
| Triển khai | Profile `release` lấy datasource và JWT từ runtime, dùng Hibernate `validate`, tắt SQL init và SQL log. Compose cơ sở dành cho test có seed. Hai mẫu môi trường để trống trường xác thực. |
| Bootstrap | Đề xuất đưa diff `ParttimeMarketplaceApplication.java` hiện có vào nhóm 6. Đây là bootstrap dùng profile tường minh đã chạy đạt trên working tree. Chờ developer duyệt tập tệp trước khi nghiệm thu. |
| Ignore | Giữ cả mục `antigravityrules` và `rules`. `.env` thật, Rules, IDE và đầu ra build nằm ngoài stage. |

Giá trị xác thực thực tế được cấp qua môi trường chạy và nằm ngoài Git.

### Bootstrap, dữ liệu nền và JWT

- Bootstrap trong working tree gọi Spring Boot ở mọi profile. Nó không tự chọn H2, tạo tài khoản, đặt mật khẩu, nạp seed hoặc ghi dữ liệu. HEAD cũ có thể tự chọn H2 nếu không chỉ định profile và probe MySQL thất bại. Đề xuất giữ diff hiện có để lỗi kết nối release hiện rõ.
- Profile `release` dùng Hibernate validate và tắt SQL init. Chuẩn bị schema hoặc migration bên ngoài ứng dụng. Profile mặc định và `h2` bật SQL init, còn Compose thử nghiệm nạp schema và seed khi tạo volume mới. Seed dùng `INSERT IGNORE`, có thể chèn bản ghi thiếu và không cập nhật bản ghi trùng.
- Schema-only định nghĩa các role STUDENT, EMPLOYER và ADMIN, nhưng cần cấp Admin đầu tiên, danh mục và địa điểm để quản trị và đăng tin. Đăng ký công khai từ chối ADMIN. Tài khoản demo, hồ sơ, tin và đơn mẫu dành cho thử nghiệm. Developer cần chốt cách cấp Admin và dữ liệu danh mục thực trước triển khai DB mới. Giữ nguyên logic bootstrap và seed.
- Đường chạy release dự kiến yêu cầu JWT secret qua runtime. Fallback cũ có trong lịch sử Git. Nếu đã từng sử dụng giá trị đó, đổi khóa trước triển khai và ghi nhận ảnh hưởng đến phiên đăng nhập đang hoạt động. Không sửa lịch sử Git. Khi nghiệm thu snapshot, kiểm tra khởi động có secret thử nghiệm và từ chối khởi động khi thiếu.

## Xác minh migration trên MySQL 8.4 độc lập

1. Dùng instance MySQL 8.4 riêng, giới hạn kết nối trong máy hoặc mạng kiểm thử. Tạo schema `cdtn2_migration_test`. Xác nhận phiên bản, schema, cổng và datadir trước khi ghi. Nạp schema cũ từ `git show 4663040:database/schema.sql` và [fixture tổng hợp](../backend/src/test/resources/mysql-release-fixture.sql). Xác minh `tbl_jobs` dùng InnoDB.
2. Chạy truy vấn metadata dưới đây. Nếu chưa có cột, chạy migration một lần. Nếu cột đã có và khớp định nghĩa, ghi **đã áp dụng** và bỏ qua DDL. Nếu định nghĩa khác, dừng để đối chiếu. Chạy lại bước kiểm tra metadata sau lần áp dụng để xác minh nhánh bỏ qua. Lệnh `ADD COLUMN` thô báo trùng cột nếu gửi lần thứ hai.
3. So sánh dữ liệu trước và sau theo khóa chính, gồm số bản ghi, trạng thái, ngày cập nhật và quan hệ. Cột mới của bản ghi có sẵn phải là `NULL`. Ghi thời gian DDL và hiện tượng chờ khóa. `tbl_jobs` có FULLTEXT nên giữ nguyên SQL, không ép `ALGORITHM=INSTANT`. [MySQL 8.4 Online DDL](https://dev.mysql.com/doc/refman/8.4/en/innodb-online-ddl-operations.html)
4. Kiểm thử ẩn/khôi phục tin vốn `OPEN` khi đủ chỉ tiêu và tin vốn `FILLED`. Với tin cũ được tìm thấy bằng truy vấn thứ hai, xác nhận API trả `409 INVALID_STATUS_TRANSITION`, trạng thái vẫn `HIDDEN`. Giữ nguyên dữ liệu cũ trong ca kiểm thử.

```sql
SELECT COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT
FROM INFORMATION_SCHEMA.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME = 'tbl_jobs'
  AND COLUMN_NAME = 'status_before_hidden';

-- Chỉ chạy sau khi metadata đã xác nhận cột tồn tại.
SELECT id FROM tbl_jobs
WHERE status = 'HIDDEN' AND status_before_hidden IS NULL
ORDER BY id;
```

Metadata kỳ vọng là `enum('OPEN','FILLED','COMPLETED','CLOSED','HIDDEN')`, `YES` và SQL `NULL`. Sau khi thử migration, chỉ chạy suite MySQL khi đích JDBC và tài khoản đã được xác minh thuộc schema độc lập. Suite kiểm tra khả năng kết nối của MySQL được loại khỏi lượt H2 để tránh tự dò một instance khác.

`MySqlReleaseVerificationTests` chỉ chạy khi `CDTN2_MYSQL_RELEASE_TEST=true`. Đích của suite là instance tạm ở loopback cổng `33384`, schema `cdtn2_migration_test` và datadir có tên `cdtn2-mysql84-audit-33384`. Trên Windows, dùng đường dẫn datadir ASCII nếu MySQL không đọc được đường dẫn Unicode. Chạy riêng suite với `-Dtest=MySqlReleaseVerificationTests`. Suite luôn khởi động Hibernate với `validate`.

## Kiểm thử FR-12/FR-23 trên MySQL InnoDB

1. Dùng một instance hoặc schema MySQL test độc lập, áp dụng schema InnoDB của repo và nạp dữ liệu tổng hợp. Xác nhận đúng schema đích trước khi nạp. Tạo Job `OPEN` với số `ACCEPTED` bằng slots và một sinh viên có CV chưa nộp đơn vào Job đó.
2. Dùng hai request, hai giao dịch độc lập và Job mới cho mỗi ca. Đồng bộ bằng điểm chờ chỉ có trong test, có timeout và luôn giải phóng khi test lỗi. Ghi thứ tự commit, HTTP status, mã lỗi và số đơn/thông báo của Job trước và sau.
3. Khi đơn commit trước, kỳ vọng yêu cầu ứng tuyển thành công, thêm đúng một đơn và một `APPLICATION_NEW`, sau đó chủ tin chuyển được sang `FILLED`. Khi `FILLED` commit trước lúc bắt đầu ứng tuyển, kỳ vọng `409 JOB_NOT_OPEN` và số bản ghi giữ nguyên.
4. Giữ transaction chốt tuyển sau khi ghi `FILLED` và trước commit. Khởi chạy request ứng tuyển, xác nhận `performance_schema.data_lock_waits` thấy nó chờ khóa trên đúng Job, rồi cho giao dịch chốt commit. Yêu cầu ứng tuyển phải trả `409 JOB_NOT_OPEN` và giữ nguyên số đơn, thông báo và ACCEPTED. Lặp lại cơ chế đồng bộ cho hai yêu cầu nộp trùng để kiểm tra đúng một lần ghi. Deadline, deadlock hoặc timeout bị tính là thất bại.

## Nhóm commit đề xuất

### 1. `fix(application): đồng bộ ứng tuyển và chốt tuyển bằng khóa Job`

FR-12/FR-23. Dựa trên HEAD. Kiểm tra 409 và số đơn, thông báo sau từ chối.

- **INCLUDE** `backend/src/main/java/com/marketplace/repositories/ApplicationRepository.java`
- **INCLUDE** `backend/src/main/java/com/marketplace/repositories/JobRepository.java`
- **INCLUDE** `backend/src/main/java/com/marketplace/services/ApplicationService.java`
- **INCLUDE** `backend/src/main/java/com/marketplace/services/JobService.java` — hunk dùng khóa
- **INCLUDE** `backend/src/main/java/com/marketplace/services/AdminService.java` — hunk lấy khóa
- **INCLUDE** `backend/src/test/java/com/marketplace/Sprint4WorkflowIntegrationTests.java`

### 2. `fix(job): giữ trạng thái gốc khi quản trị viên khôi phục tin`

FR-27. Sau nhóm 1. Giữ migration, schema, mapping, logic và test cùng nhóm. Kiểm tra cả tin HIDDEN cũ.

- **INCLUDE** `backend/src/main/java/com/marketplace/services/AdminService.java` — hunk lưu và khôi phục
- **INCLUDE** `backend/src/main/java/com/marketplace/entities/Job.java`
- **INCLUDE** `database/schema.sql`
- **INCLUDE** `backend/src/main/resources/schema.sql`
- **INCLUDE** `backend/src/main/resources/schema-h2.sql`
- **INCLUDE** `database/migrations/001_add_job_status_before_hidden.sql`
- **INCLUDE** `backend/src/test/java/com/marketplace/Sprint5AdminIntegrationTests.java`
- **INCLUDE** `docs/sprint5-api-curl-and-review.md`

### 3. `fix(review): ánh xạ điểm đánh giá theo kiểu MySQL`

Ánh xạ JDBC TINYINT, giữ Java/API Integer. Độc lập về mã. Kiểm tra Hibernate validate và đánh giá hai chiều.

- **INCLUDE** `backend/src/main/java/com/marketplace/entities/Review.java`

### 4. `test(mysql): xác minh migration và hồi quy trên InnoDB`

Fixture và test về FR-27, khóa Job, đơn trùng và rating. Sau nhóm 1–3. Chỉ bật suite opt-in trên MySQL độc lập đã xác minh.

- **INCLUDE** `backend/src/test/java/com/marketplace/MySqlReleaseVerificationTests.java`
- **INCLUDE** `backend/src/test/resources/mysql-release-fixture.sql`

### 5. `fix(ui): đồng bộ phân trang tin và thao tác ứng viên`

Phân trang ổn định và trạng thái nút duyệt. Sau nhóm 1. Chờ smoke phân trang và thao tác ứng viên.

- **INCLUDE** `frontend/src/pages/EmployerJobsPage.jsx`
- **INCLUDE** `frontend/src/pages/JobApplicantsPage.jsx`
- **INCLUDE** `backend/src/main/java/com/marketplace/services/JobService.java` — hunk sắp xếp theo createdAt và id
- **INCLUDE** `docs/sprint3-api-curl-and-benchmark.md`

### 6. `feat(ai): đóng gói trích xuất CV và trợ lý tư vấn hiện có`

Hai chức năng AI và cấu hình runtime của bản phát hành. Test cấu hình và luồng thiếu key là điều kiện trước khi duyệt. Smoke thủ công hai luồng dùng mock còn chờ.

- **INCLUDE** `backend/pom.xml`
- **INCLUDE** `backend/src/main/java/com/marketplace/exceptions/GlobalExceptionHandler.java`
- **INCLUDE** `backend/src/main/java/com/marketplace/controllers/AiController.java`
- **INCLUDE** `backend/src/main/java/com/marketplace/dtos/AiChatRequest.java`
- **INCLUDE** `backend/src/main/java/com/marketplace/dtos/AiChatResponse.java`
- **INCLUDE** `backend/src/main/java/com/marketplace/dtos/CvExtractionResponse.java`
- **INCLUDE** `backend/src/main/java/com/marketplace/services/AiService.java`
- **INCLUDE** `backend/src/main/java/com/marketplace/services/GeminiClient.java`
- **INCLUDE** `backend/src/main/java/com/marketplace/services/PdfTextExtractor.java`
- **INCLUDE** `backend/src/test/java/com/marketplace/AiControllerTest.java`
- **INCLUDE** `backend/src/test/java/com/marketplace/AiServiceTest.java`
- **INCLUDE** `backend/src/test/java/com/marketplace/GeminiClientTest.java`
- **INCLUDE** `backend/src/test/java/com/marketplace/PdfTextExtractorTest.java`
- **INCLUDE** `frontend/src/pages/JobListPage.jsx`
- **INCLUDE** `frontend/src/pages/ProfilePage.jsx`
- **INCLUDE** `frontend/src/components/AiChat.jsx`
- **INCLUDE** `frontend/src/components/CvExtractionPanel.jsx`
- **INCLUDE** `frontend/src/services/aiService.js`
- **INCLUDE** `backend/src/main/java/com/marketplace/config/JwtProperties.java`
- **INCLUDE** `backend/src/main/java/com/marketplace/ParttimeMarketplaceApplication.java` — giữ diff bootstrap đã duyệt
- **INCLUDE** `database/Initialize-ReleaseFoundation.ps1` — khởi tạo thủ công Admin đầu tiên, danh mục và địa điểm trên schema hiện hành
- **INCLUDE** `backend/src/main/resources/application.properties`
- **INCLUDE** `backend/src/main/resources/application-release.properties`
- **INCLUDE** `backend/src/test/java/com/marketplace/JwtExpirationConfigurationTest.java`
- **INCLUDE** `docker-compose.yml`
- **INCLUDE** `.env.example`
- **INCLUDE** `backend/.env.example`

### 7. `docs(test): cập nhật bằng chứng và hướng dẫn phát hành`

Sau các nhóm triển khai được duyệt. Dùng bằng chứng theo từng lượt, loại dữ liệu cá nhân.

- **INCLUDE** `README.md`
- **INCLUDE** `docs/RELEASE_CHECKLIST.md`
- **INCLUDE** `docs/testing/buoi08/TEST_RESULTS.md`
- **INCLUDE** `docs/testing/buoi08/BUG_LOG.md`
- **INCLUDE** `docs/testing/buoi08/EVIDENCE_GUIDE.md`
- **INCLUDE** `.gitignore`

**Danh sách nghiệm thu.** 52 đường dẫn INCLUDE gồm 51 đường dẫn đã duyệt để thử nghiệm và script dữ liệu nền mới. Từng tệp thừa hưởng lý do, phụ thuộc và điều kiện của nhóm đứng trên. Các hunk chia sẻ giữa nhóm vẫn cần duyệt riêng. 12 đường dẫn EXCLUDE ở bảng dưới giữ nguyên trên đĩa.

| EXCLUDE | Lý do |
|---|---|
| `docs/BUỔI 8 – KIỂM THỬ VÀ TINH CHỈNH SẢN PHẨM.docx` | Báo cáo học phần nội bộ. |
| `docs/Buoi01_ChuyenDeTotNghiep2.pdf`, `docs/Buoi02_ChuyenDeTotNghiep2.pdf`, `docs/Buoi03_ChuyenDeTotNghiep2.pdf`, `docs/Buoi04_ChuyenDeTotNghiep2.pdf`, `docs/Buoi05_ChuyenDeTotNghiep2.pdf` | Tài liệu học phần nội bộ, ngoài gói triển khai. |
| `docs/Buoi06_ChuyenDeTotNghiep2.pdf`, `docs/Buoi07_ChuyenDeTotNghiep2.pdf`, `docs/Buoi08_ChuyenDeTotNghiep2.pdf`, `docs/Buoi09_ChuyenDeTotNghiep2.pdf`, `docs/Buoi10_ChuyenDeTotNghiep2.pdf` | Tài liệu học phần nội bộ, ngoài gói triển khai. |
| `docs/ERD.png` | Ảnh tài liệu nội bộ. Nhóm FR-27 phát hành cùng schema và migration SQL. |

Giữ ngoài stage dotenv thật, secrets, Rules riêng tư, IDE, file tạm, dữ liệu cá nhân, dependencies và đầu ra build.

## Nghiệm thu tập tệp cuối

Snapshot nghiệm thu nằm tại `D:\Chuyên đề 2\CDTN2\cdtn2-Nhom5\backend\target\cdtn2-rc1-acceptance-4663040\snapshot`. Manifest `include-sha256.csv` nằm cùng cấp với thư mục snapshot. Đã xác minh đủ 52 hash khi chép vào snapshot và không có diff ngoài manifest so với bản xuất HEAD. Ban đầu snapshot ở thư mục tạm Windows. Chuyển sang thư mục build được ignore trong workspace với SHA-256 không đổi để tránh lỗi truy cập của Maven và esbuild. Checklist nguồn được cập nhật kết quả sau khi đóng băng snapshot.

1. Sau khi developer duyệt, xác nhận HEAD và manifest INCLUDE. Xuất HEAD `46630402b33b2f32e1f8c434c3537ed9ed6c97ad` bằng `git archive` vào thư mục tạm riêng. Chỉ chép đè các đường dẫn INCLUDE, dùng toàn bộ nội dung cho tệp chia hunk giữa nhiều nhóm. Không chép working tree nguyên trạng hoặc dùng reset, clean hay stash.
2. Trước build, lưu danh sách đường dẫn và SHA-256 của snapshot. So sánh với bản xuất HEAD để xác nhận mọi khác biệt được phép, tệp EXCLUDE giữ nguyên phần nền của HEAD nếu đã tracked và các EXCLUDE untracked không xuất hiện. Đối chiếu SHA ứng viên với snapshot đã kiểm thử trước khi phát hành.
3. Chạy suite H2 đầy đủ, hai suite MySQL trên đích đã xác minh, migration FR-27 từ schema cũ, `npm ci` và production build, khởi động profile release và `git diff --check`. Ghi kết quả riêng theo lượt, không cộng các lượt trùng.
4. Nếu Docker engine khả dụng, dùng project, volume và cổng test riêng. Kiểm tra hoặc loại xung đột từ các `container_name` cố định trước khi chạy. Ghi riêng Docker runtime smoke. `docker compose config` chỉ xác minh cấu hình.

## Smoke test thủ công

Chạy đúng 10 ca trên Docker RC1 tại `http://127.0.0.1:15173` theo [handoff Browser Smoke](RC1_DOCKER_BROWSER_SMOKE_HANDOFF.md). Cả 10 ca đang **NOT_VERIFIED**. Giữ bằng chứng API, Browser Smoke, AI mock và Gemini thật theo từng lượt kiểm thử.

## Release Notes dự thảo

- **Tổng quan.** CDTN2 hỗ trợ sinh viên VLU tìm việc part-time, cập nhật hồ sơ và ứng tuyển. Nhà tuyển dụng đăng tin và quản lý ứng viên. Admin quản trị tin và dữ liệu hệ thống. Ứng dụng có thông báo và đánh giá hai chiều.
- **Lỗi đã sửa.** FR-27 bảo toàn trạng thái trước khi ẩn. FR-12/FR-23 đồng bộ ứng tuyển và chốt tuyển bằng khóa Job. Sau khi tin FILLED, ứng tuyển trả `409 JOB_NOT_OPEN` mà không tạo đơn hoặc thông báo. Mapping JDBC `TINYINT` cho phép khởi động MySQL với Hibernate `validate`.
- **AI, nếu có trên SHA được duyệt.** Trích xuất CV PDF để hỗ trợ điền hồ sơ và chatbot tư vấn CV, phỏng vấn, việc làm part-time. Hai luồng đã được kiểm thử bằng mock, chưa có bằng chứng gọi Gemini thật.
- **Database và triển khai.** Migration FR-27 thêm `tbl_jobs.status_before_hidden`. Database mới dùng schema hiện hành. Database hiện có cần backup đã thử khôi phục, kiểm tra metadata và áp dụng migration trước backend mới. Tin ẩn cũ chưa rõ trạng thái gốc giữ HIDDEN, khôi phục trả 409. Xem hướng dẫn triển khai và khôi phục trong [README](../README.md).
- **Bằng chứng và giới hạn.** Migration và bảo toàn dữ liệu tổng hợp đạt trên MySQL 8.4.13. Hai suite MySQL đạt **7/7** với `validate`. Postman thủ công và nghiệm thu E2E đầy đủ 31 FR chưa có bằng chứng.

### Kết quả lượt chuẩn bị commit

| Phép kiểm | Kết quả |
|---|---|
| H2 trên working tree | **PASS** — 86 test, 0 failures, 0 errors, 0 skipped. Loại hai suite dành riêng cho MySQL. |
| React production build | **PASS** — Vite build trong 10,36 giây. |
| MySQL và migration | **PASS ở lượt trước** — 7/7 test MySQL và migration trên instance độc lập. Lượt chuẩn bị commit chỉ đọc bằng chứng đó. |
| Smoke trình duyệt | **NOT_VERIFIED** — Edge và Chrome đều báo `Access is denied` khi thử khởi chạy headless. Chưa chạy các luồng ứng dụng. |
| Tập tệp phát hành đã duyệt | **NOT_VERIFIED** — chưa có tập tệp được chốt hoặc SHA phát hành. Kết quả build và H2 trên working tree chưa thay thế kiểm thử trên nội dung sẽ commit. |

### Kết quả lượt khắc phục cấu hình

| Phép kiểm | Kết quả |
|---|---|
| Authentication, TTL, Gemini client và AI controller | **PASS** — 40 test, 0 failures, 0 errors, 0 skipped. Test mặc định xác nhận 7200 giây, test override xác nhận claims lệch 180 giây. Ca thiếu key kiểm tra 503 ở chat và CV, cùng dữ liệu hồ sơ giữ nguyên. |
| Profile `release` trên MySQL | **PASS** — backend khởi động trên MySQL 8.4.13 độc lập với Hibernate `validate`, không cấu hình Gemini key và dùng tài khoản DB chỉ có quyền đọc. `GET /api/v1/jobs` trả 200. Instance test đã dừng. |
| Docker Compose | **PASS cấu hình** — `config --quiet` đạt, render kiểm tra đúng 7200 giây mặc định và 180 giây khi override. Cảnh báo về thuộc tính `version` cũ. Chưa chạy container. |
| Tập tệp trình duyệt | Đủ 50 đường dẫn hiện có, staging trống. |
| Smoke thủ công và hồi quy đầy đủ trên tập tệp cuối | **NOT_VERIFIED** — vẫn chờ thực hiện. |

### Kết quả nghiệm thu snapshot 52 INCLUDE

| Hạng mục | Kết quả |
|---|---|
| Đối chiếu snapshot | **PASS**. 52/52 hash SHA-256 khớp khi đóng băng snapshot. 12 tệp EXCLUDE không được chép vào. |
| Backend H2 | **PASS**. 88 test, 88 đạt, 0 thất bại, 0 lỗi, 0 skipped. Hai suite MySQL được chạy riêng. |
| MySQL 8.4.13 | **PASS**. 7 test, 7 đạt, 0 thất bại, 0 lỗi, 0 skipped trên hai schema thử nghiệm. |
| Migration FR-27 | **PASS**. Bảo toàn 9 bản ghi mẫu gồm tin, đơn và thông báo. Metadata cột mới đúng, lượt kiểm tra kế nhận diện đã áp dụng và tìm đúng một tin HIDDEN cũ. |
| Database mới và chạy lại script | **PASS**. 8 ngành, 10 địa điểm, 1 Admin, 0 người dùng demo, 0 Job và 0 đơn. Lần chạy lại giữ nguyên dữ liệu và hash Admin. PowerShell cần `RemoteSigned` trong tiến trình chạy script cục bộ. |
| Khởi động profile release | **PASS**. MySQL validation bật. API danh sách việc làm và đăng nhập Admin đầu tiên đều thành công. Helper sinh hash ban đầu bị sai đầu vào khi dùng pipeline PowerShell, đã sửa cách truyền dữ liệu ở harness và xác minh lại bằng fixture mới. |
| Khởi động khi thiếu JWT secret | **PASS**. Spring báo không thể phân giải `JWT_SECRET` và API không lắng nghe. Lượt này Maven vẫn in `BUILD SUCCESS`, nên xác định readiness bằng log khởi động và phản hồi HTTP. |
| Frontend sạch | **FAIL**. `npm ci` thiếu tarball Vite trong cache và lần thử có truy cập registry dừng với lỗi npm. |
| React production build chẩn đoán | **PASS** trong 10,26 giây từ nội dung frontend của snapshot với dependencies có sẵn. Đối chiếu `package-lock.json` cho thấy 0 lệch phiên bản và 0 dependency bắt buộc bị thiếu. Đây là bằng chứng build chẩn đoán, cài sạch còn chờ. |
| Docker Compose config | **PASS**. `config --quiet` trả 0 với cấu hình tổng hợp. Compose cảnh báo thuộc tính `version` cũ. |
| Docker Runtime | **PASS** cho khởi động và HTTP ngày 24/11/2026. Xem bảng bằng chứng theo bước ở cuối checklist. |
| 10 ca Browser Smoke | **NOT_VERIFIED**. Chờ developer chạy trên Nginx của Docker RC1. |
| Gemini thật | **NOT_VERIFIED**. Tests AI dùng mock. |
| Kiểm tra diff | **PASS**. `git diff --check` trên nguồn đạt, staging trống. |

**NO-GO cho phát hành công khai.** Developer đã xác nhận `npm ci` và `npm run build` trên snapshot trả exit code 0. Docker Runtime đã khởi động và đạt kiểm tra HTTP. Còn chờ smoke trình duyệt, quyết định xử lý advisory production, xác minh lịch sử GitHub Release và duyệt danh sách commit. Khi phát hành, đối chiếu lại SHA ứng viên với snapshot đã kiểm thử.

## Đánh giá bảo mật dependency frontend

Phạm vi là frontend của snapshot 52 INCLUDE. Báo cáo `npm audit --json` do developer cung cấp ghi 4 package vulnerabilities, gồm 3 Moderate và 1 High. Production audit ghi 2 Moderate, 0 High và 0 Critical. Mục High là direct dependency `vite` tại `node_modules/vite`, range tổng hợp `<=6.4.3`, với GHSA-587h-7wmj-h5pm trong `via`. npm đề xuất `vite@8.3.8` và báo đây là thay đổi major. `npm ls` của developer xác nhận plugin React `4.7.0` và các phiên bản dưới đây.

| Package | Khai báo | Phiên bản khóa | Quan hệ |
|---|---|---|---|
| `vite` | `^5.2.0` | `5.4.21` | Direct, devDependency |
| `esbuild` | Bởi Vite: `^0.21.3` | `0.21.5` | Transitive, dev |
| `react-router-dom` | `^6.22.3` | `6.30.6` | Direct, production |
| `react-router` | Bởi React Router DOM: `6.30.6` | `6.30.6` | Transitive, production |

### GHSA-67mh-4wv8-2f99 — esbuild dev server

- **Moderate.** Phiên bản bị ảnh hưởng `<=0.24.2`, bản vá từ `0.25.0`. Điều kiện là chạy HTTP dev server của esbuild và trình duyệt có thể truy cập từ origin khác. Loopback riêng vẫn có rủi ro nếu đang dùng chính server esbuild bị ảnh hưởng. [Advisory](https://github.com/advisories/GHSA-67mh-4wv8-2f99)
- **NOT_APPLICABLE** với đường chạy đã rà. `frontend/package.json:7–9` gọi Vite, không thấy API serve của esbuild. `frontend/vite.config.js:6–13` đặt cổng 5173 và proxy API, không override host/CORS. Vite mặc định bind localhost và Vite 5.4.21 có middleware CORS riêng. `frontend/Dockerfile:11–20` build rồi chỉ đưa `dist` sang Nginx. Cổng 5173 của Compose publish Nginx. Chưa xác minh cờ CLI ngoài repo. Developer đã xác nhận Nginx Docker phục vụ frontend qua cổng 15173. [Vite server options](https://v5.vite.dev/config/server-options#server-host), [Vite 5.4.21 server](https://raw.githubusercontent.com/vitejs/vite/v5.4.21/packages/vite/src/node/server/index.ts)
- Giữ dev server trên loopback và dùng Nginx static khi phát hành. Advisory này không tự chặn bản static. `esbuild@0.25.0` nằm ngoài range khóa hiện tại, nên đánh giá Vite 6.4 có hỗ trợ bảo mật trước khi cân nhắc Vite 8. Manifest Vite 6.4.3 dùng `esbuild ^0.25.0`; chọn patch cụ thể sau khi xác minh mục High và audit ứng viên. Tránh override esbuild ngoài range của Vite hiện tại. [Vite supported versions](https://vite.dev/releases), [Vite 6.4.3 manifest](https://raw.githubusercontent.com/vitejs/vite/v6.4.3/packages/vite/package.json)

### GHSA-wrjc-x8rr-h8h6 — React Router open redirect

- **Moderate.** Phiên bản bị ảnh hưởng `>=6.0.0, <7.18.0`, bản vá từ `7.18.0`. Điều kiện là đường dẫn không đáng tin cậy được đưa vào cơ chế điều hướng và có thể dẫn ra ngoài dự kiến. Không có bản vá v6 công bố cho advisory này. [Advisory](https://github.com/advisories/GHSA-wrjc-x8rr-h8h6)
- **NOT_APPLICABLE theo đường điều hướng đã rà tĩnh.** `frontend/src/App.jsx:16–36` dùng đích cố định cho route guards. `frontend/src/pages/LoginPage.jsx:19–41` chỉ dùng state để điền email và thông báo, sau đó điều hướng theo vai trò. `frontend/src/components/Navbar.jsx:33–38` đưa đăng xuất về `/login`. Chưa thấy `window.location`, search params, `returnUrl` hoặc `next` cung cấp cả đích điều hướng.
- `frontend/src/pages/JobFormPage.jsx:112–117`, `frontend/src/components/NotificationBell.jsx:119–121` và `frontend/src/pages/ProfilePage.jsx:216–218` chèn ID vào tiền tố nội bộ. Ô tra cứu hồ sơ là input số, nhưng handler chỉ kiểm tra chuỗi rỗng. Giữ tiền tố nội bộ và cân nhắc xác thực ID nguyên dương tại handler nếu developer duyệt hardening. Chưa chạy smoke điều hướng. Advisory này không tự chặn release theo bằng chứng tĩnh hiện có.

### GHSA-337j-9hxr-rhxg — React Router SSR hydration

- **Moderate.** Phiên bản bị ảnh hưởng `>=6.4.0, <7.18.0`, bản vá từ `7.18.0`. Cần Framework/Data Mode có SSR và hydration, cùng đường cho input ảnh hưởng dữ liệu lỗi SSR được giải tuần tự ở client. Không có bản vá v6 công bố. [Advisory](https://github.com/advisories/GHSA-337j-9hxr-rhxg)
- **NOT_APPLICABLE.** `frontend/index.html` có root rỗng, `frontend/src/main.jsx:8–10` dùng `createRoot` và `BrowserRouter` ở Declarative Mode. Không thấy server renderer, `hydrateRoot` hoặc hydration data. Giữ CSR và đánh giá lại nếu đưa SSR vào phạm vi. Advisory này không tự chặn release.

Với cả hai advisory React Router, ứng viên ít thay đổi major nhất là `react-router-dom@7.18.6` cùng phiên bản `react-router` đi kèm. Giữ Declarative Mode, kiểm tra Node 20 trở lên và chạy lại route guards, login/logout, đích theo ID và deep link Nginx nếu developer duyệt nâng cấp. [React Router security policy](https://github.com/remix-run/react-router/security), [Manifest 7.18.6](https://raw.githubusercontent.com/remix-run/react-router/react-router@7.18.6/packages/react-router-dom/package.json)

### Vite High và các advisory liên quan

`frontend/vite.config.js:4–13` dùng plugin React, proxy `/api` và không mở `host`, override CORS hoặc dùng custom middleware. `frontend/package.json:7–9` chạy Vite dev khi gọi `npm run dev`. Vite 5.4.21 tự đăng ký middleware mở editor, nên rủi ro Windows vẫn cần đánh giá dù dự án không khai báo plugin mở editor riêng. [Mã nguồn Vite 5.4.21](https://github.com/vitejs/vite/blob/v5.4.21/packages/vite/src/node/server/index.ts#L860)

| Advisory | Điều kiện và phạm vi trên CDTN2 | Vá trên Vite 6 |
|---|---|---|
| [GHSA-587h-7wmj-h5pm](https://github.com/advisories/GHSA-587h-7wmj-h5pm), **High**, CWE-77 | **AFFECTED khi chạy Vite dev trên Windows.** Kiểm tra tồn tại tệp của middleware editor có thể bị vượt. Tác động command injection còn phụ thuộc khả năng tiếp cận middleware và đường editor/shell. Chưa tái hiện khai thác. | 6.4.4, launch-editor 2.14.2 |
| [GHSA-698v-4r3x-3vcv](https://github.com/advisories/GHSA-698v-4r3x-3vcv), Moderate | **NEEDS_VERIFICATION** trên Windows dev. Liên quan xử lý đối số `cmd.exe` với điều kiện về tên tệp và dữ liệu môi trường hoặc NTFS có thể bị chi phối. GHSA High làm mất một rào cản của chuỗi này. | 6.4.4 |
| [GHSA-v6wh-96g9-6wx3](https://github.com/advisories/GHSA-v6wh-96g9-6wx3), Moderate | **NEEDS_VERIFICATION** trên Windows dev. Cần middleware nhận request, NTLM khả dụng và SMB outbound. Bind loopback chưa loại trừ request từ trình duyệt cục bộ. | 6.4.3 |
| [GHSA-r825-w8mm-5pxw](https://github.com/advisories/GHSA-r825-w8mm-5pxw), Moderate | **NEEDS_VERIFICATION** với WSL. Upstream yêu cầu WSL cho đường Vite, editor thuộc nhóm bị ảnh hưởng và khả năng đặt tên tệp trong workspace. | 6.4.4 |
| [GHSA-4w7w-66w2-5vf9](https://github.com/advisories/GHSA-4w7w-66w2-5vf9), Moderate | **NOT_APPLICABLE** theo cấu hình repo. Cần dev server mở mạng và có source map nhạy cảm với đường dẫn có thể đoán. Đánh giá lại nếu mở mạng hay tunnel. | 6.4.2 |
| [GHSA-fx2h-pf6j-xcff](https://github.com/advisories/GHSA-fx2h-pf6j-xcff), Moderate | **NOT_APPLICABLE** theo cấu hình repo. Cần Windows hoặc filesystem phù hợp, tệp nhạy cảm trong vùng phục vụ và dev server mở mạng. | 6.4.3 |
| [GHSA-rq7h-c2jc-7f22](https://github.com/advisories/GHSA-rq7h-c2jc-7f22), Moderate | **NOT_APPLICABLE** theo cấu hình repo. Cần dev server ngoài Windows, mở mạng và import trùng đường dẫn tệp khả đọc trên host. | 6.4.4 |
| [GHSA-9jrq-w75r-8gcw](https://github.com/advisories/GHSA-9jrq-w75r-8gcw), Low | **NOT_APPLICABLE**. SPA mặc định dùng module entry ngoài. Không có custom middleware truyền URL nguyên gốc vào `transformIndexHtml` với inline module. | 6.4.4 |

**Mốc vá cho tập advisory đã cung cấp:** Vite **6.4.4**, **7.3.7** hoặc **8.3.3** trên các nhánh tương ứng. Vite 6.4.3 vẫn bị High. Vite 6.4.4 dùng `esbuild ^0.25.0` và `launch-editor-middleware ^2.14.2`, là ứng viên ít đổi major nhất. Chỉ chọn phiên bản sau khi developer duyệt và audit lại lockfile ứng viên, đối chiếu peer range plugin React và build. Các advisory React Router ở runtime production xử lý riêng. [Manifest Vite 6.4.4](https://raw.githubusercontent.com/vitejs/vite/v6.4.4/packages/vite/package.json), [Manifest Vite 8.3.8](https://raw.githubusercontent.com/vitejs/vite/v8.3.8/packages/vite/package.json)

| Môi trường | Quyết định |
|---|---|
| Development Windows | **NO-GO chạy Vite dev của RC1 để nghiệm thu.** Dùng Nginx static thay thế. Tránh mở LAN/tunnel và dùng dữ liệu thật. Loopback là một lớp giảm thiểu, không xử lý High. |
| Build-time | Có thể build Linux cô lập với nguồn đã đối chiếu. Dockerfile chỉ chạy `npm ci` và `vite build` ở build stage. Context sạch và frontend không nhận secrets. |
| Nghiệm thu nội bộ RC1 | Có thể trình **chấp nhận rủi ro có điều kiện** với Docker Runtime đã đạt kiểm tra HTTP, Nginx static, loopback, dữ liệu tổng hợp và Gemini tắt. Quyết định thuộc developer. |
| Production công khai | **NO-GO** vì Browser Smoke còn thiếu và hai advisory production cần quyết định riêng. Kiến trúc Nginx static giảm phạm vi Vite nhưng không thay thế bằng chứng nghiệm thu. |

## Docker Runtime RC1 cách ly

Developer chạy trực tiếp ngày **24/11/2026** trên project `cdtn2-rc1-test`. Docker dùng MySQL 8.0 theo Compose gốc và volume riêng `cdtn2-rc1-test_mysql_data`. Kết quả integration MySQL 8.4.13 thuộc lượt nghiệm thu riêng.

| Hạng mục | Bằng chứng và trạng thái |
|---|---|
| Action Prepare | **PASS**. Exit code 0, build context SHA-256 khớp 145/145. Cấu hình smoke publish loopback, dùng schema-only, profile `release` và để trống Gemini key. |
| Action Run và Status | **PASS** theo báo cáo developer. Run exit code 0. Backend và frontend running, MySQL running healthy. Hai container Smart CRM vẫn running healthy. |
| Nginx | **PASS**. `GET http://127.0.0.1:15173/` trả 200. |
| API công khai và proxy | **PASS**. `GET /api/v1/jobs` qua backend `127.0.0.1:18084` và Nginx `127.0.0.1:15173` trả 200 với `success=true`, `content=[]`, `totalElements=0`. |
| Backend release và MySQL | **PASS** cho khởi động. Profile `release` active, HikariPool khởi tạo xong, JPA EntityManagerFactory khởi tạo và Tomcat đã chạy sau lượt startup 14,72 giây. Log được cung cấp chưa thấy lỗi kết nối hoặc schema validation. MySQL publish `127.0.0.1:33384`. |
| Build hai image | **NOT_VERIFIED** theo từng bước. Exit code 0 và trạng thái container phù hợp với trình tự runner. Còn thiếu hai marker build riêng. |
| Schema-only, dữ liệu nền và vắng dữ liệu demo | **NOT_VERIFIED** theo từng bước. Cần marker schema-only và foundation từ đúng lượt chạy. Danh sách việc công khai rỗng chỉ xác nhận kết quả truy vấn đó. |
| Admin Login qua Nginx | **NOT_VERIFIED**. Cần marker `Admin login through Nginx PASS` hoặc bằng chứng HTTP đã che thông tin xác thực, cho thấy login trả role ADMIN. |
| Quét log container theo runner | **NOT_VERIFIED** theo từng bước. Cần marker `Container log error scan PASS`. |
| 10 ca Browser Smoke | **NOT_VERIFIED**. Ca đăng nhập qua trình duyệt cần bằng chứng riêng. |

Runtime ghi Spring Boot 3.4.1, Java 17.0.21.1, Hibernate ORM 6.6.4.Final, MySQL 8.0.46 và Nginx 1.27.5.

Runner `backend/target/cdtn2-rc1-docker-smoke/Invoke-Cdtn2DockerSmoke.ps1` phát marker ra console. Chưa tìm thấy transcript hoặc báo cáo riêng trong thư mục Docker smoke. Theo mã, `Run` build cả hai image, kiểm metadata `YES:NULL` của `status_before_hidden` và số đếm trước/sau foundation từ `0:0:0:0:0:0` thành `8:10:1:0:0:0` theo thứ tự ngành, địa điểm, Admin, người dùng ngoài Admin, Job và đơn. Runner yêu cầu role ADMIN từ JSON login và quét tối đa 200 dòng log mỗi dịch vụ. Nếu developer còn đầu ra gốc, đối chiếu marker theo bước từ đúng lượt chạy. Giữ runtime hiện tại cho Browser Smoke.

Hai cảnh báo được ghi nhận gồm Commons Logging discovery với `spring-jcl` và fallback `InMemoryUserDetailsManager` sinh mật khẩu. Rà tĩnh snapshot cho thấy chain dùng JWT stateless và không bật HTTP Basic hoặc Form Login. Chưa có bằng chứng fallback xác thực được vào API. Xem [đánh giá Security và lệnh xác minh](RC1_DOCKER_BROWSER_SMOKE_HANDOFF.md#cảnh-báo-spring-security).
