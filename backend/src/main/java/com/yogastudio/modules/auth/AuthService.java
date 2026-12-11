package com.yogastudio.modules.auth;

import com.yogastudio.common.BusinessException;
import com.yogastudio.common.ResourceNotFoundException;
import com.yogastudio.config.AppProperties;
import com.yogastudio.modules.notifications.EmailService;
import com.yogastudio.security.JwtService;
import com.yogastudio.security.TokenBlacklistService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TokenBlacklistService tokenBlacklistService;
    private final AppProperties appProperties;
    private final EmailService emailService;

    public AuthService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       TokenBlacklistService tokenBlacklistService,
                       AppProperties appProperties,
                       EmailService emailService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.tokenBlacklistService = tokenBlacklistService;
        this.appProperties = appProperties;
        this.emailService = emailService;
    }

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest req) {
        if (userRepository.existsByEmailIgnoreCase(req.getEmail())) {
            throw new BusinessException("Email này đã được đăng ký", HttpStatus.CONFLICT);
        }
        Role studentRole = roleRepository.findByCodeIgnoreCase("STUDENT")
                .orElseThrow(() -> new BusinessException("Chưa khởi tạo vai trò STUDENT"));

        User user = new User();
        user.setFullName(req.getFullName().trim());
        user.setEmail(req.getEmail().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        user.setPhone(req.getPhone() != null ? req.getPhone().trim() : null);
        user.setRole(studentRole);
        user.setStatus("ACTIVE");
        user.setFailedLoginAttempts(0);
        user = userRepository.save(user);

        String token = jwtService.generateToken(user.getId(), user.getEmail(), user.getRoleCode());
        return new AuthDtos.AuthResponse(token, "Bearer", AuthDtos.UserDto.from(user));
    }

    /**
     * SRS 2.9:
     * - Sai thông tin đăng nhập -> thông báo lỗi chung (không tiết lộ tài khoản có tồn tại hay không).
     * - Tài khoản bị khóa / ngừng hoạt động -> từ chối và hướng dẫn liên hệ hỗ trợ.
     * - Giới hạn thử sai mật khẩu -> khóa tạm thời sau maxFailedLoginAttempts lần sai liên tiếp.
     */
    @Transactional(noRollbackFor = BusinessException.class)
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest req) {
        User user = userRepository.findByEmailWithRole(req.getEmail().trim())
                .orElseThrow(() -> new BusinessException("Thông tin đăng nhập không chính xác", HttpStatus.UNAUTHORIZED));

        if ("LOCKED".equalsIgnoreCase(user.getStatus())) {
            throw new BusinessException("Tài khoản đã bị khóa hoặc ngừng hoạt động. Vui lòng liên hệ bộ phận hỗ trợ.", HttpStatus.FORBIDDEN);
        }

        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(LocalDateTime.now())) {
            throw new BusinessException("Tài khoản tạm thời bị khóa do nhập sai mật khẩu quá số lần cho phép. Vui lòng thử lại sau hoặc liên hệ hỗ trợ.", HttpStatus.LOCKED);
        }

        if (!passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            int attempts = (user.getFailedLoginAttempts() == null ? 0 : user.getFailedLoginAttempts()) + 1;
            user.setFailedLoginAttempts(attempts);
            if (attempts >= appProperties.getSecurity().getMaxFailedLoginAttempts()) {
                user.setLockedUntil(LocalDateTime.now().plusMinutes(appProperties.getSecurity().getLockDurationMinutes()));
            }
            userRepository.save(user);
            throw new BusinessException("Thông tin đăng nhập không chính xác", HttpStatus.UNAUTHORIZED);
        }

        if ((user.getFailedLoginAttempts() != null && user.getFailedLoginAttempts() > 0) || user.getLockedUntil() != null) {
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(null);
            userRepository.save(user);
        }

        String token = jwtService.generateToken(user.getId(), user.getEmail(), user.getRoleCode());
        return new AuthDtos.AuthResponse(token, "Bearer", AuthDtos.UserDto.from(user));
    }

    @Transactional
    public void logout(String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7).trim();
            if (jwtService.isValid(token)) {
                tokenBlacklistService.revoke(token, jwtService.extractExpiration(token));
            }
        }
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserDto getProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng"));
        return AuthDtos.UserDto.from(user);
    }

    @Transactional
    public AuthDtos.UserDto updateProfile(Long userId, AuthDtos.UpdateProfileRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng"));
        user.setFullName(req.getFullName().trim());
        user.setPhone(req.getPhone() != null ? req.getPhone().trim() : null);
        if (req.getAvatarUrl() != null && !req.getAvatarUrl().isBlank()) {
            user.setAvatarUrl(req.getAvatarUrl().trim());
        }
        return AuthDtos.UserDto.from(userRepository.save(user));
    }

    @Transactional
    public void changePassword(Long userId, AuthDtos.ChangePasswordRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng"));
        if (!passwordEncoder.matches(req.getCurrentPassword(), user.getPasswordHash())) {
            throw new BusinessException("Mật khẩu hiện tại không chính xác");
        }
        user.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
        userRepository.save(user);
    }

    @Transactional
    public Map<String, String> forgotPassword(AuthDtos.ForgotPasswordRequest req) {
        User user = userRepository.findByEmailIgnoreCase(req.getEmail().trim())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản với email này"));
        String resetToken = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        user.setResetToken(resetToken);
        user.setResetExpires(LocalDateTime.now().plusMinutes(15));
        userRepository.save(user);

        emailService.sendEmail(
                user.getEmail(),
                "Mã khôi phục mật khẩu tài khoản Yoga Online",
                "Mã xác nhận đặt lại mật khẩu của bạn là: " + resetToken + " (hiệu lực trong 15 phút).",
                "PASSWORD_RESET"
        );

        return Map.of(
                "resetToken", resetToken,
                "expiresInMinutes", "15",
                "note", "Mã đặt lại mật khẩu đã được tạo và có hiệu lực trong 15 phút"
        );
    }

    @Transactional
    public void resetPassword(AuthDtos.ResetPasswordRequest req) {
        User user = userRepository.findByResetToken(req.getToken().trim())
                .orElseThrow(() -> new BusinessException("Mã đặt lại mật khẩu không hợp lệ"));
        if (user.getResetExpires() == null || user.getResetExpires().isBefore(LocalDateTime.now())) {
            throw new BusinessException("Mã đặt lại mật khẩu đã hết hạn");
        }
        user.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
        user.setResetToken(null);
        user.setResetExpires(null);
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);
    }
}
