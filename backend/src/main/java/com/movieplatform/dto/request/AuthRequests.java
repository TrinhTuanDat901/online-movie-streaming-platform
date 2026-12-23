package com.movieplatform.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

public class AuthRequests {
    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class LoginRequest {
        @NotBlank(message = "Email không được để trống")
        @Email(message = "Định dạng email không hợp lệ")
        private String email;

        @NotBlank(message = "Mật khẩu không được để trống")
        private String password;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class ChangePasswordRequest {
        @NotBlank(message = "Mật khẩu hiện tại không được để trống")
        private String currentPassword;

        @NotBlank(message = "Mật khẩu mới không được để trống")
        @Size(min = 8, max = 64, message = "Mật khẩu mới phải từ 8 đến 64 ký tự")
        @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).+$", message = "Mật khẩu mới cần ít nhất 1 chữ hoa, 1 chữ thường và 1 chữ số")
        private String newPassword;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class ForgotPasswordRequest {
        @NotBlank(message = "Email không được để trống")
        @Email(message = "Định dạng email không hợp lệ")
        private String email;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class UpdateProfileRequest {
        @NotBlank(message = "Tên không được để trống")
        @Size(min = 2, max = 50, message = "Tên phải từ 2 đến 50 ký tự")
        private String firstName;

        @NotBlank(message = "Họ không được để trống")
        @Size(min = 2, max = 50, message = "Họ phải từ 2 đến 50 ký tự")
        private String lastName;

        @Size(max = 20)
        private String gender;

        @Size(max = 2048)
        private String avatarUrl;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class CreateCustomerRequest {
        @NotBlank @Size(min = 2, max = 50)
        private String firstName;
        @NotBlank @Size(min = 2, max = 50)
        private String lastName;
        @NotBlank @Email @Size(min = 6, max = 254)
        private String email;
        @NotBlank @Size(min = 8, max = 64)
        @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).+$", message = "Mật khẩu cần ít nhất 1 chữ hoa, 1 chữ thường và 1 chữ số")
        private String password;
        private String gender;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class LockRequest {
        @NotBlank(message = "Trạng thái tài khoản không được để trống")
        private String accountStatus; // ACTIVE or LOCKED

        @NotBlank(message = "Lý do thao tác không được để trống")
        @Size(min = 5, max = 1000, message = "Lý do phải từ 5 đến 1.000 ký tự")
        private String reason;
    }
}
