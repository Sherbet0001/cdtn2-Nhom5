package com.marketplace;

import com.marketplace.dtos.CvExtractionResponse;
import com.marketplace.exceptions.AppException;
import com.marketplace.services.AiService;
import com.marketplace.services.GeminiClient;
import com.marketplace.services.PdfTextExtractor;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiServiceTest {

    @Mock PdfTextExtractor pdf;
    @Mock GeminiClient gemini;
    @InjectMocks AiService service;

    private final MockMultipartFile file = new MockMultipartFile("file", new byte[]{1});

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"false", "yes"})
    void requiresExplicitConsent(String consent) {
        assertRejected(() -> service.extractCv(file, consent), "AI_CONSENT_REQUIRED");
        verifyNoInteractions(pdf, gemini);
    }

    @Test
    void invalidPdfNeverReachesGemini() {
        when(pdf.extract(file)).thenThrow(new AppException("AI_CV_INVALID_PDF", "PDF lỗi"));
        assertRejected(() -> service.extractCv(file, "true"), "AI_CV_INVALID_PDF");
        verifyNoInteractions(gemini);
    }

    @Test
    void returnsDraftFromExtractedText() {
        CvExtractionResponse draft = new CvExtractionResponse("Demo Student", null, null, List.of("Java"));
        when(pdf.extract(file)).thenReturn("Demo CV");
        when(gemini.extractCv("Demo CV")).thenReturn(draft);
        assertThat(service.extractCv(file, "true")).isEqualTo(draft);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  \t"})
    void rejectsBlankQuestions(String question) {
        assertRejected(() -> service.chat(question), "BAD_REQUEST");
        verifyNoInteractions(gemini);
    }

    @Test
    void rejectsQuestionOverLimit() {
        assertRejected(() -> service.chat("x".repeat(1_001)), "BAD_REQUEST");
        verifyNoInteractions(gemini);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 1000})
    void acceptsTrimmedQuestionAtBoundaries(int length) {
        String question = "x".repeat(length);
        when(gemini.chat(question)).thenReturn("Demo reply");
        assertThat(service.chat("  " + question + "  ").reply()).isEqualTo("Demo reply");
        verify(gemini).chat(question);
    }

    private void assertRejected(Runnable action, String code) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(AppException.class,
                exception -> assertThat(exception.getErrorCode()).isEqualTo(code));
    }
}
