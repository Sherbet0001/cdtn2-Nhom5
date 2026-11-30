# Handoff Browser Smoke RC1 trên Docker

Dùng Chrome hoặc Edge tại `http://127.0.0.1:15173` trên project đang chạy `cdtn2-rc1-test`. Dùng các phiên riêng hoặc đăng xuất khi đổi vai trò. Backend trực tiếp ở cổng 18084. Database fixture là `cdtn2_docker_smoke_test` trên MySQL 8.0 Docker, publish loopback cổng 33384. Trong lượt này chỉ dùng Nginx của Docker và database đó. Không dùng Vite development server, database demo hoặc MYSQL84.

## Xác nhận database và chuẩn bị tài khoản

Chạy từ repository nguồn. Kiểm tra Docker Engine, container theo nhãn project và service, cổng publish và volume trước khi truy vấn hoặc đặt fixture.

```powershell
$engine = @('--host', 'npipe:////./pipe/dockerDesktopLinuxEngine')
$ids = @(docker @engine ps --filter label=com.docker.compose.project=cdtn2-rc1-test --filter label=com.docker.compose.service=mysql --format '{{.ID}}')
if ($LASTEXITCODE -ne 0 -or $ids.Count -ne 1) { throw 'Cần đúng một MySQL container của project RC1' }
$mysqlId = $ids[0]
$port = docker @engine port $mysqlId 3306/tcp
if ($LASTEXITCODE -ne 0 -or $port -ne '127.0.0.1:33384') { throw 'Sai cổng Docker MySQL' }
$volume = docker @engine inspect --format '{{range .Mounts}}{{if eq .Destination "/var/lib/mysql"}}{{.Name}}{{end}}{{end}}' $mysqlId
if ($LASTEXITCODE -ne 0 -or $volume -ne 'cdtn2-rc1-test_mysql_data') { throw 'Sai volume Docker MySQL' }

function Invoke-SmokeSql([string]$Sql) {
    $Sql | docker @engine exec -i $mysqlId sh -c 'export MYSQL_PWD; MYSQL_PWD=$(printenv MYSQL_PASSWORD); exec mysql --protocol=TCP -h 127.0.0.1 -u cdtn2_smoke --database=cdtn2_docker_smoke_test --batch --skip-column-names'
    if ($LASTEXITCODE -ne 0) { throw 'Truy vấn Docker MySQL thất bại' }
}
$target = Invoke-SmokeSql "SELECT CONCAT(VERSION(), ':', DATABASE(), ':', @@port);"
if ($target -notmatch '^8\.0\.[^:]+:cdtn2_docker_smoke_test:3306$') { throw 'Sai phiên bản hoặc schema Docker' }

Invoke-SmokeSql "SELECT (SELECT COUNT(*) FROM tbl_categories), (SELECT COUNT(*) FROM tbl_locations), (SELECT COUNT(*) FROM tbl_users WHERE role='ADMIN'), (SELECT COUNT(*) FROM tbl_users WHERE role<>'ADMIN'), (SELECT COUNT(*) FROM tbl_jobs), (SELECT COUNT(*) FROM tbl_applications);"
Invoke-SmokeSql "SELECT id,email,status FROM tbl_users WHERE role='ADMIN';"
```

Lưu số đếm trước fixture theo thứ tự ngành, địa điểm, Admin, người dùng ngoài Admin, tin và đơn. Đây là bằng chứng trạng thái hiện tại. Marker của runner trong [checklist](RELEASE_CHECKLIST.md#docker-runtime-rc1-cách-ly) là bằng chứng cho thời điểm Action Run.

Admin của runner có email `admin@docker-smoke.invalid`. Runner tạo mật khẩu ngẫu nhiên trong tiến trình Run, dùng nó cho HTTP login và lưu BCrypt trong database. Có thể dùng thông tin đăng nhập nếu developer đã lưu riêng. Nếu mật khẩu ban đầu không còn, đặt mật khẩu mới cho đúng hàng Admin tổng hợp. Lệnh dưới đây tái sử dụng Java helper và classpath của runner. Chạy ngoài phiên ghi transcript, nhập mật khẩu mới qua prompt kín và lưu riêng cho ca trình duyệt.

```powershell
$adminId = [long](Read-Host 'ID của Admin tổng hợp ACTIVE vừa tra')
$identity = Invoke-SmokeSql "SELECT COUNT(*) FROM tbl_users WHERE id=$adminId AND email='admin@docker-smoke.invalid' AND role='ADMIN' AND status='ACTIVE';"
if ($identity -ne '1') { throw 'Sai tài khoản Admin tổng hợp' }

$cache = 'backend/target/maven-audit-cache/org/springframework'
$crypto = Get-ChildItem $cache -Recurse -Filter 'spring-security-crypto-6.4.2.jar' | Select-Object -First 1
$jcl = Get-ChildItem $cache -Recurse -Filter 'spring-jcl-6.2.1.jar' | Select-Object -First 1
$helper = 'backend/target/cdtn2-rc1-docker-smoke/FixtureHash.java'
if (!$crypto -or !$jcl -or !(Test-Path $helper)) { throw 'Thiếu BCrypt helper hoặc classpath của runner' }
$admin = Get-Credential -UserName 'admin@docker-smoke.invalid' -Message 'Nhập mật khẩu mới cho Admin tổng hợp'
if ($admin.UserName -ne 'admin@docker-smoke.invalid') { throw 'Sai email Admin tổng hợp' }
try {
    $env:CDTN2_DOCKER_ADMIN_FIXTURE = $admin.GetNetworkCredential().Password
    $hash = & java.exe -cp "$($crypto.FullName);$($jcl.FullName)" $helper
    if ($LASTEXITCODE -ne 0 -or $hash -cnotmatch '^\$2[aby]\$\d{2}\$[./A-Za-z0-9]{53}$') { throw 'BCrypt không hợp lệ' }
    $changed = Invoke-SmokeSql @"
START TRANSACTION;
UPDATE tbl_users SET password_hash='$hash'
WHERE id=$adminId AND email='admin@docker-smoke.invalid' AND role='ADMIN' AND status='ACTIVE';
SET @changed = ROW_COUNT();
SET @finish = IF(@changed = 1, 'COMMIT', 'ROLLBACK');
PREPARE finish_admin FROM @finish;
EXECUTE finish_admin;
DEALLOCATE PREPARE finish_admin;
SELECT @changed;
"@
    if ($changed -ne '1') { throw 'Reset Admin không cập nhật đúng một hàng' }
} finally {
    Remove-Item Env:CDTN2_DOCKER_ADMIN_FIXTURE -ErrorAction SilentlyContinue
    Remove-Variable admin, hash -ErrorAction SilentlyContinue
}
```

Đăng nhập Admin ở `/login` để xác nhận trước khi tạo fixture. Chỉ ghi HTTP status, vai trò ADMIN và URL đích `/admin`.

## Fixture chức năng

- Dùng `/register` để tạo `student1@docker-smoke.invalid`, `student2@docker-smoke.invalid` và `employer@docker-smoke.invalid`. Điền CV văn bản tổng hợp cho từng sinh viên tại `/profile`. Nếu tài khoản tổng hợp đã tồn tại và không còn mật khẩu, dùng email mới có hậu tố lượt chạy và cập nhật email tương ứng trong lệnh kiểm thử.
- Employer dùng `/employer/jobs/new` để tạo bốn tin có tiền tố tổng hợp riêng cho lượt chạy. Tin A có một slot để nộp, duyệt, chốt và hoàn thành. Tin B có hai slot, giữ trống để thử chốt khi thiếu. Tin C dùng để mô phỏng HIDDEN cũ. Tin D có một slot, cho Student 1 nộp và employer duyệt nhưng giữ OPEN cho ca FR-27. Chọn ngành và địa điểm nền sẵn có, điền các trường bắt buộc và ghi ID mỗi tin. Tạo và duyệt D sau khi thu bằng chứng ca 2–5 để dễ đối chiếu thông báo của A.
- Với C, ghi lại ID sau khi tạo, dùng Admin ẩn tin và xác nhận trạng thái HIDDEN. Sau đó mô phỏng bản ghi cũ trên đúng fixture. Chạy cùng phiên PowerShell đã xác minh database ở trên. Chỉ cập nhật khi ID, tiêu đề và trạng thái cùng khớp.

```powershell
$legacyId = [long](Read-Host 'ID tin C HIDDEN')
$title = Read-Host 'Tiêu đề chính xác của tin C, chỉ dùng ký tự ASCII'
if ($title -notmatch '^RC1-[A-Za-z0-9 -]+$') { throw 'Dùng đúng tiền tố fixture RC1-' }
Invoke-SmokeSql "SELECT id,title,status,status_before_hidden FROM tbl_jobs WHERE id=$legacyId AND title='$title';"
$legacy = Invoke-SmokeSql "SELECT COUNT(*) FROM tbl_jobs WHERE id=$legacyId AND title='$title' AND status='HIDDEN' AND status_before_hidden IS NOT NULL;"
if ($legacy -ne '1') { throw 'Sai fixture C hoặc fixture đã được chuẩn bị' }
$legacyChanged = Invoke-SmokeSql "UPDATE tbl_jobs SET status_before_hidden=NULL WHERE id=$legacyId AND title='$title' AND status='HIDDEN' AND status_before_hidden IS NOT NULL; SELECT ROW_COUNT();"
if ($legacyChanged -ne '1') { throw 'Fixture C không cập nhật đúng một hàng' }
```

- Dùng PDF tổng hợp có văn bản đọc được cho ca AI. Chạy nhánh 503 trên Docker hiện tại, nơi Compose smoke để trống Gemini key. Để chạy nhánh thành công, dùng browser harness ngoài snapshot có thể intercept response trên đúng origin Nginx. Chặn riêng POST `/api/v1/ai/cv/extract` và trả HTTP 200 JSON `{"success":true,"data":{"fullName":"RC1 Student","school":"RC1 School","major":"RC1 Major","skills":["Excel"]}}`. Cho POST `/api/v1/ai/chat` trả HTTP 200 JSON `{"success":true,"data":{"reply":"Phản hồi mock RC1"}}`. Chạy các bước UI trong Chrome hoặc Edge qua harness, rồi mở phiên không có intercept để thử 503. Nếu thiếu harness, giữ nhánh thành công **NOT_VERIFIED**. Ghi rõ response mock ở trình duyệt, backend thật ở nhánh 503.

## 10 ca Browser Smoke

| Ca | Thao tác | Kết quả mong đợi và bằng chứng |
|---|---|---|
| 1. Đăng nhập và phân quyền | Đăng nhập bằng STUDENT, EMPLOYER và ADMIN. Mở `/applications/mine`, `/employer/jobs` và `/admin` bằng vai trò đúng rồi bằng vai trò khác. | Vai trò đúng mở được trang, vai trò khác chuyển về `/jobs`. Lưu vai trò, URL đích và ảnh trang. |
| 2. Tìm việc | Ở `/jobs`, tìm theo tiền tố fixture, lọc theo ngành và địa điểm, thử tổ hợp rỗng rồi xóa bộ lọc. | Danh sách, số kết quả và trạng thái rỗng đúng. Lưu ảnh trước/sau khi lọc. |
| 3. Nộp đơn | Student 1 nộp vào A, mở `/applications/mine`, tải lại chi tiết A rồi thử nộp lần hai. | Một đơn PENDING và một `APPLICATION_NEW` cho employer. Nếu UI ẩn nút, lưu ảnh; xác minh riêng qua API ứng tuyển, kỳ vọng `409 APPLICATION_CONFLICT`. |
| 4. Duyệt ứng viên | Employer mở `/employer/jobs/{jobId}/applications` của A và duyệt Student 1. | Đơn thành ACCEPTED, Student 1 có thông báo, A vẫn OPEN. Lưu trạng thái đơn, tin và thông báo. |
| 5. Chốt FR-23 | Employer thử chốt B chưa đủ slot, rồi chốt A đã đủ. Student 2 mở A và thử ứng tuyển. | B vẫn OPEN, A thành FILLED. UI báo hết nhận hồ sơ. Vì form bị ẩn, kiểm tra riêng API ứng tuyển với Student 2, kỳ vọng `409 JOB_NOT_OPEN`. Lưu số đơn và thông báo trước/sau để kiểm tra không có bản ghi mới. |
| 6. Ẩn và khôi phục FR-27 | Admin ẩn và khôi phục D đang OPEN đủ người rồi A đang FILLED. Thử khôi phục C đã mô phỏng HIDDEN cũ. | D về OPEN và A về FILLED. C vẫn HIDDEN, API trả `409 INVALID_STATUS_TRANSITION`. Lưu ID, trạng thái từng bước và mã lỗi. |
| 7. Đánh giá hai chiều | Employer chuyển A sang COMPLETED. Student 1 và employer đánh giá nhau. Mở `/profiles/{userId}` của mỗi người và thử gửi trùng. | Đánh giá hiển thị đúng người nhận. Lưu ảnh hồ sơ và kết quả từ chối trùng. Nếu UI ẩn nút, kiểm tra riêng API đánh giá. |
| 8. Thông báo | Mở chuông của employer và Student 1 sau khi nộp, duyệt và hoàn thành A. Đánh dấu thông báo đã đọc. | Đúng người nhận và đúng sự kiện `APPLICATION_NEW`, `APPLICATION_ACCEPTED`, `JOB_COMPLETED`. Lưu ảnh và số chưa đọc trước/sau. |
| 9. AI CV Extraction | Student mở `/profile`, đồng ý xử lý, tải PDF, xem bản nháp và áp dụng với mock. Lặp lại qua Docker khi tắt mock. | Mock điền đúng trường đã chọn. Nhánh thiếu key trả `503 AI_UNAVAILABLE`, UI báo lỗi và hồ sơ giữ nguyên. Lưu ảnh bản nháp, trường đã áp dụng và bằng chứng 503. |
| 10. AI Career Chatbot | Student mở trợ lý ở `/jobs`, gửi câu hỏi trong phiên mock, rồi tắt mock và gửi lại. | UI hiển thị phản hồi mock. Nhánh thiếu key trả `503 AI_UNAVAILABLE` và có thông báo lỗi. Lưu ảnh và HTTP status từng nhánh. |

Các bước xác minh bổ sung dùng cùng origin Nginx. Ca 3 và 5 dùng `POST /api/v1/jobs/{jobId}/applications` với `{"coverLetter":"RC1 smoke"}`. Ca 7 gửi lại cùng người đánh giá và cùng `revieweeId` qua `POST /api/v1/jobs/{jobId}/reviews` với `rating` từ 1 đến 5 và `comment` tổng hợp, kỳ vọng `409 REVIEW_CONFLICT`. Giữ kết quả bổ sung theo loại bằng chứng API.

Với ca 5, chạy truy vấn trước và sau lần thử của Student 2, dùng ID đã ghi cho tin A.

```powershell
$jobAId = [long](Read-Host 'ID tin A')
Invoke-SmokeSql @"
SELECT (SELECT COUNT(*) FROM tbl_applications WHERE job_id=$jobAId) AS applications,
       (SELECT COUNT(*) FROM tbl_notifications n
        JOIN tbl_applications a ON a.id=n.application_id WHERE a.job_id=$jobAId) AS notifications;
"@
```

Mỗi ca bắt đầu ở **NOT_VERIFIED**. Ghi thời điểm, phiên bản trình duyệt, URL, project, snapshot `4663040` với 52 INCLUDE, vai trò, ID fixture, kết quả thực tế và HTTP status/request ID khi có. Chấm theo ca và theo nhánh khi có nhiều điều kiện. Chỉ lưu ảnh hoặc bản trích đã che `Authorization`, cookie, payload đăng nhập, JWT, hash, mật khẩu và nội dung CV. Không xuất HAR thô hoặc toàn bộ console log.

## Cảnh báo Spring Security

Snapshot có `SecurityFilterChain` tùy chỉnh dùng `SessionCreationPolicy.STATELESS`, tắt CSRF và không cấu hình `httpBasic()` hoặc `formLogin()`. `JwtAuthenticationFilter` đứng trước vị trí `UsernamePasswordAuthenticationFilter`, chỉ đọc Bearer, xác minh JWT, tải lại tài khoản và vai trò từ DB, chặn tài khoản khóa và đặt authentication vào security context. `/api/v1/admin/**` yêu cầu ADMIN trong chain và `AdminController` có `@PreAuthorize("hasRole('ADMIN')")`. Xem `SecurityConfig.java`, `JwtAuthenticationFilter.java` và `AdminController.java` trong snapshot.

`POST /api/v1/auth/login` đi qua `AuthService`, `UserRepository` và BCrypt rồi phát JWT. Chain tùy chỉnh thay web chain mặc định nhưng không làm `UserDetailsServiceAutoConfiguration` lùi lại. Snapshot thiếu các bean mà điều kiện Boot kiểm tra, gồm `AuthenticationManager`, `AuthenticationProvider`, `UserDetailsService`, `AuthenticationManagerResolver` và `JwtDecoder`. Boot tạo `InMemoryUserDetailsManager`, phát WARN có mật khẩu sinh tự động và Spring Security báo global AuthenticationManager dùng service này. [Mã nguồn Spring Boot 3.4.1](https://raw.githubusercontent.com/spring-projects/spring-boot/v3.4.1/spring-boot-project/spring-boot-autoconfigure/src/main/java/org/springframework/boot/autoconfigure/security/servlet/UserDetailsServiceAutoConfiguration.java)

Đây là dấu hiệu fallback được khởi tạo và bí mật xuất hiện trong log startup. Rà tĩnh chưa cho thấy HTTP Basic hoặc Form Login nối từ request vào fallback. Chưa có bằng chứng fallback truy cập API hoặc vượt RBAC. Commons Logging discovery với `spring-jcl` là cảnh báo classpath riêng. Phần log hiện có chưa xác định dependency nguồn hoặc lỗi vận hành do cảnh báo này.

### Xác minh API bảo vệ bằng PowerShell 7

Dùng `GET /api/v1/admin/stats` từ `AdminController`. Dùng tài khoản STUDENT tổng hợp đã đăng ký. Kỳ vọng thiếu JWT trả `401 UNAUTHORIZED_ACCESS`, JWT lỗi trả `401 INVALID_TOKEN`, JWT STUDENT hợp lệ trả `403 FORBIDDEN_RESOURCE`. Có thể lặp cùng kiểm tra qua Nginx bằng cách đổi `$base` sang cổng 15173.

```powershell
$base = 'http://127.0.0.1:18084'

function Test-AdminStats($Case, $Headers = @{}) {
    $r = Invoke-WebRequest "$base/api/v1/admin/stats" -Headers $Headers -SkipHttpErrorCheck -MaximumRedirection 0
    $body = $r.Content | ConvertFrom-Json -ErrorAction SilentlyContinue
    [pscustomobject]@{
        Case = $Case
        Status = [int]$r.StatusCode
        ErrorCode = $body.errorCode
        RequestId = $body.requestId
    }
}

Test-AdminStats 'No JWT'
Test-AdminStats 'Invalid JWT' @{ Authorization = 'Bearer invalid-smoke-value' }

$student = Get-Credential -UserName 'student1@docker-smoke.invalid' -Message 'Nhập mật khẩu STUDENT tổng hợp'
try {
    $login = Invoke-RestMethod "$base/api/v1/auth/login" -Method Post -ContentType 'application/json' -Body (@{
        email = $student.UserName
        password = $student.GetNetworkCredential().Password
    } | ConvertTo-Json -Compress)
    if ($login.data.user.role -ne 'STUDENT' -or -not $login.data.accessToken) { throw 'Fixture STUDENT không hợp lệ' }
    Test-AdminStats 'Valid STUDENT JWT' @{ Authorization = "Bearer $($login.data.accessToken)" }
} finally {
    Remove-Variable student, login -ErrorAction SilentlyContinue
}
```

Nếu cần xác minh Basic, developer xem giá trị hiện hành riêng trong log của backend Docker, nhập bằng prompt kín ngoài phiên ghi transcript và chỉ lưu bảng kết quả. Kỳ vọng `401 UNAUTHORIZED_ACCESS`. Nếu gặp 403 hoặc kết quả khác, giữ ca để phân tích thêm. Riêng 403 trên route Admin cũng có thể xuất hiện khi principal đã xác thực nhưng thiếu quyền ADMIN.

```powershell
$basic = Get-Credential -UserName 'user' -Message 'Nhập bí mật Spring Boot qua prompt kín'
try {
    $encoded = [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes(
        ('{0}:{1}' -f $basic.UserName, $basic.GetNetworkCredential().Password)))
    Test-AdminStats 'Basic only' @{ Authorization = "Basic $encoded" }
} finally {
    Remove-Variable basic, encoded -ErrorAction SilentlyContinue
}
```
