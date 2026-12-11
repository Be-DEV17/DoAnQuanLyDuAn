package com.yogastudio.config;

import com.yogastudio.modules.auth.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Component
@Order(1)
public class AuthDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AuthDataSeeder.class);

    private final AppProperties appProperties;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthDataSeeder(AppProperties appProperties,
                          RoleRepository roleRepository,
                          PermissionRepository permissionRepository,
                          UserRepository userRepository,
                          PasswordEncoder passwordEncoder) {
        this.appProperties = appProperties;
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!appProperties.getSeed().isEnabled()) return;

        Map<String, Permission> perms = seedPermissions();
        Map<String, Role> roles = seedRoles(perms);

        if (userRepository.count() > 0) {
            return;
        }

        log.info("Seeding 7 SRS roles & demo accounts...");
        createUser("Quản trị viên Hệ thống", "admin@yogadaily.vn", "0901000001", roles.get("ADMIN"));
        createUser("Kế toán Thanh toán", "accountant@yogadaily.vn", "0901000002", roles.get("ACCOUNTANT"));
        createUser("Biên tập Nội dung", "editor@yogadaily.vn", "0901000003", roles.get("CONTENT_EDITOR"));
        createUser("Quản lý Đào tạo", "coursemanager@yogadaily.vn", "0901000004", roles.get("COURSE_MANAGER"));
        createUser("Tư vấn viên Tuyển sinh", "consultant@yogadaily.vn", "0901000005", roles.get("CONSULTANT"));
        createUser("HLV Nguyễn Minh Anh", "instructor@yogadaily.vn", "0901000006", roles.get("INSTRUCTOR"));
        createUser("Trần Ngọc Mai", "student@yogadaily.vn", "0909111222", roles.get("STUDENT"));
        createUser("Lê Hoàng Nam", "student2@yogadaily.vn", "0909333444", roles.get("STUDENT"));
    }

    private Map<String, Permission> seedPermissions() {
        Map<String, String> defs = new LinkedHashMap<>();
        defs.put("CONTENT_MANAGE", "Quản lý nội dung website, blog, video công khai");
        defs.put("COURSE_MANAGE", "Quản lý lớp học, lịch tập, khóa học Online & bài giảng");
        defs.put("LEAD_MANAGE", "Quản lý Lead, tư vấn, liên hệ");
        defs.put("PAYMENT_VERIFY", "Xác nhận thanh toán thủ công, đối soát & hoàn tiền");
        defs.put("USER_MANAGE", "Quản lý tài khoản & phân quyền");
        defs.put("REPORT_VIEW", "Xem báo cáo thống kê vận hành");
        defs.put("AUDIT_VIEW", "Xem nhật ký thao tác hệ thống");
        Map<String, Permission> map = new HashMap<>();
        for (var e : defs.entrySet()) {
            Permission p = permissionRepository.findByCodeIgnoreCase(e.getKey()).orElseGet(() -> {
                Permission np = new Permission();
                np.setCode(e.getKey());
                np.setDescription(e.getValue());
                return permissionRepository.save(np);
            });
            map.put(e.getKey(), p);
        }
        return map;
    }

    private Map<String, Role> seedRoles(Map<String, Permission> perms) {
        Map<String, Role> map = new HashMap<>();
        map.put("STUDENT", ensureRole("STUDENT", "Học viên", "Đăng ký, mua khóa học, học bài và theo dõi tiến độ", Set.of()));
        map.put("INSTRUCTOR", ensureRole("INSTRUCTOR", "Huấn luyện viên / Giảng viên", "Giảng dạy chuyên môn", Set.of()));
        map.put("CONSULTANT", ensureRole("CONSULTANT", "Nhân viên tư vấn", "Tiếp nhận và chăm sóc Lead", Set.of(perms.get("LEAD_MANAGE"), perms.get("REPORT_VIEW"))));
        map.put("CONTENT_EDITOR", ensureRole("CONTENT_EDITOR", "Nhân viên nội dung", "Quản lý trang giới thiệu, blog, video công khai", Set.of(perms.get("CONTENT_MANAGE"))));
        map.put("COURSE_MANAGER", ensureRole("COURSE_MANAGER", "Quản lý đào tạo", "Quản lý khóa học, bài học, lịch tập, mã kích hoạt", Set.of(perms.get("COURSE_MANAGE"), perms.get("REPORT_VIEW"))));
        map.put("ACCOUNTANT", ensureRole("ACCOUNTANT", "Nhân viên kế toán", "Xác nhận thanh toán thủ công, đối soát & hoàn tiền", Set.of(perms.get("PAYMENT_VERIFY"), perms.get("REPORT_VIEW"))));
        map.put("ADMIN", ensureRole("ADMIN", "Quản trị viên", "Toàn quyền cấu hình, phân quyền & nhật ký hệ thống", new HashSet<>(perms.values())));
        return map;
    }

    private Role ensureRole(String code, String name, String desc, Set<Permission> perms) {
        return roleRepository.findByCodeIgnoreCase(code).orElseGet(() -> {
            Role r = new Role();
            r.setCode(code);
            r.setName(name);
            r.setDescription(desc);
            r.setPermissions(new HashSet<>(perms));
            return roleRepository.save(r);
        });
    }

    private void createUser(String fullName, String email, String phone, Role role) {
        User u = new User();
        u.setFullName(fullName);
        u.setEmail(email);
        u.setPhone(phone);
        u.setPasswordHash(passwordEncoder.encode("Yoga@123"));
        u.setRole(role);
        u.setStatus("ACTIVE");
        userRepository.save(u);
    }
}
