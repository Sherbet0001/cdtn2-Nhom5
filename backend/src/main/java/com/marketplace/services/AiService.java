package com.marketplace.services;

import com.marketplace.dtos.AiChatResponse;
import com.marketplace.dtos.CvExtractionResponse;
import com.marketplace.exceptions.AppException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class AiService {

    private static final int MAX_MESSAGE_LENGTH = 1_000;

    private final PdfTextExtractor pdfTextExtractor;
    private final GeminiClient geminiClient;

    public CvExtractionResponse extractCv(MultipartFile file, String consent) {
        if (!"true".equals(consent)) {
            throw new AppException("AI_CONSENT_REQUIRED", "Bạn cần đồng ý gửi văn bản CV đến Gemini");
        }
        return geminiClient.extractCv(pdfTextExtractor.extract(file));
    }

    public AiChatResponse chat(String message) {
        String question = message == null ? "" : message.strip();
        if (question.isBlank() || question.length() > MAX_MESSAGE_LENGTH) {
            throw new AppException("BAD_REQUEST", "Câu hỏi phải có từ 1 đến 1.000 ký tự");
        }
        return new AiChatResponse(geminiClient.chat(question));
    }
}
