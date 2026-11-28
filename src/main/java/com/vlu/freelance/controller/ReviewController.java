package com.vlu.freelance.controller;

import com.vlu.freelance.dto.ReviewRequest;
import com.vlu.freelance.dto.ReviewResponse;
import com.vlu.freelance.service.ReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/reviews")
@Tag(name = "Review Module", description = "Đánh giá hai chiều giữa Sinh viên và Nhà tuyển dụng (FR-15, FR-24)")
public class ReviewController {

    @Autowired
    private ReviewService reviewService;

    private Long getUserId(Principal principal, String headerUserId) {
        if (principal != null && principal.getName() != null) {
            try {
                return Long.parseLong(principal.getName());
            } catch (NumberFormatException ignored) {}
        }
        if (headerUserId != null && !headerUserId.trim().isEmpty()) {
            try {
                return Long.parseLong(headerUserId.trim());
            } catch (NumberFormatException ignored) {}
        }
        return 5L;
    }

    @PostMapping
    @Operation(summary = "Gửi đánh giá sau khi công việc COMPLETED (FR-15, FR-24)")
    public ResponseEntity<ReviewResponse> createReview(
            @Valid @RequestBody ReviewRequest request,
            Principal principal,
            @RequestHeader(value = "X-User-Id", required = false) String headerUserId
    ) {
        Long reviewerId = getUserId(principal, headerUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(reviewService.createReview(request, reviewerId));
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "Xem danh sách đánh giá của một người dùng")
    public ResponseEntity<Page<ReviewResponse>> getReviewsByUser(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(reviewService.getReviewsForUser(
                userId, PageRequest.of(page, size, Sort.by("createdAt").descending())));
    }

    @GetMapping("/user/{userId}/summary")
    @Operation(summary = "Xem điểm trung bình và tổng lượt đánh giá của người dùng")
    public ResponseEntity<Map<String, Object>> getUserRatingSummary(@PathVariable Long userId) {
        return ResponseEntity.ok(reviewService.getUserRatingSummary(userId));
    }
}
