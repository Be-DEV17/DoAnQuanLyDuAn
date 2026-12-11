package com.yogastudio.modules.users;

import com.yogastudio.common.ApiResponse;
import com.yogastudio.common.BusinessException;
import com.yogastudio.common.ResourceNotFoundException;
import com.yogastudio.modules.audit.AuditLogService;
import com.yogastudio.modules.auth.*;
import com.yogastudio.security.AuthPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
@Tag(name = "11. Nhật ký Hệ thống & Phân quyền (SRS 1.3.21, 1.3.27, 1.4)")
public class AdminUserController {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    public AdminUserController(UserRepository userRepository,
                               RoleRepository roleRepository,
                               PasswordEncoder passwordEncoder,
                               AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
    }

    public record CreateUserRequest(
            @NotBlank(message = "Họ tên không được để trống") String fullName,
            @NotBlank @Email String email,
            String phone,
            String password,
            String role
    ) {}

    public record UpdateUserRequest(String fullName, String phone, String role, String status) {}

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Admin tra cứu danh sách tài khoản (lọc theo vai trò & từ khóa)")
    public ApiResponse<List<AuthDtos.UserDto>> listUsers(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String keyword) {
        List<User> list = (role != null && !role.isBlank())
                ? userRepository.findByRoleCode(role.toUpperCase())
                : userRepository.findAll();
        List<AuthDtos.UserDto> filtered = list.stream()
                .filter(u -> keyword == null || keyword.isBlank()
                        || u.getFullName().toLowerCase().contains(keyword.toLowerCase())
                        || u.getEmail().toLowerCase().contains(keyword.toLowerCase()))
                .map(AuthDtos.UserDto::from)
                .toList();
        return ApiResponse.ok(filtered);
    }

    @GetMapping("/students")
    @PreAuthorize("hasAnyRole('ADMIN','CONSULTANT','COURSE_MANAGER','ACCOUNTANT')")
    @Operation(summary = "Tra cứu danh sách học viên (SRS 1.3.21)")
    public ApiResponse<List<AuthDtos.UserDto>> listStudents(@RequestParam(required = false) String keyword) {
        List<AuthDtos.UserDto> filtered = userRepository.findByRoleCode("STUDENT").stream()
                .filter(u -> keyword == null || keyword.isBlank()
                        || u.getFullName().toLowerCase().contains(keyword.toLowerCase())
                        || u.getEmail().toLowerCase().contains(keyword.toLowerCase())
                        || (u.getPhone() != null && u.getPhone().contains(keyword)))
                .map(AuthDtos.UserDto::from)
                .toList();
        return ApiResponse.ok(filtered);
    }

    @GetMapping("/roles")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Danh sách 7 vai trò SRS và quyền chi tiết")
    public ApiResponse<List<Role>> listRoles() {
        return ApiResponse.ok(roleRepository.findAll());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    @Operation(summary = "Admin tạo tài khoản nội bộ/học viên theo vai trò SRS")
    public ApiResponse<AuthDtos.UserDto> createUser(@AuthenticationPrincipal AuthPrincipal actor,
                                                    @Valid @RequestBody CreateUserRequest req) {
        if (userRepository.existsByEmailIgnoreCase(req.email())) {
            throw new BusinessException("Email này đã tồn tại", HttpStatus.CONFLICT);
        }
        String roleCode = req.role() != null && !req.role().isBlank() ? req.role().toUpperCase() : "STUDENT";
        Role role = roleRepository.findByCodeIgnoreCase(roleCode)
                .orElseThrow(() -> new BusinessException("Vai trò không hợp lệ (STUDENT/INSTRUCTOR/CONSULTANT/CONTENT_EDITOR/COURSE_MANAGER/ACCOUNTANT/ADMIN)"));

        User u = new User();
        u.setFullName(req.fullName().trim());
        u.setEmail(req.email().trim().toLowerCase());
        u.setPhone(req.phone());
        u.setPasswordHash(passwordEncoder.encode(
                req.password() != null && !req.password().isBlank() ? req.password() : "Yoga@123"));
        u.setRole(role);
        u.setStatus("ACTIVE");
        u = userRepository.save(u);
        auditLogService.record(actor, "CREATE_USER", "USER", u.getId(), "Tạo tài khoản " + u.getEmail() + " vai trò " + role.getCode());
        return ApiResponse.ok(AuthDtos.UserDto.from(u), "Tạo tài khoản thành công");
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    @Operation(summary = "Admin cập nhật thông tin, vai trò hoặc khóa/mở khóa tài khoản")
    public ApiResponse<AuthDtos.UserDto> updateUser(@AuthenticationPrincipal AuthPrincipal actor,
                                                    @PathVariable Long id,
                                                    @RequestBody UpdateUserRequest req) {
        User u = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng"));
        if (req.fullName() != null && !req.fullName().isBlank()) u.setFullName(req.fullName().trim());
        if (req.phone() != null) u.setPhone(req.phone().trim());
        if (req.role() != null && !req.role().isBlank()) {
            Role role = roleRepository.findByCodeIgnoreCase(req.role().trim())
                    .orElseThrow(() -> new BusinessException("Vai trò không hợp lệ"));
            u.setRole(role);
        }
        if (req.status() != null && List.of("ACTIVE", "LOCKED").contains(req.status().toUpperCase())) {
            u.setStatus(req.status().toUpperCase());
            if ("ACTIVE".equalsIgnoreCase(req.status())) {
                u.setFailedLoginAttempts(0);
                u.setLockedUntil(null);
            }
        }
        u = userRepository.save(u);
        auditLogService.record(actor, "UPDATE_USER", "USER", u.getId(), "Cập nhật tài khoản " + u.getEmail() + " -> role=" + u.getRoleCode() + ", status=" + u.getStatus());
        return ApiResponse.ok(AuthDtos.UserDto.from(u), "Cập nhật tài khoản thành công");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    @Operation(summary = "Admin khóa mềm tài khoản")
    public ApiResponse<Void> lockUser(@AuthenticationPrincipal AuthPrincipal actor, @PathVariable Long id) {
        User u = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng"));
        u.setStatus("LOCKED");
        userRepository.save(u);
        auditLogService.record(actor, "LOCK_USER", "USER", u.getId(), "Khóa tài khoản " + u.getEmail());
        return ApiResponse.ok(null, "Đã khóa tài khoản thành công");
    }
}
