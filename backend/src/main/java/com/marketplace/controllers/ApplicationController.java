package com.marketplace.controllers;

import com.marketplace.dtos.ApiResponse;
import com.marketplace.dtos.ApplicationResponse;
import com.marketplace.dtos.ApplyJobRequest;
import com.marketplace.dtos.UpdateApplicationStatusRequest;
import com.marketplace.entities.ApplicationCv;
import com.marketplace.exceptions.AppException;
import com.marketplace.security.UserPrincipal;
import com.marketplace.services.ApplicationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * REST Controller cung cấp các API Ứng tuyển việc làm, Theo dõi lịch sử ứng tuyển cho Sinh viên
 * và Duyệt hồ sơ cho Nhà tuyển dụng (FR-12, FR-13, FR-14, FR-19, FR-21, FR-22).
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ApplicationController {

    private final ApplicationService applicationService;

    @PostMapping(value = "/jobs/{jobId}/applications", consumes = "!multipart/form-data")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<ApplicationResponse>> applyJob(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("jobId") Long jobId,
            @Valid @RequestBody(required = false) ApplyJobRequest request) {
        ApplicationResponse application = applicationService.applyJob(currentUser.getId(), jobId, request);
        return applicationCreated(application);
    }

    @PostMapping(value = "/jobs/{jobId}/applications", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<ApplicationResponse>> applyJobWithCv(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("jobId") Long jobId,
            @Valid @ModelAttribute ApplyJobRequest request,
            @RequestParam(name = "cv", required = false) List<MultipartFile> files) {
        if (files != null && files.size() > 1) {
            throw new AppException("BAD_REQUEST", "Mỗi hồ sơ chỉ được đính kèm một tệp CV");
        }
        MultipartFile file = files == null || files.isEmpty() ? null : files.get(0);
        return applicationCreated(applicationService.applyJob(currentUser.getId(), jobId, request, file));
    }

    private ResponseEntity<ApiResponse<ApplicationResponse>> applicationCreated(ApplicationResponse application) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Nộp hồ sơ ứng tuyển thành công", application));
    }

    @GetMapping("/applications/mine")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<List<ApplicationResponse>>> getMyApplications(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @RequestParam(name = "status", required = false) String status) {
        List<ApplicationResponse> applications = applicationService.getMyApplications(
                currentUser.getId(),
                status
        );
        return ResponseEntity.ok(ApiResponse.success("Lấy danh sách hồ sơ ứng tuyển của bạn thành công", applications));
    }

    @GetMapping("/applications/{id}")
    @PreAuthorize("hasAnyRole('STUDENT', 'EMPLOYER')")
    public ResponseEntity<ApiResponse<ApplicationResponse>> getApplicationDetail(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("id") Long id) {
        ApplicationResponse application = applicationService.getApplicationById(currentUser.getId(), id);
        return ResponseEntity.ok(ApiResponse.success("Lấy chi tiết hồ sơ ứng tuyển thành công", application));
    }

    @GetMapping("/applications/{id}/cv")
    @PreAuthorize("hasAnyRole('STUDENT', 'EMPLOYER')")
    public ResponseEntity<byte[]> getApplicationCv(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("id") Long id) {
        ApplicationCv cv = applicationService.getApplicationCv(currentUser.getId(), id);
        ContentDisposition disposition = ContentDisposition.inline()
                .filename(cv.getFileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(cv.getPdfData());
    }

    @GetMapping("/jobs/{jobId}/applications")
    @PreAuthorize("hasRole('EMPLOYER')")
    public ResponseEntity<ApiResponse<List<ApplicationResponse>>> getJobApplications(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("jobId") Long jobId) {
        List<ApplicationResponse> applications = applicationService.getJobApplicationsForEmployer(
                currentUser.getId(),
                jobId
        );
        return ResponseEntity.ok(ApiResponse.success("Lấy danh sách ứng viên thành công", applications));
    }

    @PatchMapping("/applications/{id}/status")
    @PreAuthorize("hasRole('EMPLOYER')")
    public ResponseEntity<ApiResponse<ApplicationResponse>> updateApplicationStatus(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateApplicationStatusRequest request) {
        ApplicationResponse updated = applicationService.updateApplicationStatus(
                currentUser.getId(),
                id,
                request
        );
        return ResponseEntity.ok(ApiResponse.success("Cập nhật trạng thái hồ sơ ứng tuyển thành công", updated));
    }
}
