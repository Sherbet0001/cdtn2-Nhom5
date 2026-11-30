package com.marketplace.services;

import com.marketplace.entities.ApplicationCv;
import com.marketplace.exceptions.AppException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

record ApplicationCvUpload(String fileName, byte[] pdfData) {

    static ApplicationCvUpload read(MultipartFile file) {
        if (file.isEmpty()) {
            throw new AppException("CV_FILE_EMPTY", "Tệp CV đang trống");
        }
        if (file.getSize() > ApplicationCv.MAX_BYTES) {
            throw new AppException("CV_FILE_TOO_LARGE", "Tệp PDF không được vượt quá 5 MiB");
        }

        String originalName = file.getOriginalFilename();
        if (originalName == null || !originalName.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw unsupportedFormat();
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
            if (bytes.length < 5 || !"%PDF-".equals(new String(bytes, 0, 5, StandardCharsets.US_ASCII))) {
                throw unsupportedFormat();
            }
            try (PDDocument document = Loader.loadPDF(bytes)) {
                if (document.isEncrypted()) {
                    throw encryptedPdf();
                }
                if (document.getNumberOfPages() == 0) {
                    throw invalidPdf();
                }
            }
        } catch (InvalidPasswordException ex) {
            throw encryptedPdf();
        } catch (AppException ex) {
            throw ex;
        } catch (IOException | RuntimeException ex) {
            throw invalidPdf();
        }

        String basename = originalName.replace('\\', '/');
        basename = basename.substring(basename.lastIndexOf('/') + 1);
        String stem = basename.substring(0, basename.length() - 4)
                .replaceAll("[^\\p{L}\\p{M}\\p{N} ._-]", "_").strip();
        int maxStemLength = ApplicationCv.MAX_FILENAME_LENGTH - 4;
        if (stem.codePointCount(0, stem.length()) > maxStemLength) {
            stem = stem.substring(0, stem.offsetByCodePoints(0, maxStemLength)).stripTrailing();
        }
        return new ApplicationCvUpload((stem.isEmpty() ? "CV" : stem) + ".pdf", bytes);
    }

    private static AppException unsupportedFormat() {
        return new AppException("CV_FILE_UNSUPPORTED", "Chỉ hỗ trợ tệp PDF");
    }

    private static AppException encryptedPdf() {
        return new AppException("CV_FILE_ENCRYPTED", "Tệp PDF được mã hóa hoặc yêu cầu mật khẩu");
    }

    private static AppException invalidPdf() {
        return new AppException("CV_FILE_INVALID", "Không thể đọc tệp PDF");
    }
}
