package com.marketplace.controllers;

import com.marketplace.dtos.AiChatRequest;
import com.marketplace.dtos.AiChatResponse;
import com.marketplace.dtos.ApiResponse;
import com.marketplace.dtos.CvExtractionResponse;
import com.marketplace.services.AiService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiService aiService;

    @PostMapping(value = "/cv/extract", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<CvExtractionResponse> extract(
            @RequestParam(value = "file", required = false) MultipartFile file,
            @RequestParam(value = "consent", defaultValue = "false") String consent) {
        return ApiResponse.success("Đã tạo bản nháp hồ sơ từ CV", aiService.extractCv(file, consent));
    }

    @PostMapping("/chat")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<AiChatResponse> chat(@RequestBody AiChatRequest request) {
        return ApiResponse.success("Tư vấn thành công", aiService.chat(request.message()));
    }
}
