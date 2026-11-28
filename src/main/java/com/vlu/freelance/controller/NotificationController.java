package com.vlu.freelance.controller;

import com.vlu.freelance.entity.Notification;
import com.vlu.freelance.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "Notification Module", description = "Quản lý thông báo hệ thống (FR-06)")
public class NotificationController {

    @Autowired
    private NotificationService notificationService;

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

    @GetMapping
    @Operation(summary = "Xem danh sách thông báo của người dùng hiện tại (FR-06)")
    public ResponseEntity<Page<Notification>> getMyNotifications(
            Principal principal,
            @RequestHeader(value = "X-User-Id", required = false) String headerUserId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Long userId = getUserId(principal, headerUserId);
        return ResponseEntity.ok(notificationService.getMyNotifications(
                userId, PageRequest.of(page, size, Sort.by("createdAt").descending())));
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Đếm số lượng thông báo chưa đọc (FR-06)")
    public ResponseEntity<Map<String, Long>> getUnreadCount(
            Principal principal,
            @RequestHeader(value = "X-User-Id", required = false) String headerUserId
    ) {
        Long userId = getUserId(principal, headerUserId);
        return ResponseEntity.ok(Map.of("unreadCount", notificationService.getUnreadCount(userId)));
    }

    @PatchMapping("/{id}/read")
    @Operation(summary = "Đánh dấu một thông báo là đã đọc (FR-06)")
    public ResponseEntity<Notification> markAsRead(
            @PathVariable Long id,
            Principal principal,
            @RequestHeader(value = "X-User-Id", required = false) String headerUserId
    ) {
        Long userId = getUserId(principal, headerUserId);
        return ResponseEntity.ok(notificationService.markAsRead(id, userId));
    }

    @PatchMapping("/read-all")
    @Operation(summary = "Đánh dấu tất cả thông báo là đã đọc (FR-06)")
    public ResponseEntity<Map<String, Object>> markAllAsRead(
            Principal principal,
            @RequestHeader(value = "X-User-Id", required = false) String headerUserId
    ) {
        Long userId = getUserId(principal, headerUserId);
        int updated = notificationService.markAllAsRead(userId);
        return ResponseEntity.ok(Map.of("updatedCount", updated, "message", "Đã đánh dấu đọc tất cả thông báo"));
    }
}
