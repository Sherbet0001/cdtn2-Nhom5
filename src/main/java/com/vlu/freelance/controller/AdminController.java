package com.vlu.freelance.controller;

import com.vlu.freelance.dto.JobResponse;
import com.vlu.freelance.dto.ReviewResponse;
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
@Tag(name = "Admin Management (FR-25..27, FR-30, FR-31)", description = "Các API dành cho Quản trị viên hệ thống quản lý user, kiểm duyệt tin/đánh giá và thống kê")
@CrossOrigin(origins = "*")
public class AdminController {

    @Autowired
    private AdminService adminService;

    /**
     * FR-25: Admin xem danh sách người dùng
     */
    @GetMapping("/users")
    @Operation(summary = "FR-25: Lấy danh sách tài khoản người dùng (STUDENT, EMPLOYER, ADMIN)")
    public ResponseEntity<Page<Map<String, Object>>> getAllUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(adminService.getAllUsers(
                PageRequest.of(page, size, Sort.by("id").ascending())));
    }

    /**
     * FR-26: Admin khóa / mở khóa tài khoản người dùng
     */
    @PatchMapping("/users/{id}/status")
    @Operation(summary = "FR-26: Khóa (LOCKED) hoặc mở khóa (ACTIVE) tài khoản người dùng")
    public ResponseEntity<Map<String, Object>> updateUserStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body
    ) {
        String status = body.getOrDefault("status", "LOCKED");
        return ResponseEntity.ok(adminService.updateUserStatus(id, status));
    }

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
     * FR-30: Admin xem danh sách đánh giá và ẩn/hiện đánh giá vi phạm
     */
    @GetMapping("/reviews")
    @Operation(summary = "FR-30: Lấy danh sách tất cả đánh giá trong hệ thống")
    public ResponseEntity<Page<ReviewResponse>> getAllReviews(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(adminService.getAllReviews(
                PageRequest.of(page, size, Sort.by("createdAt").descending())));
    }

    @PatchMapping("/reviews/{id}/visibility")
    @Operation(summary = "FR-30: Ẩn (hidden=true) hoặc hiện (hidden=false) đánh giá vi phạm")
    public ResponseEntity<ReviewResponse> updateReviewVisibility(
            @PathVariable Long id,
            @RequestBody Map<String, Boolean> body
    ) {
        boolean hidden = Boolean.TRUE.equals(body.get("hidden"));
        return ResponseEntity.ok(adminService.updateReviewVisibility(id, hidden));
    }

    /**
     * FR-31: Thống kê tổng quan hệ thống
     */
    @GetMapping("/stats")
    @Operation(summary = "FR-31: Thống kê số lượng sinh viên, nhà tuyển dụng, tin tuyển dụng, đánh giá và hồ sơ ứng tuyển")
    public ResponseEntity<Map<String, Object>> getSystemStats() {
        return ResponseEntity.ok(adminService.getSystemStats());
    }
}
