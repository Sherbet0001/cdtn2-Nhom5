package com.marketplace;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.common.PDStream;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import org.apache.pdfbox.pdfwriter.compress.CompressParameters;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;

final class ApplicationCvTestPdf {

    static MockMultipartFile attachment(byte[] data) {
        return new MockMultipartFile("cv", "CV.pdf", "application/pdf", data);
    }

    static byte[] generate(int paddingBytes, boolean encrypted) throws IOException {
        try (PDDocument pdf = new PDDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            pdf.addPage(page);
            byte[] padding = new byte[paddingBytes];
            Arrays.fill(padding, (byte) ' ');
            page.setContents(new PDStream(pdf, new ByteArrayInputStream(padding)));
            if (encrypted) {
                pdf.protect(new StandardProtectionPolicy("fixture-owner", "fixture-viewer", new AccessPermission()));
            }
            pdf.save(output, CompressParameters.NO_COMPRESSION);
            return output.toByteArray();
        }
    }

    static byte[] atSize(int targetBytes) throws IOException {
        int padding = targetBytes - generate(0, false).length;
        byte[] bytes = generate(padding, false);
        return generate(padding + targetBytes - bytes.length, false);
    }

    private ApplicationCvTestPdf() {
    }
}
