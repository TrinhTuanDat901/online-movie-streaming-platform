package com.movieplatform.controller;

import com.movieplatform.dto.common.ApiResponse;
import com.movieplatform.dto.request.AuthRequests;
import com.movieplatform.dto.request.RegisterRequest;
import com.movieplatform.dto.response.AuthResponses;
import com.movieplatform.service.KeycloakIdentityService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final KeycloakIdentityService keycloakIdentityService;

    @Value("${app.auth.mode:local}")
    private String authMode;

    @GetMapping("/mode")
    public ApiResponse<Map<String, String>> getAuthMode() {
        return ApiResponse.ok(Map.of("mode", authMode));
    }

    @PostMapping("/register")
    public ApiResponse<AuthResponses.UserProfileResponse> register(@Valid @RequestBody RegisterRequest req) {
        return ApiResponse.ok("Đăng ký tài khoản thành công! Vui lòng kiểm tra email xác thực.",
                keycloakIdentityService.registerCustomer(req));
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponses.AuthTokenResponse> login(@Valid @RequestBody AuthRequests.LoginRequest req) {
        return ApiResponse.ok("Đăng nhập thành công", keycloakIdentityService.loginLocal(req));
    }

    @PostMapping("/google-demo")
    public ApiResponse<AuthResponses.AuthTokenResponse> googleDemo(@RequestBody(required = false) Map<String, String> body) {
        String email = body != null ? body.get("email") : null;
        String firstName = body != null ? body.get("firstName") : null;
        String lastName = body != null ? body.get("lastName") : null;
        return ApiResponse.ok("Đăng nhập Google thành công",
                keycloakIdentityService.loginWithGoogleLocal(email, firstName, lastName));
    }

    @PostMapping("/forgot-password")
    public ApiResponse<Void> forgotPassword(@Valid @RequestBody AuthRequests.ForgotPasswordRequest req) {
        keycloakIdentityService.requestForgotPassword(req.getEmail());
        return ApiResponse.okMessage("Nếu email tồn tại trong hệ thống, liên kết đặt lại mật khẩu đã được gửi qua SMTP.");
    }
}
