package com.marketplace;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.marketplace.dtos.CvExtractionResponse;
import com.marketplace.exceptions.AppException;
import com.marketplace.exceptions.GeminiException;
import com.marketplace.services.GeminiClient;
import java.net.SocketTimeoutException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.mock.http.client.MockClientHttpResponse;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GeminiClientTest {

    private final ObjectMapper json = new ObjectMapper();

    @Test
    void extractsNullableFieldsAndDeduplicatesSkills() {
        RestClient.Builder builder = RestClient.builder().requestInterceptor((request, body, execution) -> {
            JsonNode payload = json.readTree(body);
            JsonNode config = payload.path("generationConfig");
            assertThat(config.path("thinkingConfig").path("thinkingLevel").asText()).isEqualTo("MINIMAL");
            assertThat(config.path("maxOutputTokens").asInt()).isEqualTo(2048);
            assertThat(payload.path("generationConfig").path("responseMimeType").asText())
                    .isEqualTo("application/json");
            assertThat(payload.path("generationConfig").path("responseJsonSchema").path("required").size())
                    .isEqualTo(4);
            assertThat(payload.path("contents").path(0).path("parts").path(0).path("text").asText())
                    .isEqualTo("Demo CV");
            return reply("""
                    {"fullName":" Demo Student ","school":null,"major":null,
                     "skills":["Java","java"," React ",""]}
                    """, "STOP");
        });
        GeminiClient client = new GeminiClient(builder, json, "test-only", "gemini-3.5-flash");
        assertThat(client.extractCv("Demo CV"))
                .isEqualTo(new CvExtractionResponse("Demo Student", null, null, List.of("Java", "React")));
    }

    @Test
    void sendsOnlyCurrentQuestionAndReturnsPlainText() {
        GeminiClient client = client((request, body, execution) -> {
            assertThat(request.getURI().toString()).isEqualTo(
                    "https://generativelanguage.googleapis.com/v1beta/models/gemini-test:generateContent");
            assertThat(request.getHeaders().containsKey("x-goog-api-key")).isTrue();
            assertThat(request.getHeaders().containsKey(HttpHeaders.AUTHORIZATION)).isFalse();
            JsonNode payload = json.readTree(body);
            assertThat(payload.path("contents").size()).isEqualTo(1);
            assertThat(payload.path("contents").path(0).path("parts").path(0).path("text").asText())
                    .isEqualTo("Tin nào đang mở?");
            assertThat(payload.path("systemInstruction").toString()).contains("/jobs");
            assertThat(payload.path("generationConfig").has("responseJsonSchema")).isFalse();
            assertThat(payload.path("generationConfig").has("thinkingConfig")).isFalse();
            return reply(" Xem trang /jobs. ", "STOP");
        });
        assertThat(client.chat("Tin nào đang mở?")).isEqualTo("Xem trang /jobs.");
    }

    @Test
    void requestsMinimalThinkingForGemini35FlashChat() {
        RestClient.Builder builder = RestClient.builder().requestInterceptor((request, body, execution) -> {
            JsonNode config = json.readTree(body).path("generationConfig");
            assertThat(config.path("thinkingConfig").path("thinkingLevel").asText()).isEqualTo("MINIMAL");
            assertThat(config.path("maxOutputTokens").asInt()).isEqualTo(1024);
            return reply("Demo answer", "STOP");
        });
        GeminiClient client = new GeminiClient(builder, json, "test-only", "gemini-3.5-flash");
        assertThat(client.chat("Demo question")).isEqualTo("Demo answer");
    }

    @Test
    void mapsTimeoutWhileReadingResponseBody() {
        GeminiClient client = client((request, body, execution) -> {
            throw new RestClientException("Body read failed", new SocketTimeoutException());
        });
        assertRejected(() -> client.chat("Demo question"), "AI_TIMEOUT");
    }

    @Test
    void recordsErrorTypeWithoutExceptionMessage() {
        GeminiClient client = client((request, body, execution) -> {
            throw new RestClientException("Private message", new IllegalArgumentException("Private cause"));
        });
        assertThatThrownBy(() -> client.chat("Demo question")).isInstanceOfSatisfying(
                GeminiException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo("AI_INVALID_RESPONSE");
                    assertThat(exception.getDiagnostic()).isEqualTo("invalid_upstream_body_IllegalArgumentException");
                });
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "not JSON", "{\"fullName\":null,\"school\":null,\"major\":null,\"skills\":[1]}"})
    void rejectsInvalidCvResponse(String response) {
        GeminiClient client = client((request, body, execution) -> reply(response, "STOP"));
        assertRejected(() -> client.extractCv("Demo CV"), "AI_INVALID_RESPONSE");
    }

    @Test
    void rejectsTruncatedChatResponse() {
        GeminiClient client = client((request, body, execution) -> reply("Partial", "MAX_TOKENS"));
        assertRejected(() -> client.chat("Demo question"), "AI_INVALID_RESPONSE");
    }

    @Test
    void rejectsEmptyChatCandidateList() {
        GeminiClient client = client((request, body, execution) ->
                response("{\"candidates\":[]}".getBytes(java.nio.charset.StandardCharsets.UTF_8), HttpStatus.OK));
        assertRejected(() -> client.chat("Demo question"), "AI_INVALID_RESPONSE");
    }

    @Test
    void rejectsMissingConfigurationWithoutHttpCall() {
        RestClient.Builder builder = RestClient.builder().requestInterceptor((request, body, execution) -> {
            throw new AssertionError("Không được gửi request khi thiếu cấu hình");
        });
        GeminiClient client = new GeminiClient(builder, json, "", "gemini-test");
        assertRejected(() -> client.chat("Demo question"), "AI_UNAVAILABLE");
    }

    @Test
    void mapsQuota() {
        GeminiClient client = client((request, body, execution) ->
                response(new byte[0], HttpStatus.TOO_MANY_REQUESTS));
        assertRejected(() -> client.chat("Demo question"), "AI_QUOTA_EXCEEDED");
    }

    @Test
    void mapsUpstreamFailure() {
        GeminiClient client = client((request, body, execution) ->
                response(new byte[0], HttpStatus.NOT_FOUND));
        assertThatThrownBy(() -> client.extractCv("Demo CV")).isInstanceOfSatisfying(
                GeminiException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo("AI_UPSTREAM_ERROR");
                    assertThat(exception.getDiagnostic()).isEqualTo("upstream_http_404");
                    assertThat(exception.getModel()).isEqualTo("gemini-test");
                });
    }

    @Test
    void mapsTimeout() {
        GeminiClient client = client((request, body, execution) -> { throw new SocketTimeoutException(); });
        assertRejected(() -> client.chat("Demo question"), "AI_TIMEOUT");
    }

    private GeminiClient client(ClientHttpRequestInterceptor interceptor) {
        return new GeminiClient(RestClient.builder().requestInterceptor(interceptor), json, "test-only", "gemini-test");
    }

    private MockClientHttpResponse reply(String text, String finishReason) throws java.io.IOException {
        var body = json.createObjectNode();
        body.putArray("candidates").addObject().put("finishReason", finishReason)
                .putObject("content").putArray("parts").addObject().put("text", text);
        return response(json.writeValueAsBytes(body), HttpStatus.OK);
    }

    private MockClientHttpResponse response(byte[] body, HttpStatus status) {
        var response = new MockClientHttpResponse(body, status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        return response;
    }

    private void assertRejected(Runnable action, String code) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(AppException.class,
                exception -> assertThat(exception.getErrorCode()).isEqualTo(code));
    }
}
