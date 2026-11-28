package com.vlu.freelance.controller;

import com.vlu.freelance.dto.ProfileResponse;
import com.vlu.freelance.dto.ProfileUpdateRequest;
import com.vlu.freelance.service.ProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequestMapping("/api/v1/profiles")
@Tag(name = "Profile Module", description = "Quản lý hồ sơ sinh viên & nhà tuyển dụng (FR-05, FR-11, FR-16, FR-20)")
public class ProfileController {

    @Autowired
    private ProfileService profileService;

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
        return 2L;
    }

    @GetMapping("/me")
    @Operation(summary = "Xem hồ sơ của bản thân (FR-05, FR-11, FR-16)")
    public ResponseEntity<ProfileResponse> getMyProfile(
            Principal principal,
            @RequestHeader(value = "X-User-Id", required = false) String headerUserId
    ) {
        return ResponseEntity.ok(profileService.getProfileByUserId(getUserId(principal, headerUserId)));
    }

    @PutMapping("/me")
    @Operation(summary = "Cập nhật hồ sơ cá nhân / CV / doanh nghiệp (FR-05, FR-16)")
    public ResponseEntity<ProfileResponse> updateMyProfile(
            @Valid @RequestBody ProfileUpdateRequest request,
            Principal principal,
            @RequestHeader(value = "X-User-Id", required = false) String headerUserId
    ) {
        return ResponseEntity.ok(profileService.updateMyProfile(getUserId(principal, headerUserId), request));
    }

    @GetMapping("/{userId}")
    @Operation(summary = "Xem hồ sơ công khai hoặc hồ sơ ứng viên theo userId (FR-11, FR-20)")
    public ResponseEntity<ProfileResponse> getProfileByUserId(@PathVariable Long userId) {
        return ResponseEntity.ok(profileService.getProfileByUserId(userId));
    }
}
