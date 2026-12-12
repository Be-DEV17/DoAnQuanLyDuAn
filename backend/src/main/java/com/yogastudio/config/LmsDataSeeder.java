package com.yogastudio.config;

import com.yogastudio.modules.auth.User;
import com.yogastudio.modules.auth.UserRepository;
import com.yogastudio.modules.catalog.Instructor;
import com.yogastudio.modules.catalog.InstructorRepository;
import com.yogastudio.modules.lms.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Component
@Order(5)
public class LmsDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(LmsDataSeeder.class);

    private final AppProperties appProperties;
    private final OnlineCourseRepository courseRepository;
    private final CourseModuleRepository moduleRepository;
    private final CourseLessonRepository lessonRepository;
    private final ActivationCodeRepository activationCodeRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final InstructorRepository instructorRepository;
    private final UserRepository userRepository;

    public LmsDataSeeder(AppProperties appProperties,
                         OnlineCourseRepository courseRepository,
                         CourseModuleRepository moduleRepository,
                         CourseLessonRepository lessonRepository,
                         ActivationCodeRepository activationCodeRepository,
                         CourseEnrollmentRepository enrollmentRepository,
                         InstructorRepository instructorRepository,
                         UserRepository userRepository) {
        this.appProperties = appProperties;
        this.courseRepository = courseRepository;
        this.moduleRepository = moduleRepository;
        this.lessonRepository = lessonRepository;
        this.activationCodeRepository = activationCodeRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.instructorRepository = instructorRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!appProperties.getSeed().isEnabled()) return;
        if (courseRepository.count() > 0) return;

        log.info("Seeding Online Courses, Modules, Lessons, Activation Codes & Enrollments (SRS 2.10, 2.14-2.16)...");
        List<Instructor> instructors = instructorRepository.findAll();
        Instructor hlv1 = instructors.size() > 0 ? instructors.get(0) : null;
        Instructor hlv2 = instructors.size() > 1 ? instructors.get(1) : hlv1;
        Instructor hlv3 = instructors.size() > 2 ? instructors.get(2) : hlv1;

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
        createOnlineCourse("ONL-SLIM-01", "yoga-giam-can-thon-gon-21-ngay",
                "Yoga Giảm cân & Săn chắc 21 Ngày", "GIAM_CAN", hlv3,
                "Chuỗi bài Vinyasa đốt mỡ toàn thân, giữ vóc dáng linh hoạt.",
                "https://cdn.yogadaily.vn/thumbs/slim21.jpg", "https://cdn.yogadaily.vn/intro/slim21.mp4",
                new BigDecimal("1190000"), null, false, "FIXED_DAYS", 180, "PUBLISHED");
        createOnlineCourse("ONL-TTC-01", "nen-tang-dao-tao-hlv-yoga-online",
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

        CourseModule m1 = createModule(c1.getId(), "Chương 1: Khởi động & Kỹ thuật Hít thở", 1);
        createLesson(m1.getId(), c1.getId(), "Bài 1: Giới thiệu lộ trình & tư thế ngồi đúng", "Hướng dẫn chuẩn bị thảm và hơi thở bụng.", "https://stream.yogadaily.vn/private/basic/lesson1.m3u8", 600, 1, true, "PUBLISHED");
        createLesson(m1.getId(), c1.getId(), "Bài 2: Chuỗi Chào Mặt Trời cơ bản", "Thực hành chậm rãi 12 nhịp Chào Mặt Trời.", "https://stream.yogadaily.vn/private/basic/lesson2.m3u8", 900, 2, false, "PUBLISHED");
        CourseModule m2 = createModule(c1.getId(), "Chương 2: Các tư thế nền tảng", 2);
        createLesson(m2.getId(), c1.getId(), "Bài 3: Tư thế Chiến Binh & Thăng bằng", "Tăng sức mạnh chân và độ tập trung.", "https://stream.yogadaily.vn/private/basic/lesson3.m3u8", 1200, 1, false, "PUBLISHED");
        createLesson(m2.getId(), c1.getId(), "Bài 4: Video đang bảo trì kỹ thuật", "Bài kiểm tra trạng thái video tạm thời không khả dụng.", null, 600, 2, false, "UNAVAILABLE");

        CourseModule m3 = createModule(c2.getId(), "Chương 1: Giải tỏa Cổ Vai Gáy", 1);
        createLesson(m3.getId(), c2.getId(), "Bài 1: Khởi động khớp vai an toàn", "Giải phóng áp lực vùng cổ cho người ngồi máy tính.", "https://stream.yogadaily.vn/private/therapy/lesson1.m3u8", 780, 1, false, "PUBLISHED");
        createLesson(m3.getId(), c2.getId(), "Bài 2: Kéo giãn cột sống ngực & lưng trên", "Bài tập 20 phút buổi tối.", "https://stream.yogadaily.vn/private/therapy/lesson2.m3u8", 1100, 2, false, "PUBLISHED");

        Long adminId = userRepository.findByEmailIgnoreCase("admin@yogadaily.vn").map(User::getId).orElse(null);

        ActivationCode ac1 = new ActivationCode();
        ac1.setCode("ACT-THERAPY-2026");
        ac1.setCourse(c2);
        ac1.setMaxUses(5);
        ac1.setExpiresAt(LocalDateTime.now().plusDays(90));
        ac1.setCreatedBy(adminId);
        activationCodeRepository.save(ac1);

        ActivationCode acExpired = new ActivationCode();
        acExpired.setCode("ACT-EXPIRED-2025");
        acExpired.setCourse(c1);
        acExpired.setMaxUses(1);
        acExpired.setExpiresAt(LocalDateTime.now().minusDays(1));
        acExpired.setCreatedBy(adminId);
        activationCodeRepository.save(acExpired);

        userRepository.findByEmailIgnoreCase("student@yogadaily.vn").ifPresent(student1 -> {
            CourseEnrollment e = new CourseEnrollment();
            e.setUser(student1);
            e.setCourse(c1);
            e.setGrantSource("ADMIN_GRANT");
            e.setStatus("ACTIVE");
            e.setProgressPercent(33);
            enrollmentRepository.save(e);
        });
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
        c.setDescription(summary + " Giáo trình video quay sắc nét, hướng dẫn chi tiết từng tư thế.");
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
