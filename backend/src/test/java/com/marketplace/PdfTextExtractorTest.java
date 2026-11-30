package com.marketplace;

import com.marketplace.exceptions.AppException;
import com.marketplace.services.PdfTextExtractor;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PdfTextExtractorTest {

    private final PdfTextExtractor extractor = new PdfTextExtractor();

    @Test
    void extractsTextFromPdf() throws IOException {
        assertThat(extractor.extract(pdf("Demo Student - Java"))).isEqualTo("Demo Student - Java");
    }

    @Test
    void rejectsEmptyFile() {
        rejects(file(new byte[0]), "AI_CV_EMPTY_FILE");
    }

    @Test
    void rejectsOtherFormatsAndInvalidSignatures() {
        rejects(new MockMultipartFile("file", "cv.txt", "text/plain", new byte[]{1}),
                "AI_CV_UNSUPPORTED_FORMAT");
        rejects(file(new byte[]{1}), "AI_CV_UNSUPPORTED_FORMAT");
    }

    @Test
    void rejectsFilesOverFiveMebibytes() {
        rejects(file(new byte[5 * 1024 * 1024 + 1]), "AI_CV_TOO_LARGE");
    }

    @Test
    void rejectsBrokenPdf() {
        rejects(file("%PDF-broken".getBytes(StandardCharsets.US_ASCII)), "AI_CV_INVALID_PDF");
    }

    @Test
    void rejectsPdfWithoutExtractableText() throws IOException {
        rejects(pdf(null), "AI_CV_NO_TEXT");
    }

    private void rejects(MockMultipartFile file, String errorCode) {
        assertThatThrownBy(() -> extractor.extract(file)).isInstanceOfSatisfying(AppException.class,
                exception -> assertThat(exception.getErrorCode()).isEqualTo(errorCode));
    }

    static MockMultipartFile pdf(String text) throws IOException {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage();
            document.addPage(page);
            if (text != null) {
                try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                    stream.beginText();
                    stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                    stream.newLineAtOffset(20, 40);
                    stream.showText(text);
                    stream.endText();
                }
            }
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            document.save(bytes);
            return file(bytes.toByteArray());
        }
    }

    private static MockMultipartFile file(byte[] bytes) {
        return new MockMultipartFile("file", "cv.pdf", "application/pdf", bytes);
    }
}
