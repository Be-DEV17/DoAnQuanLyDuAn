package com.yogastudio.config;

import com.yogastudio.modules.catalog.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

@Component
@Order(3)
public class CatalogDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CatalogDataSeeder.class);

    private final AppProperties appProperties;
    private final Environment environment;
    private final InstructorRepository instructorRepository;
    private final YogaClassRepository yogaClassRepository;
    private final ClassScheduleRepository scheduleRepository;
    private final PromotionRepository promotionRepository;

    public CatalogDataSeeder(AppProperties appProperties,
                             Environment environment,
                             InstructorRepository instructorRepository,
                             YogaClassRepository yogaClassRepository,
                             ClassScheduleRepository scheduleRepository,
                             PromotionRepository promotionRepository) {
        this.appProperties = appProperties;
        this.environment = environment;
        this.instructorRepository = instructorRepository;
        this.yogaClassRepository = yogaClassRepository;
        this.scheduleRepository = scheduleRepository;
        this.promotionRepository = promotionRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!appProperties.getSeed().isEnabled()) return;
        if (instructorRepository.count() > 0) return;

        log.info("Seeding Instructors, Direct Yoga Classes, Schedules & Promotions (SRS 1.3.2, 2.2, 2.3, 1.3.8)...");

        Instructor hlv1 = createInstructor("Nguyễn Minh Anh", "Giám đốc Chuyên môn", "MASTER",
                "Yoga Cơ bản & Đào tạo HLV 200h", 10, "Chứng chỉ Yoga Alliance E-RYT 500, hơn 10 năm đào tạo HLV Yoga.");
        Instructor hlv2 = createInstructor("Phạm Thu Hà", "Giảng viên Trị liệu", "SENIOR_TRAINER",
                "Yoga Trị liệu Cổ Vai Gáy & Phục hồi", 7, "Chuyên sâu Yoga phục hồi cột sống cho dân văn phòng.");
        Instructor hlv3 = createInstructor("Võ Quốc Bảo", "HLV Vinyasa & Giảm cân", "CERTIFIED_INSTRUCTOR",
                "Vinyasa Flow & Yoga Giảm cân", 5, "Thiết kế giáo trình đốt mỡ an toàn, tăng sức bền.");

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

        LocalDate today = LocalDate.now();
        boolean isTestProfile = environment.acceptsProfiles(Profiles.of("test"));
        createSchedule(cls1, hlv1, today.plusDays(1), LocalTime.of(7, 0), LocalTime.of(8, 0), "Cơ sở Quận 1 - Phòng Sen", "OFFLINE", 20, isTestProfile ? 12 : 0, "OPEN", "Khai giảng tuần này");
        createSchedule(cls2, hlv2, today.plusDays(2), LocalTime.of(18, 0), LocalTime.of(19, 15), "Cơ sở Quận 1 - Phòng Bình An", "OFFLINE", 15, isTestProfile ? 15 : 0, isTestProfile ? "FULL" : "OPEN", isTestProfile ? "Lớp đã đủ chỗ" : "Sẵn sàng nhận đăng ký");
        createSchedule(cls3, hlv1, today.plusDays(5), LocalTime.of(8, 30), LocalTime.of(11, 30), "Cơ sở Quận 3 - Hội trường Lớn", "HYBRID", 25, isTestProfile ? 10 : 0, "OPEN", "Lịch khai giảng khóa mới");
        createSchedule(cls1, hlv3, today.minusDays(2), LocalTime.of(17, 30), LocalTime.of(18, 30), "Cơ sở Quận 1 - Phòng Sen", "OFFLINE", 20, isTestProfile ? 18 : 0, "EXPIRED", "Buổi đã diễn ra");

        if (promotionRepository.count() == 0) {
            Promotion p1 = new Promotion();
            p1.setCode("YOGA20");
            p1.setTitle("Ưu đãi Học viên mới giảm 20%");
            p1.setDescription("Giảm 20% cho đơn từ 500.000 VND.");
            p1.setDiscountType("PERCENT");
            p1.setDiscountValue(new BigDecimal("20"));
            p1.setMinOrderAmount(new BigDecimal("500000"));
            p1.setMaxUses(200);
            p1.setValidFrom(today.minusDays(5));
            p1.setValidUntil(today.plusDays(60));
            promotionRepository.save(p1);

            Promotion p2 = new Promotion();
            p2.setCode("SAVE100K");
            p2.setTitle("Voucher giảm trực tiếp 100.000 VND");
            p2.setDescription("Áp dụng cho đơn từ 800.000 VND.");
            p2.setDiscountType("FIXED");
            p2.setDiscountValue(new BigDecimal("100000"));
            p2.setMinOrderAmount(new BigDecimal("800000"));
            p2.setMaxUses(50);
            p2.setValidFrom(today.minusDays(5));
            p2.setValidUntil(today.plusDays(45));
            promotionRepository.save(p2);
        }
    }

    private Instructor createInstructor(String name, String title, String level, String specialty, int exp, String bio) {
        Instructor i = new Instructor();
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
}
