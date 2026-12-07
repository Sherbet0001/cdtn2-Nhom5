# Hướng dẫn chụp minh chứng kiểm thử Buổi 8

Tài liệu Buổi 8 yêu cầu các hình 9.1–9.8. Hướng dẫn dưới đây phân biệt kết quả có test tự động, thao tác API bằng Postman và trạng thái Git hiện tại. Chỉ chụp màn hình từ kết quả thực tế; không dùng ảnh minh họa thay kết quả.

## Chuẩn bị môi trường an toàn

Project Maven nằm tại `D:\Chuyên đề 2\CDTN2\cdtn2-Nhom5\backend` (thư mục chứa `pom.xml`). Lệnh `spring-boot:run` phải được chạy với project này; nếu chạy ở `D:\Chuyên đề 2\CDTN2` thì Maven không tìm thấy cấu hình plugin Spring Boot.

Mở hai terminal. Trong mỗi terminal, chuyển đến đúng thư mục trước:

```powershell
Set-Location 'D:\Chuyên đề 2\CDTN2\cdtn2-Nhom5\backend'
```

Dùng H2 in-memory để không ghi vào MySQL:

**Terminal 1 — chạy Backend local với profile H2:**

```powershell
mvn "-Dspring-boot.run.profiles=h2" spring-boot:run
```

Nếu `mvn` không nằm trong PATH trên máy phát triển hiện tại, có thể dùng Maven đã có trong cache:

```powershell
& 'C:\Users\kahdi\.m2\wrapper\dists\apache-maven-3.9.5-bin\2adeog8mj13csp1uusqnc1f2mo\apache-maven-3.9.5\bin\mvn.cmd' '-Dmaven.repo.local=C:\Users\kahdi\.m2\repository' '-Dspring-boot.run.profiles=h2' spring-boot:run
```

Hoặc chạy từ bất kỳ thư mục nào bằng cách chỉ định rõ `pom.xml`:

```powershell
& 'C:\Users\kahdi\.m2\wrapper\dists\apache-maven-3.9.5-bin\2adeog8mj13csp1uusqnc1f2mo\apache-maven-3.9.5\bin\mvn.cmd' -f 'D:\Chuyên đề 2\CDTN2\cdtn2-Nhom5\backend\pom.xml' '-Dmaven.repo.local=C:\Users\kahdi\.m2\repository' '-Dspring-boot.run.profiles=h2' spring-boot:run
```

Chờ log báo ứng dụng khởi động thành công và H2 được kết nối. Để Postman gọi API, mở `http://localhost:8080`. Không bật profile `mysql` và không nhập thông tin MySQL thật.

**Terminal 2 — lệnh Maven:** mở tại `backend` như trên. Nếu bạn muốn chạy Maven từ thư mục khác, thêm `-f 'D:\Chuyên đề 2\CDTN2\cdtn2-Nhom5\backend\pom.xml'` sau `mvn.cmd` trong các lệnh test. Các lệnh test bên dưới dùng H2 theo test properties. Nếu `mvn` chưa có trong PATH, khai báo hàm này một lần trong PowerShell sau khi đã `Set-Location` đến `backend`:

```powershell
$mavenExe = 'C:\Users\kahdi\.m2\wrapper\dists\apache-maven-3.9.5-bin\2adeog8mj13csp1uusqnc1f2mo\apache-maven-3.9.5\bin\mvn.cmd'
function mvn { & $mavenExe '-Dmaven.repo.local=C:\Users\kahdi\.m2\repository' @args }
```

Các lệnh test tự ghi kết quả Surefire vào `target/surefire-reports`. Chụp màn hình sau khi lệnh hoàn tất, có dòng tổng kết test hoặc response HTTP cần minh chứng.

Trong Postman, đặt `baseUrl` thành `http://localhost:8080/api/v1`. Tài khoản demo local được seed trong H2: EMPLOYER `hr@cafegocpho.vn`, STUDENT `sv1@vanlanguni.vn` / `sv2@vanlanguni.vn`, mật khẩu `Abc@12345`. Dùng chúng chỉ với ứng dụng local H2.

## Hình 9.1 — Kết quả chạy JUnit 5

Trong workspace hiện không có Unit Test độc lập dùng Mockito; các test JUnit hiện có là Spring Boot Integration Tests. Vì vậy không ghi hình này là Unit Test nếu chụp từ các lớp hiện tại.

Để cung cấp ảnh chạy JUnit thực tế, chạy nhóm test FR-23:

```powershell
mvn "-Dtest=Sprint4WorkflowIntegrationTests#changeJobStatus_FR23_openToFilledBeforeSlotsReached_returnsConflict+changeJobStatus_FR23_openToFilledWhenSlotsExactlyAccepted_succeeds+changeJobStatus_FR23_openToFilledWhenAcceptedExceedsSlots_returnsConflict+changeJobStatus_FR23_invalidTransitionsAndTerminalStates_returns409Conflict" test
```

Trong IntelliJ, có thể mở `Sprint4WorkflowIntegrationTests.java`, bấm biểu tượng chạy cạnh class/method hoặc chạy Maven command trên. Ảnh phải cho thấy test runner và kết quả thực tế.

**Chú thích trung thực đề xuất:** “JUnit 5/Spring Boot Integration Tests cho quy tắc FR-23; repository hiện chưa có Unit Test độc lập.”

## Hình 9.2 — Tạo tin hợp lệ trên Postman

1. Gọi `POST {{baseUrl}}/auth/login` với body `{"email":"hr@cafegocpho.vn","password":"Abc@12345"}`; lưu `accessToken` vào biến `employerToken`.
2. Gọi `POST {{baseUrl}}/jobs`, header `Authorization: Bearer {{employerToken}}`, body:

```json
{
  "title": "Minh chứng Buổi 8 - Nhân viên part-time",
  "description": "Tin kiểm thử tạo mới trên H2 in-memory.",
  "categoryId": 1,
  "locationId": 1,
  "salaryMin": 25000,
  "salaryMax": 35000,
  "salaryUnit": "HOUR",
  "workSchedule": "Ca tối linh hoạt",
  "startDate": "2026-12-01",
  "endDate": "2026-12-31",
  "slots": 1
}
```

Chụp Postman có request, response status `201 Created` và response data chứa job mới ở trạng thái `OPEN`.

**Chú thích:** “EMPLOYER tạo tin hợp lệ qua API; tin được lưu với trạng thái OPEN.”

## Hình 9.3 — Tạo tin thiếu tiêu đề

Giữ token EMPLOYER. Gọi lại `POST {{baseUrl}}/jobs` với body như Hình 9.2 nhưng bỏ trường `title` (không gửi title hoặc gửi chuỗi rỗng). Kỳ vọng API trả `400 Bad Request`.

Có thể chạy thêm test tự động hiện có:

```powershell
mvn "-Dtest=JobAndApplicationIntegrationTests#createJob_FR17_missingTitle_returnsBadRequestAndDoesNotPersist" test
```

Chụp riêng response Postman thể hiện status HTTP và lỗi validation. Nếu cần chứng minh database không có bản ghi mới, chỉ kiểm tra H2 local; không truy vấn MySQL.

**Chú thích:** “API từ chối tạo tin khi thiếu title với HTTP 400.”

## Hình 9.4 — Từ chối ứng tuyển vào tin CLOSED

Workspace hiện chưa có test method riêng cho apply vào tin CLOSED. Dùng Postman theo chuỗi dưới đây trên H2 local; lấy `jobId` từ response tạo tin của Hình 9.2 hoặc tạo tin thử nghiệm mới:

1. Đăng nhập STUDENT qua `POST {{baseUrl}}/auth/login` với `sv1@vanlanguni.vn` / `Abc@12345`; lưu token thành `studentToken`.
2. Đóng tin của Hình 9.2 bằng `PATCH {{baseUrl}}/jobs/{{jobId}}/status`, header EMPLOYER, body `{"status":"CLOSED"}`. Kỳ vọng `200 OK`, trạng thái `CLOSED`.
3. Gọi `POST {{baseUrl}}/jobs/{{jobId}}/applications`, header STUDENT, body `{"coverLetter":"Ứng tuyển kiểm thử tin CLOSED."}`. Kỳ vọng `409 Conflict` với lỗi `JOB_NOT_OPEN`.

Chụp request ứng tuyển và response 409. Không dùng một tin đã CLOSED từ MySQL hoặc dữ liệu dùng thật.

**Chú thích:** “Sinh viên bị từ chối ứng tuyển vào tin CLOSED; API trả HTTP 409 JOB_NOT_OPEN.”

## Hình 9.5 — Cập nhật trạng thái công việc sang COMPLETED

Để đáp ứng điều kiện FR-23, số hồ sơ ACCEPTED phải bằng `slots`. Nên tạo luồng mới bằng Postman với tin `slots=1`, sau đó:

1. STUDENT ứng tuyển vào tin OPEN.
2. EMPLOYER duyệt đúng hồ sơ đó sang `ACCEPTED`.
3. EMPLOYER gọi `PATCH /jobs/{{jobId}}/status` với `{"status":"FILLED"}`.
4. EMPLOYER gọi tiếp endpoint với `{"status":"COMPLETED"}`.

Chụp response của bước cuối, hiển thị HTTP 200 và trạng thái `COMPLETED`. Bộ Postman Sprint 4 hiện có request chuyển FILLED → COMPLETED nhưng dùng jobId cố định `1`; nên thay bằng jobId của luồng H2 vừa tạo để tránh phụ thuộc trạng thái seed.

Test đầu-cuối sẵn có có thể chạy bằng lệnh:

```powershell
mvn "-Dtest=Sprint4WorkflowIntegrationTests#fullWorkflow_FR23_FR15_FR24_FR13_FR06_endToEndLifecycle_succeeds" test
```

**Chú thích:** “Nhà tuyển dụng chuyển tin từ FILLED sang COMPLETED sau khi đủ hồ sơ ACCEPTED.”

## Hình 9.6 — Đánh giá sau khi công việc hoàn thành

Tiếp tục job có trạng thái COMPLETED ở Hình 9.5. Tạo đánh giá hai chiều qua `POST {{baseUrl}}/jobs/{{jobId}}/reviews`:

- STUDENT đánh giá EMPLOYER: body dùng `revieweeId` của employer, `rating` 1–5 và `comment`.
- EMPLOYER đánh giá STUDENT: body dùng `revieweeId` của student.

Dùng token đúng vai trò ở từng request. Chụp mỗi response `201 Created` có `reviewerId`, `revieweeId`, `rating` phù hợp. Không gửi lại request nếu muốn ảnh thể hiện tạo mới; đánh giá trùng có thể bị từ chối.

**Chú thích:** “Hai bên gửi đánh giá hợp lệ sau khi trạng thái công việc là COMPLETED.”

## Hình 9.7 — Kiểm thử hồi quy sau sửa FR-23

Chạy bốn test FR-23 tập trung bằng Maven (cùng lệnh tại Hình 9.1), sau đó chạy cả suite Sprint 4:

```powershell
mvn "-Dtest=Sprint4WorkflowIntegrationTests" test
```

Cuối cùng chạy năm suite H2 đã dùng để xác nhận tổng 39 test:

```powershell
mvn "-Dtest=AuthAndProfileIntegrationTests,JobAndApplicationIntegrationTests,Sprint4WorkflowIntegrationTests,Sprint5AdminIntegrationTests,ParttimeMarketplaceApplicationTests" test
```

Chụp cửa sổ terminal thể hiện `Tests run: 39, Failures: 0, Errors: 0, Skipped: 0` và `BUILD SUCCESS`. Tổng này là 15 + 9 + 10 + 4 + 1 theo năm Surefire XML. Không cộng XML MySQL cũ (1 test SKIPPED) vào kết quả H2.

**Chú thích:** “Kiểm thử hồi quy sau sửa FR-23: năm suite trên H2 đạt 39/39 PASS.”

## Hình 9.8 — Lịch sử thay đổi trên Git

Tại thời điểm soạn hướng dẫn, thay đổi FR-23 đang nằm trong working tree, chưa phải commit. Vì vậy không thể chụp GitHub commit history để chứng minh commit sửa lỗi đã được tạo.

Có thể chụp trạng thái local trung thực trong IntelliJ **Git tool window → Local Changes** hoặc chạy:

```powershell
git status --short
git diff -- backend/src/main/java/com/marketplace/services/JobService.java backend/src/test/java/com/marketplace/Sprint4WorkflowIntegrationTests.java
```

Chú thích ảnh là “Thay đổi FR-23 trong working tree, chưa commit”; không gọi ảnh này là lịch sử commit. Nếu nhóm tự tạo commit sau khi rà soát, có thể chụp commit thực tế bằng:

```powershell
git log -1 --oneline
git show --stat --oneline HEAD
```

Chỉ dùng hai lệnh sau làm minh chứng commit nếu commit hiển thị thực sự chứa thay đổi FR-23. Không cần push chỉ để chụp ảnh.

## Số liệu trước sửa và ảnh lưu vào Word

Surefire XML trước sửa 36/37 không còn trong workspace. Có thể ghi số liệu lịch sử đã ghi nhận, kèm giới hạn này; không chụp kết quả sau sửa rồi chú thích là trước sửa. Ảnh trước sửa chỉ được dùng nếu nhóm còn bản chụp thật từ lượt chạy đó.

Chụp ảnh theo thứ tự Hình 9.1 đến Hình 9.8. Lưu ảnh thật (ví dụ `09-01-junit-fr23.png`, `09-02-postman-create-job.png`, …, `09-08-git-status.png`) vào thư mục riêng như `docs/testing/buoi08/screenshots/`; tạo thư mục khi đã có ảnh cần lưu. Đưa từng ảnh vào mục “Minh chứng kết quả kiểm thử” trong Word và đặt chú thích tương ứng. Nếu thiếu Unit Test độc lập hoặc commit FR-23, ghi đó là giới hạn/chưa có minh chứng, không thay bằng ảnh giả.
