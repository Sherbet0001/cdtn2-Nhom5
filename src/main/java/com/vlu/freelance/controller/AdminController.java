package com.vlu.freelance.controller;

import com.vlu.freelance.dto.JobResponse;
import com.vlu.freelance.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Admin Management (FR-27, FR-31)", description = "Các API dành cho Quản trị viên hệ thống kiểm duyệt tin và thống kê")
@CrossOrigin(origins = "*")
public class AdminController {

    @Autowired
    private AdminService adminService;

    /**
     * FR-27: Admin xem danh sách tất cả tin tuyển dụng ở mọi trạng thái
     */
    @GetMapping("/jobs")
    @Operation(summary = "FR-27: Lấy danh sách toàn bộ tin tuyển dụng (bao gồm OPEN, FILLED, CLOSED, COMPLETED, HIDDEN)")
    public ResponseEntity<Page<JobResponse>> getAllJobs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction
    ) {
        Sort.Direction dir = direction.equalsIgnoreCase("asc") ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(dir, sortBy));
        return ResponseEntity.ok(adminService.getAllJobs(pageable));
    }

    /**
     * FR-27: Admin ẩn tin vi phạm hoặc khôi phục tin
     */
    @PatchMapping("/jobs/{id}/status")
    @Operation(summary = "FR-27: Ẩn tin vi phạm (HIDDEN) hoặc khôi phục (RESTORE/OPEN)")
    public ResponseEntity<Map<String, Object>> updateJobStatusByAdmin(
            @PathVariable Long id,
            @RequestBody Map<String, String> body
    ) {
        String targetStatus = body.getOrDefault("status", "HIDDEN");
        return ResponseEntity.ok(adminService.updateJobStatusByAdmin(id, targetStatus));
    }

    /**
     * FR-31: Thống kê tổng quan hệ thống
     */
    @GetMapping("/stats")
    @Operation(summary = "FR-31: Thống kê số lượng sinh viên, nhà tuyển dụng, tin tuyển dụng và hồ sơ ứng tuyển")
    public ResponseEntity<Map<String, Object>> getSystemStats() {
        return ResponseEntity.ok(adminService.getSystemStats());
    }
}
