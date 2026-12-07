package com.marketplace.services;

import com.marketplace.exceptions.AppException;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
public class PdfTextExtractor {

    private static final long MAX_BYTES = 5 * 1024 * 1024;
    private static final int MAX_PAGES = 20;
    private static final int MAX_CHARS = 20_000;
    private static final byte[] PDF_SIGNATURE = "%PDF-".getBytes(StandardCharsets.US_ASCII);

    public String extract(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new AppException("AI_CV_EMPTY_FILE", "Tệp CV đang trống");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new AppException("AI_CV_TOO_LARGE", "Tệp PDF không được vượt quá 5 MiB");
        }
        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase(Locale.ROOT).endsWith(".pdf")
                || !"application/pdf".equalsIgnoreCase(file.getContentType())) {
            throw unsupportedFormat();
        }

        try {
            byte[] bytes = file.getBytes();
            if (bytes.length < PDF_SIGNATURE.length
                    || !Arrays.equals(bytes, 0, PDF_SIGNATURE.length, PDF_SIGNATURE, 0, PDF_SIGNATURE.length)) {
                throw unsupportedFormat();
            }

            try (PDDocument document = Loader.loadPDF(bytes)) {
                if (document.isEncrypted()) {
                    throw encryptedPdf();
                }
                if (document.getNumberOfPages() > MAX_PAGES) {
                    throw new AppException("AI_CV_TEXT_LIMIT", "CV không được vượt quá 20 trang");
                }
                BoundedTextWriter writer = new BoundedTextWriter();
                new PDFTextStripper().writeText(document, writer);
                String text = writer.text.toString().strip();
                if (text.isBlank()) {
                    throw new AppException("AI_CV_NO_TEXT", "Không trích xuất được văn bản từ CV PDF");
                }
                return text;
            }
        } catch (InvalidPasswordException ex) {
            throw encryptedPdf();
        } catch (AppException ex) {
            throw ex;
        } catch (IOException | RuntimeException ex) {
            throw new AppException("AI_CV_INVALID_PDF", "Không thể đọc tệp PDF");
        }
    }

    private AppException unsupportedFormat() {
        return new AppException("AI_CV_UNSUPPORTED_FORMAT", "Chỉ hỗ trợ tệp PDF");
    }

    private AppException encryptedPdf() {
        return new AppException("AI_CV_ENCRYPTED", "Tệp PDF được mã hóa hoặc yêu cầu mật khẩu");
    }

    private static final class BoundedTextWriter extends Writer {
        private final StringBuilder text = new StringBuilder();

        @Override
        public void write(char[] buffer, int offset, int length) {
            if (length > MAX_CHARS - text.length()) {
                throw new AppException("AI_CV_TEXT_LIMIT", "Văn bản CV không được vượt quá 20.000 ký tự");
            }
            text.append(buffer, offset, length);
        }

        @Override
        public void flush() {
        }

        @Override
        public void close() {
        }
    }
}
