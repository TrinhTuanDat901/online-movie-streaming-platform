package com.movieplatform.controller;

import com.movieplatform.dto.common.ApiResponse;
import com.movieplatform.dto.request.AuthRequests;
import com.movieplatform.dto.response.AuthResponses;
import com.movieplatform.service.KeycloakIdentityService;
import com.movieplatform.service.ProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;
    private final KeycloakIdentityService keycloakIdentityService;

    @GetMapping("/api/v1/me")
    public ApiResponse<AuthResponses.UserProfileResponse> getMe(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(profileService.getOrProvisionProfile(jwt));
    }

    @PutMapping("/api/v1/me")
    public ApiResponse<AuthResponses.UserProfileResponse> updateProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AuthRequests.UpdateProfileRequest req) {
        return ApiResponse.ok("Cập nhật hồ sơ thành công", profileService.updateProfile(jwt, req));
    }

    @PostMapping("/api/v1/me/avatar")
    public ApiResponse<String> uploadAvatar(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam("file") MultipartFile file) {
        return ApiResponse.ok("Cập nhật ảnh đại diện thành công", profileService.uploadAvatar(jwt, file));
    }

    @PostMapping("/api/v1/me/change-password")
    public ApiResponse<Void> changePassword(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AuthRequests.ChangePasswordRequest req) {
        keycloakIdentityService.changePassword(jwt.getSubject(), req);
        return ApiResponse.okMessage("Cập nhật mật khẩu thành công");
    }

    @GetMapping("/api/v1/staff/profile")
    public ApiResponse<AuthResponses.UserProfileResponse> getStaffProfile(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(profileService.getOrProvisionProfile(jwt));
    }

    @PutMapping("/api/v1/staff/profile")
    public ApiResponse<AuthResponses.UserProfileResponse> updateStaffProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AuthRequests.UpdateProfileRequest req) {
        return ApiResponse.ok("Cập nhật hồ sơ quản trị viên thành công", profileService.updateProfile(jwt, req));
    }

    @PostMapping("/api/v1/staff/profile/avatar")
    public ApiResponse<String> uploadStaffAvatar(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam("file") MultipartFile file) {
        return ApiResponse.ok("Cập nhật ảnh đại diện thành công", profileService.uploadAvatar(jwt, file));
    }

    @PostMapping("/api/v1/staff/profile/change-password")
    public ApiResponse<Void> changeStaffPassword(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AuthRequests.ChangePasswordRequest req) {
        keycloakIdentityService.changePassword(jwt.getSubject(), req);
        return ApiResponse.okMessage("Đổi mật khẩu quản trị viên thành công");
    }
}
