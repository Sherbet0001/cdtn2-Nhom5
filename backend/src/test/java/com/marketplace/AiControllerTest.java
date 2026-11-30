package com.marketplace;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.marketplace.dtos.CvExtractionResponse;
import com.marketplace.exceptions.AppException;
import com.marketplace.repositories.UserRepository;
import com.marketplace.security.JwtProvider;
import com.marketplace.services.GeminiClient;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcPrint;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "ai.gemini.api-key=",
        "ai.gemini.model=",
        "spring.datasource.url=jdbc:h2:mem:ai_controller_test;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"
})
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@Transactional
class AiControllerTest {

    private static final String CHAT = "/api/v1/ai/chat";
    private static final String CV = "/api/v1/ai/cv/extract";
    private static final String PROFILE = "/api/v1/profiles/me";
    private static final String STUDENT_EMAIL = "ai-test-student@example.com";
    private static final String EMPLOYER_EMAIL = "ai-test-employer@example.com";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JwtProvider jwt;
    @Autowired UserRepository users;
    @MockitoBean GeminiClient gemini;

    private String studentAuthorization;

    @BeforeEach
    void registerStudent() throws Exception {
        studentAuthorization = authorizationFor(STUDENT_EMAIL, "STUDENT");
    }

    @Test
    void requiresJwtForBothEndpoints() throws Exception {
        mvc.perform(post(CHAT).contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"CV\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(multipart(CV).file(PdfTextExtractorTest.pdf("Demo CV")).param("consent", "true"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(gemini);
    }

    @Test
    void rejectsEmployerForBothEndpoints() throws Exception {
        String employer = authorizationFor(EMPLOYER_EMAIL, "EMPLOYER");
        mvc.perform(post(CHAT).header(HttpHeaders.AUTHORIZATION, employer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"CV\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(multipart(CV).file(PdfTextExtractorTest.pdf("Demo CV")).param("consent", "true")
                        .header(HttpHeaders.AUTHORIZATION, employer))
                .andExpect(status().isForbidden());
        verifyNoInteractions(gemini);
    }

    @Test
    void requiresConsent() throws Exception {
        mvc.perform(multipart(CV).file(PdfTextExtractorTest.pdf("Demo CV"))
                        .header(HttpHeaders.AUTHORIZATION, studentAuthorization))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("AI_CONSENT_REQUIRED"));
        verifyNoInteractions(gemini);
    }

    @Test
    void rejectsInvalidUploads() throws Exception {
        assertUploadError(new MockMultipartFile("file", "cv.txt", "text/plain", new byte[]{1}),
                415, "AI_CV_UNSUPPORTED_FORMAT");
        assertUploadError(new MockMultipartFile("file", "cv.pdf", "application/pdf", new byte[5 * 1024 * 1024 + 1]),
                413, "AI_CV_TOO_LARGE");
        assertUploadError(new MockMultipartFile("file", "cv.pdf", "application/pdf",
                "%PDF-broken".getBytes(StandardCharsets.US_ASCII)), 422, "AI_CV_INVALID_PDF");
        assertUploadError(PdfTextExtractorTest.pdf(null), 422, "AI_CV_NO_TEXT");
        verifyNoInteractions(gemini);
    }

    @Test
    void returnsDraftWithoutChangingProfile() throws Exception {
        when(gemini.extractCv("Demo CV")).thenReturn(
                new CvExtractionResponse("Demo Candidate", null, null, List.of("Java")));
        var before = readProfile();
        mvc.perform(multipart(CV).file(PdfTextExtractorTest.pdf("Demo CV")).param("consent", "true")
                        .header(HttpHeaders.AUTHORIZATION, studentAuthorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Demo Candidate"))
                .andExpect(jsonPath("$.data.school").value(nullValue()))
                .andExpect(jsonPath("$.data.major").value(nullValue()))
                .andExpect(jsonPath("$.data.skills[0]").value("Java"));
        assertThat(readProfile()).isEqualTo(before);
    }

    @Test
    void validatesChatInput() throws Exception {
        for (String message : List.of("   ", "x".repeat(1_001))) {
            mvc.perform(post(CHAT).header(HttpHeaders.AUTHORIZATION, studentAuthorization)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json.writeValueAsString(Map.of("message", message))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value("BAD_REQUEST"));
        }
        verifyNoInteractions(gemini);
    }

    @Test
    void returnsChatReplyForStudent() throws Exception {
        when(gemini.chat("CV")).thenReturn("Viết về kỹ năng đã thực hành.");
        mvc.perform(post(CHAT).header(HttpHeaders.AUTHORIZATION, studentAuthorization)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"  CV  \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.reply").value("Viết về kỹ năng đã thực hành."));
    }

    @ParameterizedTest
    @CsvSource({"AI_UPSTREAM_ERROR,502", "AI_INVALID_RESPONSE,502", "AI_UNAVAILABLE,503",
            "AI_QUOTA_EXCEEDED,503", "AI_TIMEOUT,504"})
    void mapsGeminiErrors(String code, int httpStatus) throws Exception {
        when(gemini.chat("CV")).thenThrow(new AppException(code, "Lỗi mô phỏng"));
        mvc.perform(post(CHAT).header(HttpHeaders.AUTHORIZATION, studentAuthorization)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"CV\"}"))
                .andExpect(status().is(httpStatus))
                .andExpect(jsonPath("$.errorCode").value(code));
    }

    private void assertUploadError(MockMultipartFile file, int httpStatus, String code) throws Exception {
        mvc.perform(multipart(CV).file(file).param("consent", "true")
                        .header(HttpHeaders.AUTHORIZATION, studentAuthorization))
                .andExpect(status().is(httpStatus))
                .andExpect(jsonPath("$.errorCode").value(code));
    }

    @Test
    void missingGeminiConfiguration_preservesProfileAndLeavesProfileApiAvailable() throws Exception {
        var before = readProfile();
        when(gemini.extractCv("Demo CV")).thenThrow(new AppException("AI_UNAVAILABLE", "AI chưa được cấu hình"));
        assertUploadError(PdfTextExtractorTest.pdf("Demo CV"), 503, "AI_UNAVAILABLE");
        assertThat(readProfile()).isEqualTo(before);
    }

    private com.fasterxml.jackson.databind.JsonNode readProfile() throws Exception {
        var result = mvc.perform(get(PROFILE).header(HttpHeaders.AUTHORIZATION, studentAuthorization))
                .andExpect(status().isOk()).andReturn();
        return json.readTree(result.getResponse().getContentAsByteArray()).path("data");
    }

    private String authorizationFor(String email, String role) throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "fullName", "Demo User", "email", email, "password", "Demo-test-1!",
                                "role", role, "companyName", "Demo Company"))))
                .andExpect(status().isCreated());
        var user = users.findByEmail(email).orElseThrow();
        return "Bearer " + jwt.generateToken(user.getId(), email, role);
    }
}
