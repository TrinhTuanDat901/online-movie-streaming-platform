package com.movieplatform.controller;

import com.movieplatform.dto.common.ApiResponse;
import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.request.AuthRequests;
import com.movieplatform.dto.response.AuthResponses;
import com.movieplatform.entity.User;
import com.movieplatform.enums.AccountStatus;
import com.movieplatform.enums.CursorDirection;
import com.movieplatform.service.KeycloakIdentityService;
import com.movieplatform.service.ProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/staff/customers")
@RequiredArgsConstructor
public class StaffCustomerController {

    private final ProfileService profileService;
    private final KeycloakIdentityService keycloakIdentityService;

    @GetMapping
    public ApiResponse<CursorPageResponse<AuthResponses.UserProfileResponse>> searchCustomers(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) AccountStatus status,
            @RequestParam(required = false) String cursor,
            @RequestParam(required = false) Integer size,
            @RequestParam(defaultValue = "NEXT") CursorDirection direction) {
        return ApiResponse.ok(profileService.searchCustomers(keyword, status, cursor, size, direction));
    }

    @GetMapping("/{id}")
    public ApiResponse<AuthResponses.CustomerDetailResponse> getCustomer(@PathVariable UUID id) {
        return ApiResponse.ok(profileService.getCustomerDetail(id));
    }

    @PostMapping
    public ApiResponse<AuthResponses.UserProfileResponse> createCustomer(
            @Valid @RequestBody AuthRequests.CreateCustomerRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Tạo tài khoản khách hàng thành công",
                keycloakIdentityService.createCustomerByStaff(req, staff.getId()));
    }

    @PutMapping("/{id}")
    public ApiResponse<AuthResponses.UserProfileResponse> updateCustomer(
            @PathVariable UUID id,
            @Valid @RequestBody AuthRequests.UpdateProfileRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Cập nhật thông tin khách hàng thành công",
                profileService.updateCustomerByStaff(id, req, staff.getId()));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<Void> lockOrUnlockCustomer(
            @PathVariable UUID id,
            @Valid @RequestBody AuthRequests.LockRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        if ("LOCKED".equalsIgnoreCase(req.getAccountStatus())) {
            keycloakIdentityService.lockCustomer(id, req.getReason(), staff.getId());
            return ApiResponse.okMessage("Đã khóa tài khoản và thu hồi toàn bộ phiên đăng nhập");
        } else {
            keycloakIdentityService.unlockCustomer(id, req.getReason(), staff.getId());
            return ApiResponse.okMessage("Đã mở khóa tài khoản thành công");
        }
    }

    @PostMapping("/{id}/reset-password")
    public ApiResponse<Void> resetPassword(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        keycloakIdentityService.resetCustomerPassword(id, staff.getId());
        return ApiResponse.okMessage("Đã gửi yêu cầu đặt lại mật khẩu cho khách hàng");
    }
}
