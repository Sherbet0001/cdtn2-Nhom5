---
name: cdtn2-development
description: >-
  Development workflow coordinator for feature implementation, bug fixing,
  impact analysis, regression testing, and code review in the CDTN2 Student
  Part-time Job Marketplace project.
---

# CDTN2 Development Workflow

Structured 7-phase development lifecycle coordinating Global Engineering Rules, CDTN2 Project Engineering Rules (`AGENTS.md`), relevant ECC skills, and GitNexus analysis tools for the CDTN2 project.

---

## Authority and Scope

- **Precedence**: Global Engineering Rules and Project Engineering Rules (`AGENTS.md`) define mandatory invariants and constraints. This skill guides the execution process and does not override rules, permissions, or user instructions.
- **Authorization Boundary**: Activating this skill does not authorize code changes, database modifications, dependency upgrades, or destructive operations.
- **Non-Duplication**: Detailed business rules (FR-01 through FR-31), API contracts, and schema baselines reside in `AGENTS.md`. Do not duplicate them here.

---

## 7-Phase Development Lifecycle

### Phase 1: Understand the Task

1. **Clarify Objective**: Identify whether the task is a feature implementation, bug fix, refactor, impact analysis, or code review.
2. **Classify Scope**: Distinguish analysis-only tasks (no file writes authorized) from authorized implementation tasks.
3. **Map Requirements**: Trace requests to functional requirements (FR-01 through FR-31), quality rules (QT-AUTH, QT-JOB, QT-APP, QT-REV, QT-NOTIF), or AI capabilities in `AGENTS.md`.
4. **Inspect Context**: Review relevant source code, sprint documentation (`docs/`), defect logs (`docs/testing/buoi08/BUG_LOG.md`), and API contracts before proposing changes.
5. **Acknowledge Gaps**: Highlight ambiguous specifications, unresolved discrepancies, or missing requirements. Never fabricate requirements.

### Phase 2: Analyze Impact with GitNexus

When a valid GitNexus repository index is available:

1. **Confirm Repository**: Execute `list_repos` to verify the active indexed repository matches the workspace.
2. **Locate Symbols**: Use `query` or `context` to inspect relevant classes, methods, endpoints, or data models.
3. **Trace Dependencies**:
   - Run `impact` on core entities, services, or shared components to detect upstream callers and downstream consumers.
   - Run `route_map` and `api_impact` when touching REST controllers, DTOs, or URL paths.
4. **Verify Findings**: Validate graph connections against actual source files and tests. Treat graph results as supporting evidence, not proof of runtime behavior.

When the index is missing, stale, incomplete, or unavailable:
- Report the index status and limitations clearly.
- Fall back to direct source inspection and project documentation.
- Never trigger ad-hoc repository indexing or reindexing without authorization.
- Never interpret an empty or unknown impact result as proof of safety.
- Never call disabled GitNexus tools.

### Phase 3: Select Relevant ECC Skills

Select and consult only the skills directly applicable to the task:

| Skill | Primary Scope |
|---|---|
| `java-coding-standards` | Java 17 conventions, naming, immutability, stream usage |
| `springboot-patterns` | Spring Boot 3.4.1 architecture, REST APIs, layered separation |
| `springboot-security` | Stateless JWT, RBAC filters, password handling, security configuration |
| `jpa-patterns` | Entity mappings, pessimistic locking, transactions, query optimization |
| `springboot-tdd` | JUnit 5 test design, Mockito mocking, `@SpringBootTest` boundaries |
| `frontend-patterns` | React 18, Vite integration, 3-state UI patterns, Axios client |
| `springboot-verification` | Build validation, profile configuration, backend test checks |
| `verification-loop` | Multi-phase verification, static analysis, security grep, diff review |

*Adapting Guidance*: Tailor all recommendations to Java 17, Spring Boot 3.4.1, MySQL 8.0/8.4, React 18, and Windows PowerShell. Never introduce dependencies or alter configurations solely because a skill suggests it.

### Phase 4: Plan and Approval Gate

Formulate a structured plan proportional to task complexity:
- **Root Cause / Requirement**: Clear statement of the underlying problem or goal.
- **Affected Artifacts**: Explicit list of files, classes, methods, endpoints, or schema elements.
- **Proposed Solution**: Architectural approach following layered conventions (Controller → Service → Repository).
- **Risks & Invariants**: Evaluation of impact on FR12, FR23, FR27, concurrency locking, or security.
- **Verification Plan**: Targeted unit, integration, or smoke checks.

**Explicit User Approval Required Before Modifying**:
- Public API contracts or response schemas.
- Database schemas, DDL scripts, or migration files.
- Authentication, authorization filters, or token handling.
- Existing business invariants or lifecycle state machines.
- Architectural boundaries or third-party dependencies.
- Destructive operations (dropping tables, discarding changes, file deletion).

*For analysis-only requests: Present the analysis and plan, then stop.*

### Phase 5: Implement

1. **Scope Containment**: Make the smallest sufficient change to achieve the authorized goal. Avoid opportunistic refactoring or tangential cleanups.
2. **Layered Separation**:
   - *Controllers*: Handle HTTP routing, input validation (`@Valid`), wrap responses in `ApiResponse<T>`. No business logic.
   - *Services*: Enforce business rules, resource ownership, transaction boundaries, and pessimistic locking.
   - *Repositories*: Data access via Spring Data JPA, specifications, or native queries where appropriate.
3. **Invariant Preservation**:
   - *FR12*: Student role, non-empty CV, OPEN job, unique application, pessimistic lock on `Job`, `APPLICATION_NEW` notification.
   - *FR23*: Employer ownership, `acceptedCount == slots` for `OPEN` → `FILLED`, explicit transition, `JOB_COMPLETED` notification.
   - *FR27*: Admin-only hide for `OPEN`/`FILLED`, save and clear `status_before_hidden`, reject legacy records lacking saved status.
   - *AI & Privacy*: 5 MiB / 20 page / 20k char limits, mandatory `consent=true`, draft preview only (never auto-persist to profile), mock Gemini in tests.
4. **Environment Safety**: Never modify live demo or production databases. Preserve all existing working tree modifications.

### Phase 6: Verify

1. **Diff Inspection**: Review `git diff` to ensure changes strictly align with the approved plan.
2. **GitNexus Change Detection**: Run `detect_changes` if an indexed repository is active.
3. **Targeted Verification**:
   - *Routine Backend*: Run `./mvnw test '-Dtest=*,!MySqlConfigurationIntegrationTests,!MySqlReleaseVerificationTests'` for H2-compatible suites.
   - *MySQL Release*: Run `CDTN2_MYSQL_RELEASE_TEST=true` with `-Dtest=MySqlReleaseVerificationTests` on an isolated test schema when modifying schema or native SQL.
   - *Frontend*: Run lint or build validation when touching React code.
   - *Scope Proportionality*: Documentation or rules changes do not require running full test suites.
4. **Safety Restrictions**:
   - Never run `mvn clean`, `mvnw clean`, or `mvnw.cmd clean` while RC1 acceptance snapshots reside in `backend/target/`.
   - Never weaken assertions or delete tests to achieve passing status.
   - Use synthetic test data; never use real personal CVs or credentials.
5. **Standard Status Classifications**:
   - `PASS`: Executed and confirmed by terminal logs or test outputs.
   - `FAIL`: Executed but assertions or checks failed.
   - `NOT_VERIFIED`: Not run, blocked, or lacking conclusive evidence.
   - `NOT_APPLICABLE`: Out of scope for the specific task.

### Phase 7: Explain and Complete

Present a concise completion report in Vietnamese containing:
1. **Yêu cầu & Nguyên nhân gốc rễ** (Requirement or root cause).
2. **Tập tin & Thành phần thay đổi** (Files and components changed).
3. **Quyết định triển khai & Lý do** (Implementation decisions and technical rationale).
4. **Kết quả GitNexus & Giới hạn** (GitNexus findings, index status, or limitations).
5. **ECC Skills đã áp dụng** (Relevant skills consulted and adapted).
6. **Kết quả xác minh** (Actual verification results with evidence).
7. **Rủi ro còn lại & Mục chưa xác minh** (Residual risks, limitations, or NOT_VERIFIED items).
8. **Khái niệm lập trình cần lưu ý** (Key engineering concepts and patterns).

*Completion Boundary*: Never claim complete success if mandatory acceptance criteria are unverified. Never stage (`git add`), commit, push, or tag without explicit user authorization.
