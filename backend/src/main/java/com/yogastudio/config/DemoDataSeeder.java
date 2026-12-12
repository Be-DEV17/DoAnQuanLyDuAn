package com.yogastudio.config;

import com.yogastudio.modules.auth.*;
import com.yogastudio.modules.catalog.*;
import com.yogastudio.modules.cms.*;
import com.yogastudio.modules.leads.*;
import com.yogastudio.modules.lms.*;
import com.yogastudio.modules.payments.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

@Component
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final AppProperties appProperties;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final SiteContentRepository siteContentRepository;
    private final BlogPostRepository blogPostRepository;
    private final InstructorRepository instructorRepository;
    private final YogaClassRepository yogaClassRepository;
    private final ClassScheduleRepository scheduleRepository;
    private final OnlineCourseRepository courseRepository;
    private final CourseModuleRepository moduleRepository;
    private final CourseLessonRepository lessonRepository;
    private final PromotionRepository promotionRepository;
    private final ActivationCodeRepository activationCodeRepository;
    private final LeadRepository leadRepository;
    private final CourseOrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final CourseEnrollmentRepository enrollmentRepository;

    public DemoDataSeeder(AppProperties appProperties,
                          RoleRepository roleRepository,
                          PermissionRepository permissionRepository,
                          UserRepository userRepository,
                          PasswordEncoder passwordEncoder,
                          SiteContentRepository siteContentRepository,
                          BlogPostRepository blogPostRepository,
                          InstructorRepository instructorRepository,
                          YogaClassRepository yogaClassRepository,
                          ClassScheduleRepository scheduleRepository,
                          OnlineCourseRepository courseRepository,
                          CourseModuleRepository moduleRepository,
                          CourseLessonRepository lessonRepository,
                          PromotionRepository promotionRepository,
                          ActivationCodeRepository activationCodeRepository,
                          LeadRepository leadRepository,
                          CourseOrderRepository orderRepository,
                          PaymentRepository paymentRepository,
                          CourseEnrollmentRepository enrollmentRepository) {
        this.appProperties = appProperties;
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.siteContentRepository = siteContentRepository;
        this.blogPostRepository = blogPostRepository;
        this.instructorRepository = instructorRepository;
        this.yogaClassRepository = yogaClassRepository;
        this.scheduleRepository = scheduleRepository;
        this.courseRepository = courseRepository;
        this.moduleRepository = moduleRepository;
        this.lessonRepository = lessonRepository;
        this.promotionRepository = promotionRepository;
        this.activationCodeRepository = activationCodeRepository;
        this.leadRepository = leadRepository;
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.enrollmentRepository = enrollmentRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!appProperties.getSeed().isEnabled()) return;

        Map<String, Permission> perms = seedPermissions();
        Map<String, Role> roles = seedRoles(perms);

        if (userRepository.count() > 0) {
            log.info("Database already seeded — skipping demo records.");
            return;
        }

        log.info("Seeding SRS v1.1 demo dataset...");

        User admin = createUser("Quản trị viên Hệ thống", "admin@yogadaily.vn", "0901000001", roles.get("ADMIN"));
        createUser("Kế toán Thanh toán", "accountant@yogadaily.vn", "0901000002", roles.get("ACCOUNTANT"));
        createUser("Biên tập Nội dung", "editor@yogadaily.vn", "0901000003", roles.get("CONTENT_EDITOR"));
        createUser("Quản lý Đào tạo", "coursemanager@yogadaily.vn", "0901000004", roles.get("COURSE_MANAGER"));
        createUser("Tư vấn viên Tuyển sinh", "consultant@yogadaily.vn", "0901000005", roles.get("CONSULTANT"));
        User instUser = createUser("HLV Nguyễn Minh Anh", "instructor@yogadaily.vn", "0901000006", roles.get("INSTRUCTOR"));
        User student1 = createUser("Trần Ngọc Mai", "student@yogadaily.vn", "0909111222", roles.get("STUDENT"));
        User student2 = createUser("Lê Hoàng Nam", "student2@yogadaily.vn", "0909333444", roles.get("STUDENT"));

        seedSiteContents(admin.getId());
        seedBlogPosts(admin.getId());

        Instructor hlv1 = createInstructor(instUser.getId(), "Nguyễn Minh Anh", "Giám đốc Chuyên môn", "MASTER",
                "Yoga Cơ bản & Đào tạo HLV 200h", 10, "Chứng chỉ Yoga Alliance E-RYT 500, hơn 10 năm đào tạo HLV Yoga.");
        Instructor hlv2 = createInstructor(null, "Phạm Thu Hà", "Giảng viên Trị liệu", "SENIOR_TRAINER",
                "Yoga Trị liệu Cổ Vai Gáy & Phục hồi", 7, "Chuyên sâu Yoga phục hồi cột sống cho dân văn phòng.");
        Instructor hlv3 = createInstructor(null, "Võ Quốc Bảo", "HLV Vinyasa & Giảm cân", "CERTIFIED_INSTRUCTOR",
                "Vinyasa Flow & Yoga Giảm cân", 5, "Thiết kế giáo trình đốt mỡ an toàn, tăng sức bền.");

        // Direct Yoga Classes (SRS 2.2)
        YogaClass cls1 = createDirectClass("CLS-BASIC", "Yoga Cơ bản cho Người mới", "YOGA_CO_BAN", "BEGINNER",
                "Người mới bắt đầu, nhân viên văn phòng", "OFFLINE", 60, new BigDecimal("1200000"), false,
                "Xây dựng nền tảng hơi thở và tư thế an toàn.", hlv1, "PUBLISHED");
        YogaClass cls2 = createDirectClass("CLS-THERAPY", "Yoga Trị liệu Cột sống & Vai Gáy", "TRI_LIEU", "ALL_LEVELS",
                "Người đau mỏi vai gáy, ngồi nhiều", "OFFLINE", 75, new BigDecimal("1800000"), false,
                "Kéo giãn giải tỏa căng cứng cột sống chuẩn y khoa.", hlv2, "PUBLISHED");
        YogaClass cls3 = createDirectClass("CLS-TTC200", "Đào tạo HLV Yoga Chuyên nghiệp 200h", "DAO_TAO_HLV", "ADVANCED",
                "Học viên định hướng trở thành HLV chuyên nghiệp", "HYBRID", 180, null, true,
                "Chương trình cấp bằng quốc tế, vui lòng liên hệ để nhận học phí ưu đãi.", hlv1, "PUBLISHED");
        createDirectClass("CLS-CLOSED", "Chuyên đề Yoga Bầu Khóa K12", "CHUYEN_DE", "ALL_LEVELS",
                "Mẹ bầu tam cá nguyệt 2-3", "OFFLINE", 60, new BigDecimal("1500000"), false,
                "Khóa K12 đã đủ học viên và tạm ngừng nhận đăng ký.", hlv2, "CLOSED_ENROLLMENT");
        createDirectClass("CLS-DRAFT", "Lớp Nội bộ Đang soạn thảo", "CHUYEN_DE", "INTERMEDIATE",
                "Bản nháp chưa công bố", "OFFLINE", 60, new BigDecimal("900000"), false,
                "Không được phép hiển thị ra API công khai.", hlv3, "DRAFT");

        // Schedules (SRS 2.3)
        LocalDate today = LocalDate.now();
        createSchedule(cls1, hlv1, today.plusDays(1), LocalTime.of(7, 0), LocalTime.of(8, 0), "Cơ sở Quận 1 - Phòng Sen", "OFFLINE", 20, 12, "OPEN", "Khai giảng tuần này");
        createSchedule(cls2, hlv2, today.plusDays(2), LocalTime.of(18, 0), LocalTime.of(19, 15), "Cơ sở Quận 1 - Phòng Bình An", "OFFLINE", 15, 15, "FULL", "Lớp đã đủ chỗ");
        createSchedule(cls3, hlv1, today.plusDays(5), LocalTime.of(8, 30), LocalTime.of(11, 30), "Cơ sở Quận 3 - Hội trường Lớn", "HYBRID", 25, 10, "OPEN", "Lịch khai giảng khóa mới");
        createSchedule(cls1, hlv3, today.minusDays(2), LocalTime.of(17, 30), LocalTime.of(18, 30), "Cơ sở Quận 1 - Phòng Sen", "OFFLINE", 20, 18, "EXPIRED", "Buổi đã diễn ra");

        // Online Courses (SRS 2.10)
        OnlineCourse c1 = createOnlineCourse("ONL-BASIC-01", "yoga-co-ban-tai-nha-30-ngay",
                "Yoga Cơ bản Tại nhà 30 Ngày", "YOGA_CO_BAN", hlv1,
                "Lộ trình 30 ngày làm quen hơi thở và 25 tư thế nền tảng cho người mới.",
                "https://cdn.yogadaily.vn/thumbs/basic-30d.jpg", "https://cdn.yogadaily.vn/intro/basic-30d.mp4",
                new BigDecimal("990000"), new BigDecimal("690000"), false, "LIFETIME", null, "PUBLISHED");
        OnlineCourse c2 = createOnlineCourse("ONL-THERAPY-01", "yoga-tri-lieu-co-vai-gay",
                "Yoga Trị liệu Cổ Vai Gáy & Thư giãn Cột sống", "TRI_LIEU_PHUC_HOI", hlv2,
                "Giảm đau mỏi vai gáy, cải thiện giấc ngủ chỉ với 20 phút mỗi tối.",
                "https://cdn.yogadaily.vn/thumbs/therapy.jpg", "https://cdn.yogadaily.vn/intro/therapy.mp4",
                new BigDecimal("1290000"), new BigDecimal("890000"), false, "LIFETIME", null, "PUBLISHED");
        OnlineCourse c3 = createOnlineCourse("ONL-SLIM-01", "yoga-giam-can-thon-gon-21-ngay",
                "Yoga Giảm cân & Săn chắc 21 Ngày", "GIAM_CAN", hlv3,
                "Chuỗi bài Vinyasa đốt mỡ toàn thân, giữ vóc dáng linh hoạt.",
                "https://cdn.yogadaily.vn/thumbs/slim21.jpg", "https://cdn.yogadaily.vn/intro/slim21.mp4",
                new BigDecimal("1190000"), null, false, "FIXED_DAYS", 180, "PUBLISHED");
        OnlineCourse c4 = createOnlineCourse("ONL-TTC-01", "nen-tang-dao-tao-hlv-yoga-online",
                "Nền tảng Đào tạo HLV Yoga Online", "DAO_TAO_HLV", hlv1,
                "Giải phẫu học ứng dụng và phương pháp đứng lớp cho HLV tương lai.",
                "https://cdn.yogadaily.vn/thumbs/ttc-online.jpg", "https://cdn.yogadaily.vn/intro/ttc.mp4",
                null, null, true, "LIFETIME", null, "PUBLISHED");
        createOnlineCourse("ONL-OLD-01", "yoga-tet-2025-ngung-ban",
                "Yoga Đón Xuân (Ngừng bán)", "YOGA_CO_BAN", hlv3,
                "Khóa chuyên đề theo mùa hiện đã ngừng tuyển sinh.",
                "https://cdn.yogadaily.vn/thumbs/old.jpg", null,
                new BigDecimal("490000"), null, false, "LIFETIME", null, "DISCONTINUED");
        createOnlineCourse("ONL-DRAFT-01", "khoa-hoc-nhap-chua-xuat-ban",
                "Khóa học Đang biên tập (Nháp)", "GIAM_CAN", hlv3,
                "Bản nháp nội bộ, không hiển thị công khai.",
                null, null, new BigDecimal("790000"), null, false, "LIFETIME", null, "DRAFT");

        // Modules & Lessons for Course 1 & Course 2 (SRS 2.16)
        CourseModule m1 = createModule(c1.getId(), "Chương 1: Khởi động & Kỹ thuật Hít thở", 1);
        createLesson(m1.getId(), c1.getId(), "Bài 1: Giới thiệu lộ trình & tư thế ngồi đúng", "Hướng dẫn chuẩn bị thảm và hơi thở bụng.", "https://stream.yogadaily.vn/private/basic/lesson1.m3u8", 600, 1, true, "PUBLISHED");
        createLesson(m1.getId(), c1.getId(), "Bài 2: Chuỗi Chào Mặt Trời cơ bản", "Thực hành chậm rãi 12 nhịp Chào Mặt Trời.", "https://stream.yogadaily.vn/private/basic/lesson2.m3u8", 900, 2, false, "PUBLISHED");
        CourseModule m2 = createModule(c1.getId(), "Chương 2: Các tư thế nền tảng", 2);
        createLesson(m2.getId(), c1.getId(), "Bài 3: Tư thế Chiến Binh & Thăng bằng", "Tăng sức mạnh chân và độ tập trung.", "https://stream.yogadaily.vn/private/basic/lesson3.m3u8", 1200, 1, false, "PUBLISHED");
        createLesson(m2.getId(), c1.getId(), "Bài 4: Video đang bảo trì kỹ thuật", "Bài kiểm tra trạng thái video tạm thời không khả dụng.", null, 600, 2, false, "UNAVAILABLE");

        CourseModule m3 = createModule(c2.getId(), "Chương 1: Giải tỏa Cổ Vai Gáy", 1);
        createLesson(m3.getId(), c2.getId(), "Bài 1: Khởi động khớp vai an toàn", "Giải phóng áp lực vùng cổ cho người ngồi máy tính.", "https://stream.yogadaily.vn/private/therapy/lesson1.m3u8", 780, 1, false, "PUBLISHED");
        createLesson(m3.getId(), c2.getId(), "Bài 2: Kéo giãn cột sống ngực & lưng trên", "Bài tập 20 phút buổi tối.", "https://stream.yogadaily.vn/private/therapy/lesson2.m3u8", 1100, 2, false, "PUBLISHED");

        // Promotions / Vouchers (SRS 1.3.8, 1.3.25)
        Promotion p1 = new Promotion();
        p1.setCode("YOGA20");
        p1.setTitle("Ưu đãi Học viên mới giảm 20%");
        p1.setDescription("Giảm 20% cho tất cả khóa học Yoga Online từ 500.000 VND.");
        p1.setDiscountType("PERCENT");
        p1.setDiscountValue(new BigDecimal("20"));
        p1.setMinOrderAmount(new BigDecimal("500000"));
        p1.setMaxUses(200);
        p1.setValidFrom(today.minusDays(5));
        p1.setValidUntil(today.plusDays(60));
        promotionRepository.save(p1);

        Promotion p2 = new Promotion();
        p2.setCode("THERAPY100K");
        p2.setTitle("Voucher giảm 100K khóa Trị liệu");
        p2.setDescription("Áp dụng riêng cho khóa Yoga Trị liệu Cổ Vai Gáy.");
        p2.setDiscountType("FIXED");
        p2.setDiscountValue(new BigDecimal("100000"));
        p2.setMinOrderAmount(new BigDecimal("500000"));
        p2.setApplicableCourseId(c2.getId());
        p2.setMaxUses(50);
        p2.setValidFrom(today.minusDays(5));
        p2.setValidUntil(today.plusDays(45));
        promotionRepository.save(p2);

        // Activation Codes (SRS 2.14)
        ActivationCode ac1 = new ActivationCode();
        ac1.setCode("ACT-THERAPY-2026");
        ac1.setCourse(c2);
        ac1.setMaxUses(5);
        ac1.setExpiresAt(LocalDateTime.now().plusDays(90));
        ac1.setCreatedBy(admin.getId());
        activationCodeRepository.save(ac1);

        ActivationCode acExpired = new ActivationCode();
        acExpired.setCode("ACT-EXPIRED-2025");
        acExpired.setCourse(c1);
        acExpired.setMaxUses(1);
        acExpired.setExpiresAt(LocalDateTime.now().minusDays(1));
        acExpired.setCreatedBy(admin.getId());
        activationCodeRepository.save(acExpired);

        // Seed Leads (SRS 2.4, 2.5, 2.7)
        Lead l1 = new Lead();
        l1.setLeadType("CONSULTATION");
        l1.setFullName("Nguyễn Thảo Vy");
        l1.setEmail("thaovy@example.com");
        l1.setPhone("0912345678");
        l1.setInterest("Yoga Trị liệu Cổ Vai Gáy");
        l1.setSource("WEBSITE_CONSULTATION");
        l1.setStatus("NEW");
        leadRepository.save(l1);

        Lead l2 = new Lead();
        l2.setLeadType("FREE_7_DAYS");
        l2.setFullName("Đỗ Minh Quân");
        l2.setEmail("minhquan@example.com");
        l2.setPhone("0988777666");
        l2.setInterest("Chương trình 7 ngày trẻ, khỏe, đẹp cùng Yoga");
        l2.setSource("FREE_7_DAYS_LANDING");
        l2.setStatus("CONTACTED");
        l2.setDeliveryStatus("SENT");
        leadRepository.save(l2);

        // Seed Orders, Payments & 1 Active Enrollment for student1
        CourseOrder paidOrder = new CourseOrder();
        paidOrder.setOrderCode("ORD-SEED-001");
        paidOrder.setUser(student1);
        paidOrder.setCourse(c1);
        paidOrder.setCourseTitleSnapshot(c1.getTitle());
        paidOrder.setOriginalPriceSnapshot(c1.getPrice());
        paidOrder.setEffectivePriceSnapshot(c1.getEffectivePrice());
        paidOrder.setDiscountAmount(BigDecimal.ZERO);
        paidOrder.setFinalAmount(c1.getEffectivePrice());
        paidOrder.setPaymentMethod("ONLINE_GATEWAY");
        paidOrder.setStatus("COMPLETED");
        paidOrder = orderRepository.save(paidOrder);

        Payment paidPay = new Payment();
        paidPay.setOrder(paidOrder);
        paidPay.setUser(student1);
        paidPay.setAmount(paidOrder.getFinalAmount());
        paidPay.setMethod("ONLINE_GATEWAY");
        paidPay.setStatus("PAID");
        paidPay.setTransactionRef("TX-SEED-PAID-001");
        paidPay.setTransferContent(paidOrder.getOrderCode());
        paidPay.setPaidAt(LocalDateTime.now().minusDays(2));
        paymentRepository.save(paidPay);

        CourseEnrollment enr1 = new CourseEnrollment();
        enr1.setUser(student1);
        enr1.setCourse(c1);
        enr1.setOrderId(paidOrder.getId());
        enr1.setGrantSource("ONLINE_PAYMENT");
        enr1.setStatus("ACTIVE");
        enr1.setProgressPercent(33);
        enrollmentRepository.save(enr1);

        // 1 Pending manual transfer payment waiting for Accountant verification (SRS 2.13)
        CourseOrder pendingOrder = new CourseOrder();
        pendingOrder.setOrderCode("ORD-SEED-002");
        pendingOrder.setUser(student2);
        pendingOrder.setCourse(c3);
        pendingOrder.setCourseTitleSnapshot(c3.getTitle());
        pendingOrder.setOriginalPriceSnapshot(c3.getPrice());
        pendingOrder.setEffectivePriceSnapshot(c3.getEffectivePrice());
        pendingOrder.setDiscountAmount(BigDecimal.ZERO);
        pendingOrder.setFinalAmount(c3.getEffectivePrice());
        pendingOrder.setPaymentMethod("BANK_TRANSFER");
        pendingOrder.setStatus("AWAITING_VERIFICATION");
        pendingOrder = orderRepository.save(pendingOrder);

        Payment pendingPay = new Payment();
        pendingPay.setOrder(pendingOrder);
        pendingPay.setUser(student2);
        pendingPay.setAmount(pendingOrder.getFinalAmount());
        pendingPay.setMethod("BANK_TRANSFER");
        pendingPay.setStatus("PENDING_VERIFICATION");
        pendingPay.setTransactionRef("TX-SEED-BANK-002");
        pendingPay.setTransferContent(pendingOrder.getOrderCode());
        pendingPay.setProofNote("Đã CK Vietcombank lúc 09:30 nội dung ORD-SEED-002");
        paymentRepository.save(pendingPay);

        // 1 Cancelled order (to verify separated financial report in SRS 2.18)
        CourseOrder cancelledOrder = new CourseOrder();
        cancelledOrder.setOrderCode("ORD-SEED-003");
        cancelledOrder.setUser(student2);
        cancelledOrder.setCourse(c1);
        cancelledOrder.setCourseTitleSnapshot(c1.getTitle());
        cancelledOrder.setOriginalPriceSnapshot(c1.getPrice());
        cancelledOrder.setEffectivePriceSnapshot(c1.getEffectivePrice());
        cancelledOrder.setDiscountAmount(BigDecimal.ZERO);
        cancelledOrder.setFinalAmount(c1.getEffectivePrice());
        cancelledOrder.setStatus("CANCELLED");
        cancelledOrder.setNote("Học viên đổi ý");
        orderRepository.save(cancelledOrder);

        log.info("Seeded SRS v1.1 demo dataset successfully (7 roles, 8 users, CMS, Blog, Classes, Schedules, Online Courses, Leads, Orders, Payments).");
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

    private User createUser(String fullName, String email, String phone, Role role) {
        User u = new User();
        u.setFullName(fullName);
        u.setEmail(email);
        u.setPhone(phone);
        u.setPasswordHash(passwordEncoder.encode("Yoga@123"));
        u.setRole(role);
        u.setStatus("ACTIVE");
        return userRepository.save(u);
    }

    private void seedSiteContents(Long adminId) {
        createSite("home-hero", "HOME", "Yoga Daily — Khỏe Thân, An Tâm, Sống Trọn Vẹn",
                "Trung tâm Yoga trực tiếp & Nền tảng học Yoga Online chuẩn bài bản.",
                "Chào mừng bạn đến với Yoga Daily. Khám phá lớp học trực tiếp, lịch khai giảng và khóa học video học mọi lúc mọi nơi.",
                "https://cdn.yogadaily.vn/banners/home-hero.jpg", null, "PUBLISHED", 1, adminId);
        createSite("about-brand", "ABOUT", "Giới thiệu Thương hiệu Yoga Daily",
                "Hơn 10 năm đồng hành cùng sức khỏe cộng đồng Việt Nam.",
                "Yoga Daily được sáng lập với sứ mệnh lan tỏa phương pháp tập luyện Yoga khoa học, an toàn cho mọi lứa tuổi.",
                "https://cdn.yogadaily.vn/about/studio.jpg", null, "PUBLISHED", 2, adminId);
        createSite("vision-mission", "VISION_MISSION", "Tầm nhìn, Sứ mệnh & Giá trị Cốt lõi",
                "Sức khỏe bền vững bắt đầu từ hơi thở mỗi ngày.",
                "Tầm nhìn: Trở thành hệ sinh thái Yoga chuẩn mực hàng đầu. Giá trị: Tận tâm – Khoa học – Cộng đồng.",
                null, null, "PUBLISHED", 3, adminId);
        createSite("service-corporate", "SERVICE", "Dịch vụ Yoga Doanh nghiệp & Workshop",
                "Thiết kế chương trình chăm sóc sức khỏe nhân sự tại văn phòng.",
                "Cung cấp HLV chuyên nghiệp đến trực tiếp doanh nghiệp, workshop giảm stress cổ vai gáy và Yoga Retreat.",
                null, null, "PUBLISHED", 4, adminId);
        createSite("recruitment-hlv", "RECRUITMENT", "Tuyển dụng Huấn luyện viên Yoga & Tư vấn viên",
                "Gia nhập đội ngũ Yoga Daily năng động, chuyên nghiệp.",
                "Tuyển dụng HLV Yoga có chứng chỉ 200h trở lên và Tư vấn viên tuyển sinh làm việc tại TP.HCM.",
                null, null, "PUBLISHED", 5, adminId);
        createSite("contact-info", "CONTACT_INFO", "Thông tin Liên hệ Chính thức",
                "Hotline, địa chỉ cơ sở và email hỗ trợ học viên.",
                "Địa chỉ: 123 Nguyễn Đình Chiểu, Quận 3, TP.HCM | Hotline: 1900 6868 | Email: support@yogadaily.vn | Giờ làm việc: 06:00 - 21:00 hằng ngày.",
                null, "{\"hotline\":\"1900 6868\",\"email\":\"support@yogadaily.vn\",\"address\":\"123 Nguyễn Đình Chiểu, Quận 3, TP.HCM\"}",
                "PUBLISHED", 6, adminId);
        createSite("draft-secret-promo", "HOME", "Trang Nháp Nội bộ (Chưa xuất bản)",
                "Bản nháp kiểm tra quy tắc không lộ nội dung DRAFT.",
                "Nội dung nháp này không bao giờ được hiển thị ở API công khai.",
                null, null, "DRAFT", 99, adminId);
    }

    private void createSite(String key, String type, String title, String summary, String content,
                            String mediaUrl, String extra, String status, int order, Long updatedBy) {
        SiteContent c = new SiteContent();
        c.setPageKey(key);
        c.setSectionType(type);
        c.setTitle(title);
        c.setSummary(summary);
        c.setContent(content);
        c.setMediaUrl(mediaUrl);
        c.setExtraMetadata(extra);
        c.setStatus(status);
        c.setSortOrder(order);
        c.setUpdatedBy(updatedBy);
        siteContentRepository.save(c);
    }

    private void seedBlogPosts(Long adminId) {
        createPost("5-tu-the-yoga-buoi-sang", "5 Tư thế Yoga Buổi sáng Đánh thức Năng lượng", "BLOG_YOGA",
                "Chỉ cần 10 phút mỗi sáng để cơ thể dẻo dai và tinh thần tỉnh táo.",
                "Hướng dẫn chi tiết 5 tư thế: Mèo-Bò, Chó Úp Mặt, Rắn Hổ Mang, Em Bé và Chiến Binh I...",
                "https://cdn.yogadaily.vn/blog/morning.jpg", null, "HLV Nguyễn Minh Anh", "PUBLISHED", adminId);
        createPost("video-huong-dan-tho-bung", "Video Hướng dẫn Kỹ thuật Thở Bụng Chuẩn", "VIDEO_PUBLIC",
                "Video công khai giúp người mới làm chủ hơi thở trong Yoga.",
                "Hít sâu căng tròn bụng, thở ra nhẹ nhàng hóp bụng lại để kích hoạt hệ thần kinh thư giãn.",
                "https://cdn.yogadaily.vn/blog/breathing.jpg", "https://youtube.com/watch?v=demo-breathing", "HLV Phạm Thu Hà", "PUBLISHED", adminId);
        createPost("bai-nhap-chua-xuat-ban", "Bài viết Nháp Chưa Công khai", "NEWS",
                "Bản nháp nội bộ.", "Nội dung đang chờ biên tập viên duyệt xuất bản.",
                null, null, "Biên tập Nội dung", "DRAFT", adminId);
    }

    private void createPost(String slug, String title, String cat, String summary, String content,
                            String thumb, String video, String author, String status, Long updatedBy) {
        BlogPost p = new BlogPost();
        p.setSlug(slug);
        p.setTitle(title);
        p.setCategory(cat);
        p.setSummary(summary);
        p.setContent(content);
        p.setThumbnailUrl(thumb);
        p.setVideoUrl(video);
        p.setAuthorName(author);
        p.setStatus(status);
        if ("PUBLISHED".equals(status)) p.setPublishedAt(LocalDateTime.now().minusDays(1));
        p.setUpdatedBy(updatedBy);
        blogPostRepository.save(p);
    }

    private Instructor createInstructor(Long userId, String name, String title, String level,
                                        String specialty, int exp, String bio) {
        Instructor i = new Instructor();
        i.setUserId(userId);
        i.setFullName(name);
        i.setTitle(title);
        i.setLevel(level);
        i.setSpecialty(specialty);
        i.setExperienceYears(exp);
        i.setBio(bio);
        i.setActive(true);
        return instructorRepository.save(i);
    }

    private YogaClass createDirectClass(String code, String name, String cat, String level, String audience,
                                        String format, int duration, BigDecimal fee, boolean contactPrice,
                                        String desc, Instructor inst, String publishStatus) {
        YogaClass c = new YogaClass();
        c.setCode(code);
        c.setName(name);
        c.setCategory(cat);
        c.setLevel(level);
        c.setTargetAudience(audience);
        c.setLearningFormat(format);
        c.setDurationMinutes(duration);
        c.setFee(fee);
        c.setContactForPrice(contactPrice);
        c.setDescription(desc);
        c.setContent(desc);
        c.setInstructor(inst);
        c.setPublishStatus(publishStatus);
        return yogaClassRepository.save(c);
    }

    private void createSchedule(YogaClass yc, Instructor inst, LocalDate date, LocalTime start, LocalTime end,
                                String location, String format, int cap, int enrolled, String status, String note) {
        ClassSchedule s = new ClassSchedule();
        s.setYogaClass(yc);
        s.setInstructor(inst);
        s.setScheduleDate(date);
        s.setStartTime(start);
        s.setEndTime(end);
        s.setLocation(location);
        s.setLearningFormat(format);
        s.setCapacity(cap);
        s.setEnrolledCount(enrolled);
        s.setStatus(status);
        s.setNote(note);
        scheduleRepository.save(s);
    }

    private OnlineCourse createOnlineCourse(String code, String slug, String title, String cat, Instructor inst,
                                            String summary, String thumb, String intro, BigDecimal price,
                                            BigDecimal salePrice, boolean contactPrice, String accessType,
                                            Integer accessDays, String status) {
        OnlineCourse c = new OnlineCourse();
        c.setCode(code);
        c.setSlug(slug);
        c.setTitle(title);
        c.setCategory(cat);
        c.setInstructor(inst);
        c.setSummary(summary);
        c.setDescription(summary + " Giáo trình video quay sắc nét, có hướng dẫn chi tiết từng tư thế.");
        c.setThumbnailUrl(thumb);
        c.setIntroVideoUrl(intro);
        c.setPrice(price);
        c.setSalePrice(salePrice);
        c.setContactForPrice(contactPrice);
        c.setAccessType(accessType);
        c.setAccessDurationDays(accessDays);
        c.setStatus(status);
        return courseRepository.save(c);
    }

    private CourseModule createModule(Long courseId, String title, int order) {
        CourseModule m = new CourseModule();
        m.setCourseId(courseId);
        m.setTitle(title);
        m.setSortOrder(order);
        return moduleRepository.save(m);
    }

    private void createLesson(Long moduleId, Long courseId, String title, String content, String videoUrl,
                              int durationSec, int order, boolean previewFree, String status) {
        CourseLesson l = new CourseLesson();
        l.setModuleId(moduleId);
        l.setCourseId(courseId);
        l.setTitle(title);
        l.setContent(content);
        l.setVideoUrl(videoUrl);
        l.setDurationSeconds(durationSec);
        l.setSortOrder(order);
        l.setPreviewFree(previewFree);
        l.setStatus(status);
        lessonRepository.save(l);
    }
}
