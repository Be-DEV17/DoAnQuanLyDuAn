package com.yogastudio.modules.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;

public class AuthDtos {

    public static class RegisterRequest {
        @NotBlank(message = "Họ tên không được để trống")
        @Size(max = 120)
        private String fullName;

        @NotBlank(message = "Email không được để trống")
        @Email(message = "Email không đúng định dạng")
        private String email;

        @NotBlank(message = "Mật khẩu không được để trống")
        @Size(min = 6, message = "Mật khẩu tối thiểu 6 ký tự")
        private String password;

        private String phone;

        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
    }

    public static class LoginRequest {
        @NotBlank(message = "Vui lòng nhập email")
        @Email(message = "Email không đúng định dạng")
        private String email;

        @NotBlank(message = "Vui lòng nhập mật khẩu")
        private String password;

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }

    public static class UpdateProfileRequest {
        @NotBlank(message = "Họ tên không được để trống")
        private String fullName;
        private String phone;
        private String avatarUrl;

        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getAvatarUrl() { return avatarUrl; }
        public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }
    }

    public static class ChangePasswordRequest {
        @NotBlank(message = "Vui lòng nhập mật khẩu hiện tại")
        private String currentPassword;
        @NotBlank(message = "Vui lòng nhập mật khẩu mới")
        @Size(min = 6, message = "Mật khẩu mới tối thiểu 6 ký tự")
        private String newPassword;

        public String getCurrentPassword() { return currentPassword; }
        public void setCurrentPassword(String currentPassword) { this.currentPassword = currentPassword; }
        public String getNewPassword() { return newPassword; }
        public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
    }

    public static class ForgotPasswordRequest {
        @NotBlank(message = "Vui lòng nhập email")
        @Email(message = "Email không đúng định dạng")
        private String email;
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
    }

    public static class ResetPasswordRequest {
        @NotBlank(message = "Thiếu mã khôi phục mật khẩu")
        private String token;
        @NotBlank(message = "Mật khẩu mới không được để trống")
        @Size(min = 6, message = "Mật khẩu mới tối thiểu 6 ký tự")
        private String newPassword;

        public String getToken() { return token; }
        public void setToken(String token) { this.token = token; }
        public String getNewPassword() { return newPassword; }
        public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
    }

    public record UserDto(
            Long id,
            String fullName,
            String email,
            String phone,
            String avatarUrl,
            String role,
            String roleName,
            List<String> permissions,
            String status,
            LocalDateTime createdAt
    ) {
        public static UserDto from(User u) {
            List<String> perms = (u.getRole() != null && u.getRole().getPermissions() != null)
                    ? u.getRole().getPermissions().stream().map(Permission::getCode).sorted().toList()
                    : List.of();
            return new UserDto(
                    u.getId(), u.getFullName(), u.getEmail(), u.getPhone(),
                    u.getAvatarUrl(), u.getRoleCode(),
                    u.getRole() != null ? u.getRole().getName() : "Hội viên",
                    perms, u.getStatus(), u.getCreatedAt()
            );
        }
    }

    public record AuthResponse(String accessToken, String tokenType, UserDto user) {}
}
