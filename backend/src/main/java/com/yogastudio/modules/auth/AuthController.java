package com.yogastudio.modules.auth;

import com.yogastudio.common.ApiResponse;
import com.yogastudio.security.AuthPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "04. Tài khoản Học viên & Xác thực (SRS 2.8, 2.9, 1.3.13, 1.3.14)")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @Operation(summary = "Đăng ký tài khoản học viên Online (SRS 2.8)")
    public ApiResponse<AuthDtos.AuthResponse> register(@Valid @RequestBody AuthDtos.RegisterRequest req) {
        return ApiResponse.ok(authService.register(req), "Đăng ký tài khoản học viên thành công");
    }

    @PostMapping("/login")
    @Operation(summary = "Đăng nhập tài khoản (SRS 2.9 — bảo vệ thử sai mật khẩu)")
    public ApiResponse<AuthDtos.AuthResponse> login(@Valid @RequestBody AuthDtos.LoginRequest req) {
        return ApiResponse.ok(authService.login(req), "Đăng nhập thành công");
    }

    @PostMapping("/logout")
    @Operation(summary = "Đăng xuất & hủy phiên JWT (SRS 2.9)")
    public ApiResponse<Void> logout(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        authService.logout(authHeader);
        return ApiResponse.ok(null, "Đăng xuất thành công");
    }

    @GetMapping("/me")
    @Operation(summary = "Xem hồ sơ tài khoản hiện tại")
    public ApiResponse<AuthDtos.UserDto> me(@AuthenticationPrincipal AuthPrincipal user) {
        return ApiResponse.ok(authService.getProfile(user.getId()));
    }

    @PutMapping("/me")
    @Operation(summary = "Cập nhật hồ sơ cá nhân")
    public ApiResponse<AuthDtos.UserDto> updateMe(@AuthenticationPrincipal AuthPrincipal user,
                                                  @Valid @RequestBody AuthDtos.UpdateProfileRequest req) {
        return ApiResponse.ok(authService.updateProfile(user.getId(), req), "Cập nhật hồ sơ thành công");
    }

    @PostMapping("/change-password")
    @Operation(summary = "Đổi mật khẩu tài khoản")
    public ApiResponse<Void> changePassword(@AuthenticationPrincipal AuthPrincipal user,
                                            @Valid @RequestBody AuthDtos.ChangePasswordRequest req) {
        authService.changePassword(user.getId(), req);
        return ApiResponse.ok(null, "Đổi mật khẩu thành công");
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Yêu cầu khôi phục mật khẩu (SRS 1.3.14)")
    public ApiResponse<Map<String, String>> forgotPassword(@Valid @RequestBody AuthDtos.ForgotPasswordRequest req) {
        return ApiResponse.ok(authService.forgotPassword(req), "Đã gửi hướng dẫn đặt lại mật khẩu");
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Đặt lại mật khẩu mới bằng mã khôi phục")
    public ApiResponse<Void> resetPassword(@Valid @RequestBody AuthDtos.ResetPasswordRequest req) {
        authService.resetPassword(req);
        return ApiResponse.ok(null, "Đặt lại mật khẩu thành công");
    }
}
