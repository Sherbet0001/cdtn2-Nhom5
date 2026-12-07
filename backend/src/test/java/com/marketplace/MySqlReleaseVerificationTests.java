package com.marketplace;

import com.marketplace.security.UserPrincipal;
import com.marketplace.entities.ApplicationCv;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@EnabledIfEnvironmentVariable(named = "CDTN2_MYSQL_RELEASE_TEST", matches = "true")
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:mysql://127.0.0.1:33384/cdtn2_migration_test",
        "spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver",
        "spring.datasource.username=root",
        "spring.datasource.password=",
        "spring.sql.init.mode=never",
        "spring.jpa.hibernate.ddl-auto=validate"
})
@AutoConfigureMockMvc
class MySqlReleaseVerificationTests {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @BeforeEach
    void verifyIsolatedTarget() {
        assertThat(jdbc.queryForObject("SELECT VERSION()", String.class)).startsWith("8.4.");
        assertThat(jdbc.queryForObject("SELECT @@port", Integer.class)).isEqualTo(33384);
        assertThat(jdbc.queryForObject("SELECT DATABASE()", String.class)).isEqualTo("cdtn2_migration_test");
        assertThat(jdbc.queryForObject("SELECT @@datadir", String.class)).contains("cdtn2-mysql84-audit-33384");
    }

    @Test
    void apply_afterCvMigration_preservesOldApplicationAndStoresFullSizePdf() throws Exception {
        long oldId = jdbc.queryForObject(
                "SELECT MIN(id) FROM tbl_applications WHERE job_id = 801 AND student_id = 802", Long.class);
        mockMvc.perform(get("/api/v1/applications/{id}", oldId).with(asUser(802, "first", "STUDENT")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.cvFileName").doesNotExist());

        long jobId = createOpenJobAtCapacity();
        byte[] pdf = ApplicationCvTestPdf.atSize(ApplicationCv.MAX_BYTES);
        assertThat(pdf).hasSize(ApplicationCv.MAX_BYTES);
        String result = mockMvc.perform(multipart("/api/v1/jobs/{id}/applications", jobId)
                        .file(ApplicationCvTestPdf.attachment(pdf)).with(asUser(803, "second", "STUDENT")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.cvFileName").value("CV.pdf"))
                .andReturn().getResponse().getContentAsString();
        int applicationId = JsonPath.read(result, "$.data.id");
        assertThat(jdbc.queryForObject(
                "SELECT OCTET_LENGTH(pdf_data) FROM tbl_application_cvs WHERE application_id = ?",
                Integer.class, applicationId)).isEqualTo(ApplicationCv.MAX_BYTES);
        mockMvc.perform(get("/api/v1/applications/{id}/cv", applicationId).with(asUser(801, "owner", "EMPLOYER")))
                .andExpect(status().isOk()).andExpect(content().bytes(pdf));
    }

    @Test
    void restore_FR27_migratedJobs_preservesOriginalState() throws Exception {
        for (long jobId : new long[]{801, 802}) {
            String originalStatus = jobStatus(jobId);
            adminChange(jobId, "HIDDEN").andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.status").value("HIDDEN"));
            assertThat(jdbc.queryForObject("SELECT status_before_hidden FROM tbl_jobs WHERE id=?", String.class, jobId))
                    .isEqualTo(originalStatus);
            adminChange(jobId, "RESTORE").andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.status").value(originalStatus));
            assertThat(jobStatus(jobId)).isEqualTo(originalStatus);
            assertThat(jdbc.queryForObject("SELECT status_before_hidden FROM tbl_jobs WHERE id=?", String.class, jobId))
                    .isNull();
        }
        adminChange(803, "RESTORE").andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("INVALID_STATUS_TRANSITION"));
        assertThat(jobStatus(803)).isEqualTo("HIDDEN");
        assertThat(countApplications(803)).isEqualTo(1);
        assertThat(countNotifications(803)).isEqualTo(1);
    }

    @Test
    void apply_FR12_FR23_applicationCommitsFirst_persistsExactlyOneApplicationAndNotification() throws Exception {
        long jobId = createOpenJobAtCapacity();
        apply(jobId).andExpect(status().isCreated());
        fill(jobId).andExpect(status().isOk());
        assertFinalState(jobId, 2, 1);
    }

    @Test
    void apply_FR12_FR23_filledCommitsFirst_returnsConflictWithoutSideEffects() throws Exception {
        long jobId = createOpenJobAtCapacity();
        fill(jobId).andExpect(status().isOk());
        apply(jobId).andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("JOB_NOT_OPEN"));
        assertFinalState(jobId, 1, 0);
    }

    @Test
    void apply_FR12_FR23_waitsForFillingTransaction_rejectsApplicationAfterCommit() throws Exception {
        long jobId = createOpenJobAtCapacity();
        var response = applyWhileFirstRequestHoldsJobLock(jobId, () -> fill(jobId), status().isOk());
        assertAll(
                () -> response.andExpect(status().isConflict()),
                () -> assertFinalState(jobId, 1, 0)
        );
        response.andExpect(jsonPath("$.errorCode").value("JOB_NOT_OPEN"));
    }

    @Test
    void apply_FR12_duplicateConcurrentRequests_createOnlyOneApplicationAndNotification() throws Exception {
        long jobId = createOpenJobAtCapacity();
        var response = applyWhileFirstRequestHoldsJobLock(jobId, () -> apply(jobId), status().isCreated());
        response.andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("APPLICATION_CONFLICT"));
        assertThat(jobStatus(jobId)).isEqualTo("OPEN");
        assertThat(countApplications(jobId)).isEqualTo(2);
        assertThat(countNotifications(jobId)).isEqualTo(1);
        assertThat(countAccepted(jobId)).isEqualTo(1);
    }

    @Test
    void review_FR15_FR24_tinyintMapping_preservesRatingsAndValidatesRange() throws Exception {
        long jobId = createOpenJobAtCapacity();
        fill(jobId).andExpect(status().isOk());
        changeJobStatus(jobId, "COMPLETED").andExpect(status().isOk());

        var student = asUser(802, "first", "STUDENT");
        var employer = asUser(801, "owner", "EMPLOYER");
        review(jobId, student, 801, 0).andExpect(status().isBadRequest());
        review(jobId, employer, 802, 6).andExpect(status().isBadRequest());
        assertThat(ratings(jobId)).isEmpty();
        review(jobId, student, 801, 1).andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.rating").value(1));
        review(jobId, employer, 802, 5).andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.rating").value(5));
        assertThat(ratings(jobId)).containsExactly(1, 5);

        long reviewId = jdbc.queryForObject(
                "SELECT id FROM tbl_reviews WHERE job_id=? AND reviewer_id=801", Long.class, jobId);
        String reviewPath = "$.data.reviews[?(@.id == " + reviewId + ")]";
        mockMvc.perform(get("/api/v1/users/802/reviews").with(student)).andExpect(status().isOk())
                .andExpect(jsonPath(reviewPath + ".rating").value(org.hamcrest.Matchers.contains(5)));
        mockMvc.perform(patch("/api/v1/admin/reviews/{id}/status", reviewId)
                        .with(asUser(804, "admin", "ADMIN")).contentType("application/json")
                        .content("{\"status\":\"HIDDEN\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("HIDDEN"));
        mockMvc.perform(get("/api/v1/users/802/reviews").with(student)).andExpect(status().isOk())
                .andExpect(jsonPath(reviewPath).isEmpty());
        assertThat(ratings(jobId)).containsExactly(1, 5);
    }

    private ResultActions applyWhileFirstRequestHoldsJobLock(
            long jobId, Callable<ResultActions> firstRequest, ResultMatcher firstStatus) throws Exception {
        var lockOwner = new CompletableFuture<Long>();
        var release = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);
        try {
            var first = executor.submit(() -> new TransactionTemplate(transactionManager).executeWithoutResult(tx -> {
                try {
                    firstRequest.call().andExpect(firstStatus);
                    lockOwner.complete(jdbc.queryForObject("SELECT CONNECTION_ID()", Long.class));
                    assertThat(release.await(15, TimeUnit.SECONDS)).isTrue();
                } catch (Exception | AssertionError ex) {
                    lockOwner.completeExceptionally(ex);
                    throw new IllegalStateException("MySQL lock holder failed", ex);
                }
            }));
            long ownerConnection = lockOwner.get(15, TimeUnit.SECONDS);
            var second = executor.submit(() -> apply(jobId));
            awaitJobLockWait(jobId, ownerConnection, second);
            assertThat(jobStatus(jobId)).isEqualTo("OPEN");
            assertThat(countApplications(jobId)).isEqualTo(1);
            assertThat(countNotifications(jobId)).isZero();
            release.countDown();
            first.get(15, TimeUnit.SECONDS);
            return second.get(15, TimeUnit.SECONDS);
        } finally {
            release.countDown();
            executor.shutdownNow();
        }
    }

    private void awaitJobLockWait(long jobId, long ownerConnection, java.util.concurrent.Future<?> waiting)
            throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline && !waiting.isDone()) {
            Integer waits = jdbc.queryForObject("""
                    SELECT COUNT(*)
                    FROM performance_schema.data_lock_waits w
                    JOIN performance_schema.data_locks l ON l.ENGINE_LOCK_ID = w.REQUESTING_ENGINE_LOCK_ID
                    JOIN performance_schema.threads t ON t.THREAD_ID = w.BLOCKING_THREAD_ID
                    WHERE t.PROCESSLIST_ID = ? AND l.OBJECT_SCHEMA = DATABASE()
                      AND l.OBJECT_NAME = 'tbl_jobs' AND l.INDEX_NAME = 'PRIMARY' AND l.LOCK_DATA = ?
                    """, Integer.class, ownerConnection, Long.toString(jobId));
            if (waits != null && waits > 0) {
                return;
            }
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(20));
        }
        assertThat(waiting.isDone()).as("Ứng tuyển phải chờ khóa trên đúng Job").isFalse();
        throw new AssertionError("MySQL không ghi nhận chờ khóa trước deadline");
    }

    private java.util.List<Integer> ratings(long jobId) {
        return jdbc.queryForList("SELECT rating FROM tbl_reviews WHERE job_id=? ORDER BY rating", Integer.class, jobId);
    }

    private ResultActions review(long jobId, RequestPostProcessor reviewer, long revieweeId, int rating) throws Exception {
        return mockMvc.perform(post("/api/v1/jobs/{id}/reviews", jobId).with(reviewer)
                .contentType("application/json")
                .content("{\"revieweeId\":%d,\"rating\":%d}".formatted(revieweeId, rating)));
    }

    private long createOpenJobAtCapacity() {
        jdbc.update("""
                INSERT INTO tbl_jobs
                    (employer_id, category_id, location_id, title, description, salary_min, salary_max,
                     work_schedule, start_date, end_date, slots, status)
                SELECT employer_id, category_id, location_id, title, description, salary_min, salary_max,
                       work_schedule, start_date, end_date, slots, 'OPEN'
                FROM tbl_jobs WHERE id = 801
                """);
        long jobId = jdbc.queryForObject("SELECT MAX(id) FROM tbl_jobs", Long.class);
        jdbc.update("INSERT INTO tbl_applications (job_id, student_id, status) VALUES (?, 802, 'ACCEPTED')", jobId);
        return jobId;
    }

    private void assertFinalState(long jobId, long applications, long notifications) {
        assertThat(jobStatus(jobId)).isEqualTo("FILLED");
        assertThat(countAccepted(jobId)).isEqualTo(1);
        var responseState = "%s: applications=%d, notifications=%d".formatted(
                jobStatus(jobId), countApplications(jobId), countNotifications(jobId));
        assertThat(responseState).isEqualTo("FILLED: applications=%d, notifications=%d".formatted(applications, notifications));
    }

    private long countAccepted(long jobId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM tbl_applications WHERE job_id=? AND status='ACCEPTED'", Long.class, jobId);
    }

    private long countApplications(long jobId) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM tbl_applications WHERE job_id=?", Long.class, jobId);
    }

    private long countNotifications(long jobId) {
        return jdbc.queryForObject("""
                SELECT COUNT(*) FROM tbl_notifications n
                JOIN tbl_applications a ON n.application_id = a.id WHERE a.job_id=?
                """, Long.class, jobId);
    }

    private String jobStatus(long jobId) {
        return jdbc.queryForObject("SELECT status FROM tbl_jobs WHERE id=?", String.class, jobId);
    }

    private ResultActions apply(long jobId) throws Exception {
        return mockMvc.perform(post("/api/v1/jobs/{id}/applications", jobId)
                .with(asUser(803, "second", "STUDENT")).contentType("application/json").content("{}"));
    }

    private ResultActions fill(long jobId) throws Exception {
        return changeJobStatus(jobId, "FILLED");
    }

    private ResultActions changeJobStatus(long jobId, String status) throws Exception {
        return mockMvc.perform(patch("/api/v1/jobs/{id}/status", jobId)
                .with(asUser(801, "owner", "EMPLOYER")).contentType("application/json")
                .content("{\"status\":\"%s\"}".formatted(status)));
    }

    private ResultActions adminChange(long jobId, String status) throws Exception {
        return mockMvc.perform(patch("/api/v1/admin/jobs/{id}/status", jobId)
                .with(asUser(804, "admin", "ADMIN")).contentType("application/json")
                .content("{\"status\":\"%s\"}".formatted(status)));
    }

    private RequestPostProcessor asUser(long id, String name, String role) {
        return authentication(UsernamePasswordAuthenticationToken.authenticated(
                new UserPrincipal(id, name + "@audit.invalid", role), null,
                AuthorityUtils.createAuthorityList("ROLE_" + role)));
    }
}
