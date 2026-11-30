# CDTN2 Project Engineering Rules

Project-specific rules for the Student Part-time Job Marketplace (Chuyên đề tốt nghiệp 2 — Van Lang University).

---

## 1. Project Scope and Sources of Truth

1. **Scope**: Freelance/part-time job marketplace for university students — recruitment, application tracking, bidirectional reviews, notifications, and AI-assisted CV extraction and career counseling. Functional scope: **FR-01 through FR-31** across five sprints, plus AI features. Do not expand the backlog without team authorization.

2. **Active Branch**: All work is bounded to `buidangkhoa`. Do not analyze, merge, rebase, or cherry-pick from other branches.

3. **Sources of Truth** (descending precedence for conflicts):
   - **Academic & Functional Requirements**: `README.md`, course milestones (`docs/Buoi01–Buoi10_ChuyenDeTotNghiep2.pdf`).
   - **API Contracts**: `docs/sprint2-api-curl-and-notes.md`, `docs/sprint3-api-curl-and-benchmark.md`, `docs/sprint4-api-curl-and-testcases.md`, `docs/sprint5-api-curl-and-review.md`, and Postman collections under `docs/`.
   - **Database Schema**: `database/schema.sql`, `backend/src/main/resources/schema.sql`, migrations in `database/migrations/`.
   - **Defect & Verification Records**: `docs/testing/buoi08/BUG_LOG.md`, `docs/testing/buoi08/TEST_RESULTS.md`, `docs/testing/buoi08/EVIDENCE_GUIDE.md`.
   - **Release Specifications**: `docs/RELEASE_CHECKLIST.md`, `docs/RC1_DOCKER_BROWSER_SMOKE_HANDOFF.md`.
   - **Legacy Rules**: Root file `rules` (preserved as historical reference; not automatically loaded by Antigravity).

4. **Hierarchy**: Documented academic requirements define intent. Implementation is evidence of current behavior. Neither automatically overrides the other — discrepancies must be reported.

---

## 2. Architecture and Technology Constraints

1. **Stack**:
   - **Backend**: Java 17, Spring Boot 3.4.1 (`spring-boot-starter-web`, `-security`, `-data-jpa`, `-validation`), `springdoc-openapi 2.3.0`, Apache PDFBox 3.0.8, Lombok.
   - **Database**: MySQL 8.0 (Docker); H2 for test profiles.
   - **Frontend**: React 18 (Vite 5.4.21), Tailwind CSS 3.4, Axios 1.6, React Router v6, Lucide Icons.
   - **Build**: Maven Wrapper (`./mvnw` / `mvnw.cmd`), Docker multi-stage.
   - Do not introduce new frameworks or upgrade dependencies without team approval.

2. **Layered Architecture** (unidirectional dependency):
   - `Controllers`: HTTP routing, Jakarta Validation (`@Valid`), wrap outputs in `ApiResponse<T>`. Must not execute business logic or import repository interfaces.
   - `Services`: Orchestrate business logic, transactions, and resource ownership validation. Specialized components (security filters, AI clients, PDF extractors, validators) handle their domain responsibilities.
   - `Repositories`: Extend `JpaRepository`; repositories requiring dynamic filtering additionally implement `JpaSpecificationExecutor`. Use Spring Data derived methods, JPQL, or native SQL as appropriate.
   - `GlobalExceptionHandler` (`@RestControllerAdvice`): Sole authority for mapping `errorCode` to HTTP status.

---

## 3. Business Rules

### 3.1. Authentication and Authorization (FR-01, 02, 04, 25, 26)
- Passwords stored in `tbl_users.password_hash` via BCrypt. Raw passwords are accepted only in authentication/registration request DTOs and internal authentication processing. Passwords and password hashes must never appear in API responses or application logs.
- **RBAC**: Three roles — `STUDENT`, `EMPLOYER`, `ADMIN`. Public registration permits only `STUDENT`/`EMPLOYER`; requesting `ADMIN` → `400 BAD_REQUEST`.
- JWT expiration: 7200 seconds default (`app.jwt.expiration-seconds`). Secret via `JWT_SECRET` env var (minimum 32 chars). No insecure fallback keys in code or Git history.

### 3.2. Job Management (FR-07, 08, 09, 10, 17, 18, 23, 27)
- **Ownership**: Employers may manage only their own jobs (`job.employer.id == currentUser.id`). Violation → `403 FORBIDDEN_RESOURCE`.
- **Job Status Transitions** (employer-initiated via `isValidEmployerStatusTransition`):
  - `OPEN` → `FILLED` or `CLOSED`
  - `FILLED` → `COMPLETED` or `CLOSED`
  - `COMPLETED` and `CLOSED` are terminal — no further transitions allowed.
  - Admin transitions (hide/restore) follow separate rules in §3.5.
- **Search (FR-09)**: Public search returns only `OPEN` jobs. Uses MySQL FULLTEXT on `title`/`description` with automatic JPA Specification `LIKE` fallback on H2 or keywords under 3 characters.
- **Updates (FR-18)**: Prohibited if job is `COMPLETED` or `CLOSED`, or if requested `slots < acceptedCount`.

### 3.3. Job Applications (FR-12, 13, 14, 19, 21, 22)
- **FR12 Invariants**:
  - Applicant must be authenticated `STUDENT` → else `403 FORBIDDEN_RESOURCE`.
  - Student must have non-blank `cv_content` → else `409 CV_REQUIRED`.
  - Job must be `OPEN` → else `409 JOB_NOT_OPEN`.
  - One application per student per job (`UNIQUE(job_id, student_id)`) → else `409 APPLICATION_CONFLICT`.
  - **Race-condition guard**: `ApplicationService.applyJob` acquires pessimistic write lock (`findByIdForUpdate`) on `Job` under `@Transactional(isolation = Isolation.READ_COMMITTED)`.
  - Success triggers `APPLICATION_NEW` notification to job employer.
- **Application lifecycle**: `PENDING` → `ACCEPTED` or `REJECTED`. Irreversible once set.
- Only the owning employer can accept/reject applications (FR-21, FR-22).

### 3.4. Recruitment Finalization (FR-23)
- `OPEN` → `FILLED` requires `acceptedCount == slots` exactly. If `acceptedCount < slots` → `409 INVALID_STATUS_TRANSITION`. If `acceptedCount > slots` → log error + `409`.
- Jobs do not auto-transition to `FILLED`. The employer must explicitly initiate.
- Setting job to `COMPLETED` dispatches `JOB_COMPLETED` notifications to all accepted students.

### 3.5. Administrative Job Moderation (FR-27)
- Admin may hide only `OPEN` or `FILLED` jobs. `CLOSED`/`COMPLETED` → `409 INVALID_STATUS_TRANSITION`.
- On hide: save current status to `tbl_jobs.status_before_hidden`.
- On restore: return to saved `status_before_hidden`, then set `status_before_hidden = NULL`.
- Legacy `HIDDEN` records with `status_before_hidden IS NULL` → `409 INVALID_STATUS_TRANSITION`.

### 3.6. Reviews (FR-15, 24, 30)
- Permitted only when job is `COMPLETED` and application is `ACCEPTED`.
- One review per `(job_id, reviewer_id, reviewee_id)` → else `409 REVIEW_CONFLICT`.
- Rating: 1–5 integer (`TINYINT`). Default visibility `VISIBLE`; admin may set `HIDDEN` (FR-30).

### 3.7. Notifications (FR-06)
- Auto-generated on: `APPLICATION_NEW`, `APPLICATION_ACCEPTED`, `APPLICATION_REJECTED`, `JOB_COMPLETED`.
- Frontend polls every 30 seconds.

---

## 4. AI Features and Privacy

### 4.1. CV Extraction (`POST /api/v1/ai/cv/extract`)
- PDF only (`.pdf` extension, `application/pdf` MIME, `%PDF-` magic bytes).
- Limits: 5 MiB (`413 AI_CV_TOO_LARGE`), 20 pages / 20,000 chars (`422 AI_CV_TEXT_LIMIT`), no encrypted PDFs (`422 AI_CV_ENCRYPTED`).
- Requires `consent=true` → else `400 AI_CONSENT_REQUIRED`.
- Returns structured `CvExtractionResponse` as a **draft preview only** — must never auto-persist to student profile.

### 4.2. Career Chatbot (`POST /api/v1/ai/chat`)
- Input: 1–1,000 characters → else `400 BAD_REQUEST`.
- Scope: Vietnamese career consulting (CV tips, interview skills, job search advice).
- Must not fabricate job postings, company names, salaries, or platform URLs. Direct students to `/jobs` for listings.

### 4.3. Operational Rules
- Missing `GEMINI_API_KEY` or bad config → `503 AI_UNAVAILABLE`. Core marketplace functions unaffected.
- No real student data in automated tests. Mock Gemini interactions in test suites; real API calls require explicit authorization.

---

## 5. API Contracts

1. **Response Wrapper**: Business API endpoints under `/api/v1/` return JSON via `ApiResponse<T>`. This does not apply to file downloads, Swagger UI, actuator, or streaming responses. Fields use `@JsonInclude(NON_NULL)` — null fields are omitted from serialized output.

2. **Error Codes**: `UPPER_SNAKE_CASE` (e.g., `USER_NOT_FOUND`, `JOB_NOT_OPEN`, `APPLICATION_CONFLICT`). `GlobalExceptionHandler` is the mapping authority.

3. **Security**:
   - Stateless JWT via `JwtAuthenticationFilter` before `UsernamePasswordAuthenticationFilter`.
   - Sensitive fields (`password_hash`), raw SQL, and stack traces must never reach clients.
   - Do not alter `SecurityConfig` merely to silence Spring Security startup warnings. Do not claim the generated-password warning is proven harmless without runtime authorization evidence.

---

## 6. Database, Transactions, and Concurrency

1. **Schema**: Eight core tables (`tbl_users`, `tbl_profiles`, `tbl_categories`, `tbl_locations`, `tbl_jobs`, `tbl_applications`, `tbl_reviews`, `tbl_notifications`) form the current baseline — not a permanent schema limit. All tables: InnoDB, `utf8mb4_unicode_ci`, `ON DELETE RESTRICT`. `tbl_reviews.rating` → `TINYINT NOT NULL`.

2. **Locking**: Pessimistic write lock (`findByIdForUpdate`) on `Job` required for:
   - Application submission (`ApplicationService.applyJob`)
   - Employer status changes (`JobService.changeJobStatus`)
   - Admin moderation (`AdminService.updateAdminJobStatus`)
   - `applyJob` uses `@Transactional(isolation = Isolation.READ_COMMITTED)`.
   - Do not add speculative locks without race-condition evidence.

3. **Schema Changes**: Require team approval, then update `schema.sql`, `data.sql`, ERD, and add numbered migration under `database/migrations/`. Update seed data only when affected.
   - Existing databases must apply `database/migrations/001_add_job_status_before_hidden.sql`.
   - Release profile: `spring.jpa.hibernate.ddl-auto=validate`, `spring.sql.init.mode=never`.
   - Foundation data via `database/Initialize-ReleaseFoundation.ps1` (separate from test seed data).

---

## 7. Frontend Conventions

1. **3-State UI Pattern**: Every data-driven view implements Loading (skeleton/spinner, disable submit), Empty (distinguish "no records" vs "no matches" with "Clear filters" action), and Error (Vietnamese message, server `requestId` when available, "Retry" button) states.

2. **Data Integrity**: Business entity data displayed in production must originate from backend REST APIs. This does not apply to static UI labels, navigation text, local component state, or user-entered form values. Hardcoding user IDs or fallback entity IDs in JSX is forbidden. AI results obtained through the AI API endpoints are valid production data.

3. **Mock Isolation**: `isDemo` toggles in `AiChat.jsx` and `CvExtractionPanel.jsx` must be guarded by `import.meta.env.DEV` and inaccessible in production builds.

4. **API Integration**: HTTP requests route through `frontend/src/services/axiosClient.js`. Axios interceptor manages token injection and 401/403 handling. Preserve existing layouts, navigation, and notification polling without unauthorized redesign.

---

## 8. Testing and Verification

1. **Test Suites**:
   - **H2 (routine)**: `./mvnw test '-Dtest=*,!MySqlConfigurationIntegrationTests,!MySqlReleaseVerificationTests'`
   - **MySQL (release)**: `CDTN2_MYSQL_RELEASE_TEST=true`, `-Dtest=MySqlReleaseVerificationTests` against isolated MySQL 8.0/8.4 schema.

2. **Naming**: `<action>_<condition>_<expectedOutcome>`. Embed FR/QT identifiers for business rule tests (e.g., `changeJobStatus_FR23_openToFilledWhenSlotsExactlyAccepted_succeeds`).

3. **Coverage Requirements**: Changes impacting FR12, FR23, FR27, concurrency, or RBAC require automated regression tests. Verification rigor is proportional to change scope and risk — documentation-only or rules-only changes do not require full backend test execution.

4. **Evidence Standards**: Acceptable evidence includes automated test output, HTTP response logs, browser screenshots, manual test records, and documented observations. Do not claim tests have passed without supporting evidence. Adhere to `docs/RELEASE_CHECKLIST.md` and `docs/RC1_DOCKER_BROWSER_SMOKE_HANDOFF.md`.

---

## 9. Git, Release, and Environment Safety

1. **Branch & Commits**: Work within `buidangkhoa`. Commit format: `<type>(<scope>): <mô tả tiếng Việt có dấu>`. Require relevant verification proportional to change scope before authorized commits. Explicit user authorization required before staging, committing, pushing, or tagging.

2. **RC1 Artifacts**: Preserve `backend/target/cdtn2-rc1-acceptance-4663040/`. Never execute `mvn clean`, `mvnw clean`, `mvnw.cmd clean`, or equivalent operations in `backend` while acceptance artifacts reside in `backend/target`. Do not append `AGENTS.md` to the frozen 52-file RC1 manifest.

3. **Release Status**: **NO-GO for public release** until browser smoke tests, dependency advisories, and remote GitHub release verifications are resolved. Refer to `docs/RELEASE_CHECKLIST.md` for tracked advisories (Vite, esbuild, React Router, and others). Do not downgrade identified advisories or modify production secrets.
