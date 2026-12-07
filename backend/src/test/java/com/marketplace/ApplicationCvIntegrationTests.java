package com.marketplace;

import com.jayway.jsonpath.JsonPath;
import com.marketplace.entities.ApplicationCv;
import com.marketplace.repositories.ApplicationCvRepository;
import com.marketplace.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.UUID;

import static com.marketplace.ApplicationCvTestPdf.attachment;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:application_cv;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class ApplicationCvIntegrationTests {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @MockitoSpyBean
    private ApplicationCvRepository cvRepository;

    private long jobId;

    @BeforeEach
    void createOpenJob() {
        String title = "CV test " + UUID.randomUUID();
        jdbc.update("""
                INSERT INTO tbl_jobs (employer_id, category_id, location_id, title, description,
                    salary_min, salary_max, salary_unit, work_schedule, start_date, end_date, slots, status, created_at, updated_at)
                SELECT 2, category_id, location_id, ?, description, salary_min, salary_max,
                    salary_unit, work_schedule, start_date, end_date, slots, 'OPEN', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
                FROM tbl_jobs WHERE id = 1
                """, title);
        jobId = jdbc.queryForObject("SELECT id FROM tbl_jobs WHERE title = ?", Long.class, title);
    }

    @Test
    void submit_pdfAtSizeLimit_exposesFileOnlyToOwners() throws Exception {
        byte[] pdf = ApplicationCvTestPdf.atSize(ApplicationCv.MAX_BYTES);
        assertThat(pdf).hasSize(ApplicationCv.MAX_BYTES);
        var unicodeCv = new MockMultipartFile("cv", "..\\CV tiếng Việt.pdf", "application/pdf", pdf);
        String response = mvc.perform(submit(4, unicodeCv).param("coverLetter", " Thư giới thiệu "))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.cvFileName").value("CV tiếng Việt.pdf"))
                .andExpect(jsonPath("$.data.coverLetter").value("Thư giới thiệu"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        int id = JsonPath.read(response, "$.data.id");

        mvc.perform(get("/api/v1/jobs/{id}/applications", jobId).with(asUser(2, "EMPLOYER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].cvFileName").value("CV tiếng Việt.pdf"))
                .andExpect(jsonPath("$.data[0].pdfData").doesNotExist());
        mvc.perform(get("/api/v1/applications/{id}", id).with(asUser(4, "STUDENT")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.cvFileName").value("CV tiếng Việt.pdf"));

        String cv = jdbc.queryForObject("SELECT cv_content FROM tbl_profiles WHERE user_id = 4", String.class);
        jdbc.update("UPDATE tbl_profiles SET cv_content = 'CV văn bản đã sửa' WHERE user_id = 4");
        try {
            mvc.perform(get("/api/v1/applications/{id}/cv", id).with(asUser(2, "EMPLOYER")))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Cache-Control", "no-store"))
                    .andExpect(content().contentType("application/pdf"))
                    .andExpect(content().bytes(pdf));
        } finally {
            jdbc.update("UPDATE tbl_profiles SET cv_content = ? WHERE user_id = 4", cv);
        }
        mvc.perform(get("/api/v1/applications/{id}/cv", id).with(asUser(4, "STUDENT")))
                .andExpect(status().isOk()).andExpect(content().bytes(pdf));
        for (var outsider : new RequestPostProcessor[]{asUser(3, "EMPLOYER"), asUser(5, "STUDENT"), asUser(1, "ADMIN")}) {
            mvc.perform(get("/api/v1/applications/{id}/cv", id).with(outsider))
                    .andExpect(status().isForbidden()).andExpect(jsonPath("$.errorCode").value("FORBIDDEN_RESOURCE"));
        }
        mvc.perform(get("/api/v1/applications/{id}/cv", id)).andExpect(status().isUnauthorized());
        mvc.perform(submit(4, attachment(pdf))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("APPLICATION_CONFLICT"));
    }

    @Test
    void submit_invalidFiles_returnsValidationErrorsWithoutCreatingApplication() throws Exception {
        byte[] validPdf = ApplicationCvTestPdf.generate(0, false);
        mvc.perform(submit(4, attachment(new byte[0])))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errorCode").value("CV_FILE_EMPTY"));
        mvc.perform(submit(4, attachment(Arrays.copyOf(validPdf, ApplicationCv.MAX_BYTES + 1))))
                .andExpect(status().isPayloadTooLarge()).andExpect(jsonPath("$.errorCode").value("CV_FILE_TOO_LARGE"));
        mvc.perform(submit(4, attachment("not pdf".getBytes(StandardCharsets.US_ASCII))))
                .andExpect(status().isUnsupportedMediaType()).andExpect(jsonPath("$.errorCode").value("CV_FILE_UNSUPPORTED"));
        mvc.perform(submit(4, attachment("%PDF-1.7 broken".getBytes(StandardCharsets.US_ASCII))))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.errorCode").value("CV_FILE_INVALID"));
        mvc.perform(submit(4, attachment(ApplicationCvTestPdf.generate(0, true))))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.errorCode").value("CV_FILE_ENCRYPTED"));
        mvc.perform(submit(4, attachment(validPdf)).file(attachment(validPdf)))
                .andExpect(status().isBadRequest());
        mvc.perform(submit(4, attachment(validPdf)).param("coverLetter", "x".repeat(2001)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));
        assertThat(countApplications()).isZero();
    }

    @Test
    void submit_FR12_withPdf_keepsProfileAndJobRequirements() throws Exception {
        byte[] pdf = ApplicationCvTestPdf.generate(0, false);
        String cv = jdbc.queryForObject("SELECT cv_content FROM tbl_profiles WHERE user_id = 4", String.class);
        jdbc.update("UPDATE tbl_profiles SET cv_content = ' ' WHERE user_id = 4");
        try {
            mvc.perform(submit(4, attachment(pdf))).andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode").value("CV_REQUIRED"));
        } finally {
            jdbc.update("UPDATE tbl_profiles SET cv_content = ? WHERE user_id = 4", cv);
        }
        jdbc.update("UPDATE tbl_jobs SET status = 'CLOSED' WHERE id = ?", jobId);
        mvc.perform(submit(4, attachment(pdf))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("JOB_NOT_OPEN"));
        assertThat(countApplications()).isZero();
    }

    @Test
    void submit_cvPersistenceFails_rollsBackApplicationAndNotification() throws Exception {
        long notificationCount = jdbc.queryForObject("SELECT COUNT(*) FROM tbl_notifications", Long.class);
        doThrow(new IllegalStateException("Synthetic CV persistence failure")).when(cvRepository).save(any(ApplicationCv.class));

        mvc.perform(submit(4, attachment(ApplicationCvTestPdf.generate(0, false))))
                .andExpect(status().isInternalServerError());
        assertThat(countApplications()).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM tbl_notifications", Long.class))
                .isEqualTo(notificationCount);
    }

    @Test
    void getCv_existingApplicationWithoutAttachment_returnsNotFound() throws Exception {
        mvc.perform(get("/api/v1/applications/1").with(asUser(4, "STUDENT")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.cvFileName").doesNotExist());
        mvc.perform(get("/api/v1/applications/1/cv").with(asUser(4, "STUDENT")))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.errorCode").value("CV_FILE_NOT_FOUND"));
    }

    private long countApplications() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM tbl_applications WHERE job_id = ?", Long.class, jobId);
    }

    private MockMultipartHttpServletRequestBuilder submit(long studentId, MockMultipartFile file) {
        var request = multipart("/api/v1/jobs/{id}/applications", jobId).file(file);
        request.with(asUser(studentId, "STUDENT"));
        return request;
    }

    private RequestPostProcessor asUser(long id, String role) {
        return authentication(UsernamePasswordAuthenticationToken.authenticated(
                new UserPrincipal(id, "cv-test-" + id + "@example.invalid", role), null,
                AuthorityUtils.createAuthorityList("ROLE_" + role)));
    }
}
