package com.yogastudio.modules.chatbot;

import com.yogastudio.modules.audit.AuditLog;
import com.yogastudio.modules.audit.AuditLogRepository;
import com.yogastudio.modules.auth.UserRepository;
import com.yogastudio.modules.catalog.*;
import com.yogastudio.modules.cms.BlogPost;
import com.yogastudio.modules.cms.BlogPostRepository;
import com.yogastudio.modules.cms.SiteContent;
import com.yogastudio.modules.cms.SiteContentRepository;
import com.yogastudio.modules.leads.Lead;
import com.yogastudio.modules.leads.LeadRepository;
import com.yogastudio.modules.lms.*;
import com.yogastudio.modules.omnichannel.SocialChannelLinkService;
import com.yogastudio.modules.reporting.ReportService;
import com.yogastudio.security.AuthPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class ChatbotKnowledgeContextService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final YogaClassRepository yogaClassRepository;
    private final ClassScheduleRepository classScheduleRepository;
    private final OnlineCourseRepository onlineCourseRepository;
    private final PromotionRepository promotionRepository;
    private final InstructorRepository instructorRepository;
    private final SiteContentRepository siteContentRepository;
    private final BlogPostRepository blogPostRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final CourseOrderRepository orderRepository;
    private final LeadRepository leadRepository;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final ChatbotFaqRepository faqRepository;
    private final ChatSessionRepository chatSessionRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final ReportService reportService;
    private final SocialChannelLinkService socialLinkService;

    public ChatbotKnowledgeContextService(YogaClassRepository yogaClassRepository,
                                          ClassScheduleRepository classScheduleRepository,
                                          OnlineCourseRepository onlineCourseRepository,
                                          PromotionRepository promotionRepository,
                                          InstructorRepository instructorRepository,
                                          SiteContentRepository siteContentRepository,
                                          BlogPostRepository blogPostRepository,
                                          CourseEnrollmentRepository enrollmentRepository,
                                          CourseOrderRepository orderRepository,
                                          LeadRepository leadRepository,
                                          UserRepository userRepository,
                                          AuditLogRepository auditLogRepository,
                                          ChatbotFaqRepository faqRepository,
                                          ChatSessionRepository chatSessionRepository,
                                          ChatMessageRepository chatMessageRepository,
                                          ReportService reportService,
                                          SocialChannelLinkService socialLinkService) {
        this.yogaClassRepository = yogaClassRepository;
        this.classScheduleRepository = classScheduleRepository;
        this.onlineCourseRepository = onlineCourseRepository;
        this.promotionRepository = promotionRepository;
        this.instructorRepository = instructorRepository;
        this.siteContentRepository = siteContentRepository;
        this.blogPostRepository = blogPostRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.orderRepository = orderRepository;
        this.leadRepository = leadRepository;
        this.userRepository = userRepository;
        this.auditLogRepository = auditLogRepository;
        this.faqRepository = faqRepository;
        this.chatSessionRepository = chatSessionRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.reportService = reportService;
        this.socialLinkService = socialLinkService;
    }

    public record CustomerSnapshot(
            List<YogaClass> publishedClasses,
            List<ClassSchedule> upcomingSchedules,
            List<OnlineCourse> publishedCourses,
            List<Promotion> activePromotions,
            List<Instructor> activeInstructors,
            Optional<SiteContent> contactInfo,
            List<ChatbotFaq> activeFaqs,
            List<CourseEnrollment> myEnrollments,
            List<CourseOrder> myOrders,
            String facebookUrl,
            String zaloUrl,
            String promptContext
    ) {}

    public record AdminSnapshot(
            String role,
            boolean canViewFinance,
            boolean canViewLeads,
            boolean canViewCatalogLms,
            boolean canViewCmsFaq,
            boolean canViewAudit,
            Map<String, Object> reportSummary,
            List<CourseOrder> pendingOrders,
            List<Lead> recentNewLeads,
            long publishedClassCount,
            long upcomingScheduleCount,
            long publishedCourseCount,
            long publishedBlogCount,
            long activeFaqCount,
            long totalChatSessions,
            long chatbotLeadsCaptured,
            long totalChatMessages,
            List<AuditLog> recentAuditLogs,
            String promptContext
    ) {}

    @Transactional(readOnly = true)
    public CustomerSnapshot loadCustomerSnapshot(AuthPrincipal actor) {
        List<YogaClass> classes = yogaClassRepository.findByPublishStatusInOrderByIdAsc(List.of("PUBLISHED"));
        LocalDate today = LocalDate.now();
        List<ClassSchedule> schedules = classScheduleRepository
                .findByScheduleDateBetweenOrderByScheduleDateAscStartTimeAsc(today, today.plusDays(14))
                .stream()
                .filter(s -> !"CANCELLED".equalsIgnoreCase(s.getStatus()))
                .toList();
        List<OnlineCourse> courses = onlineCourseRepository.findByStatusInOrderByIdAsc(List.of("PUBLISHED"));
        List<Promotion> promotions = promotionRepository
                .findByActiveTrueAndValidFromLessThanEqualAndValidUntilGreaterThanEqual(today, today);
        List<Instructor> instructors = instructorRepository.findByActiveTrueOrderByIdAsc();
        Optional<SiteContent> contact = siteContentRepository
                .findBySectionTypeIgnoreCaseAndStatusOrderBySortOrderAscIdAsc("CONTACT_INFO", "PUBLISHED")
                .stream().findFirst();
        List<ChatbotFaq> faqs = faqRepository.findByActiveTrueOrderByPriorityAscIdAsc();
        SocialChannelLinkService.SocialLinksDto socialLinks = socialLinkService.getLinks();
        String facebookUrl = socialLinks.facebookUrl() != null ? socialLinks.facebookUrl() : "";
        String zaloUrl = socialLinks.zaloUrl() != null ? socialLinks.zaloUrl() : "";

        List<CourseEnrollment> myEnrollments = List.of();
        List<CourseOrder> myOrders = List.of();
        if (actor != null && actor.getId() != null) {
            myEnrollments = enrollmentRepository.findByUserIdOrderByGrantedAtDesc(actor.getId());
            myOrders = orderRepository.findByUserIdOrderByCreatedAtDesc(actor.getId());
        }

        StringBuilder ctx = new StringBuilder();
        ctx.append("=== DỮ LIỆU CÔNG KHAI ZENFLOWYOGA (CHỈ DÙNG THÔNG TIN NÀY, KHÔNG BỊA THÊM) ===\n");
        ctx.append("\n[1. LỚP TRỰC TIẾP ĐANG MỞ]\n");
        if (classes.isEmpty()) {
            ctx.append("- Hiện chưa có lớp trực tiếp nào công bố.\n");
        } else {
            for (YogaClass c : classes) {
                ctx.append("- ").append(c.getName())
                        .append(" (Mã: ").append(c.getCode())
                        .append(", Trình độ: ").append(c.getLevel())
                        .append(", Hình thức: ").append(c.getLearningFormat())
                        .append(", Học phí: ").append(formatFee(c.getFee(), c.getContactForPrice()))
                        .append(")\n");
            }
        }

        ctx.append("\n[2. LỊCH HỌC 14 NGÀY TỚI]\n");
        if (schedules.isEmpty()) {
            ctx.append("- Hiện chưa có lịch học mở mới trong 14 ngày tới.\n");
        } else {
            schedules.stream().limit(8).forEach(s -> ctx.append("- ")
                    .append(s.getYogaClass().getName())
                    .append(" | Ngày ").append(s.getScheduleDate().format(DATE_FMT))
                    .append(" ").append(s.getStartTime().format(TIME_FMT)).append("-").append(s.getEndTime().format(TIME_FMT))
                    .append(" | Địa điểm: ").append(s.getLocation())
                    .append(" | Còn ").append(s.getAvailableSlots()).append("/").append(s.getCapacity()).append(" chỗ\n"));
        }

        ctx.append("\n[3. KHÓA HỌC YOGA ONLINE]\n");
        if (courses.isEmpty()) {
            ctx.append("- Hiện chưa có khóa học Online nào công bố.\n");
        } else {
            for (OnlineCourse oc : courses) {
                ctx.append("- ").append(oc.getTitle())
                        .append(" (Mã: ").append(oc.getCode())
                        .append(", Giá: ").append(formatFee(oc.getEffectivePrice(), oc.getContactForPrice()))
                        .append(")\n");
            }
        }

        ctx.append("\n[4. MÃ KHUYẾN MÃI ĐANG ÁP DỤNG]\n");
        if (promotions.isEmpty()) {
            ctx.append("- Hiện chưa có mã khuyến mãi đang hoạt động.\n");
        } else {
            for (Promotion p : promotions) {
                ctx.append("- Mã ").append(p.getCode()).append(": ").append(p.getTitle())
                        .append(" (Giảm ").append(formatDiscount(p))
                        .append(", HSD: ").append(p.getValidUntil().format(DATE_FMT)).append(")\n");
            }
        }

        ctx.append("\n[5. ĐỘI NGŨ HUẤN LUYỆN VIÊN]\n");
        instructors.stream().limit(6).forEach(i -> ctx.append("- ")
                .append(i.getFullName()).append(" (").append(i.getSpecialty())
                .append(", ").append(i.getExperienceYears()).append(" năm kinh nghiệm)\n"));

        ctx.append("\n[6. THÔNG TIN LIÊN HỆ]\n");
        ctx.append(contact.map(SiteContent::getContent)
                .orElse("128 Đường Hoa Sứ, Phú Nhuận, TP.HCM | Hotline: 028 3899 6868 | Mở cửa: 05:30 - 21:30")).append("\n");
        if (!facebookUrl.isBlank()) {
            ctx.append("- Facebook chính thức (khi khách hỏi Facebook / FB / Fanpage, luôn cung cấp chính xác đường link này): ").append(facebookUrl).append("\n");
        }
        if (!zaloUrl.isBlank()) {
            ctx.append("- Zalo chính thức (khi khách hỏi Zalo / Zalo OA, luôn cung cấp chính xác đường link này): ").append(zaloUrl).append("\n");
        }

        if (!faqs.isEmpty()) {
            ctx.append("\n[7. KHO TRI THỨC FAQ]\n");
            faqs.stream().limit(10).forEach(f -> ctx.append("- Q: ").append(f.getQuestion())
                    .append(" => A: ").append(f.getAnswer()).append("\n"));
        }

        if (actor != null) {
            ctx.append("\n[8. THÔNG TIN CÁ NHÂN CỦA HỌC VIÊN ĐANG ĐĂNG NHẬP: ").append(actor.getFullName()).append("]\n");
            ctx.append("- Số khóa học Online đã sở hữu: ").append(myEnrollments.size()).append("\n");
            myEnrollments.stream().limit(5).forEach(e -> ctx.append("  + ")
                    .append(e.getCourse().getTitle()).append(" (Trạng thái: ").append(e.getStatus())
                    .append(", Tiến độ: ").append(e.getProgressPercent()).append("%)\n"));
            ctx.append("- Số đơn hàng gần đây: ").append(myOrders.size()).append("\n");
            myOrders.stream().limit(5).forEach(o -> ctx.append("  + Đơn ").append(o.getOrderCode())
                    .append(" - ").append(o.getCourseTitleSnapshot())
                    .append(" | ").append(formatVnd(o.getFinalAmount()))
                    .append(" | Trạng thái: ").append(o.getStatus()).append("\n"));
        }

        return new CustomerSnapshot(classes, schedules, courses, promotions, instructors, contact,
                faqs, myEnrollments, myOrders, facebookUrl, zaloUrl, ctx.toString());
    }

    @Transactional(readOnly = true)
    public AdminSnapshot loadAdminSnapshot(AuthPrincipal actor) {
        String role = actor.getRole() != null ? actor.getRole().toUpperCase() : "";
        boolean isAdmin = "ADMIN".equals(role);
        boolean canViewFinance = isAdmin || "ACCOUNTANT".equals(role);
        boolean canViewLeads = isAdmin || "CONSULTANT".equals(role);
        boolean canViewCatalogLms = isAdmin || "COURSE_MANAGER".equals(role);
        boolean canViewCmsFaq = isAdmin || "CONTENT_EDITOR".equals(role) || "INSTRUCTOR".equals(role) || "CONSULTANT".equals(role);
        boolean canViewAudit = isAdmin;

        Map<String, Object> report = (canViewFinance || canViewLeads || canViewCatalogLms)
                ? reportService.buildSummaryReport(null, null)
                : Map.of();

        List<CourseOrder> pendingOrders = canViewFinance
                ? orderRepository.findAllByOrderByCreatedAtDesc().stream()
                    .filter(o -> List.of("PENDING", "AWAITING_VERIFICATION").contains(o.getStatus().toUpperCase()))
                    .toList()
                : List.of();

        List<Lead> recentNewLeads = canViewLeads
                ? leadRepository.findAllByOrderByCreatedAtDesc().stream()
                    .filter(l -> "NEW".equalsIgnoreCase(l.getStatus()))
                    .toList()
                : List.of();

        LocalDate today = LocalDate.now();
        long publishedClassCount = canViewCatalogLms
                ? yogaClassRepository.findByPublishStatusInOrderByIdAsc(List.of("PUBLISHED")).size() : 0;
        long upcomingScheduleCount = canViewCatalogLms
                ? classScheduleRepository.findByScheduleDateBetweenOrderByScheduleDateAscStartTimeAsc(today, today.plusDays(14)).size() : 0;
        long publishedCourseCount = canViewCatalogLms
                ? onlineCourseRepository.findByStatusInOrderByIdAsc(List.of("PUBLISHED")).size() : 0;
        long publishedBlogCount = canViewCmsFaq
                ? blogPostRepository.findByStatusOrderByPublishedAtDescIdDesc("PUBLISHED").size() : 0;
        long activeFaqCount = canViewCmsFaq ? faqRepository.countByActiveTrue() : 0;

        long totalChatSessions = (canViewLeads || canViewCmsFaq) ? chatSessionRepository.count() : 0;
        long chatbotLeadsCaptured = (canViewLeads || canViewCmsFaq) ? chatSessionRepository.countByStatusIgnoreCase("LEAD_CAPTURED") : 0;
        long totalChatMessages = (canViewLeads || canViewCmsFaq) ? chatMessageRepository.count() : 0;

        List<AuditLog> recentAuditLogs = canViewAudit
                ? auditLogRepository.findTop100ByOrderByCreatedAtDesc().stream().limit(8).toList()
                : List.of();

        StringBuilder ctx = new StringBuilder();
        ctx.append("=== NGỮ CẢNH QUẢN TRỊ NỘI BỘ ZENFLOWYOGA (VAI TRÒ: ").append(role).append(") ===\n");
        ctx.append("Chỉ được trả lời trong phạm vi quyền của vai trò ").append(role).append(" dựa trên số liệu thật dưới đây:\n");

        if (canViewFinance && report.containsKey("financialSummary")) {
            @SuppressWarnings("unchecked")
            Map<String, Object> fin = (Map<String, Object>) report.get("financialSummary");
            @SuppressWarnings("unchecked")
            Map<String, Object> ord = (Map<String, Object>) report.get("ordersSummary");
            ctx.append("\n[TÀI CHÍNH & ĐƠN HÀNG (SRS 2.18)]\n");
            ctx.append("- Doanh thu đã xác nhận (PAID/COMPLETED): ").append(formatVnd((BigDecimal) fin.get("confirmedRevenue"))).append("\n");
            ctx.append("- Đơn hủy tách riêng: ").append(ord.get("cancelledOrdersCount")).append(" đơn (")
                    .append(formatVnd((BigDecimal) fin.get("cancelledOrdersAmount"))).append(")\n");
            ctx.append("- Đơn hoàn tiền tách riêng: ").append(ord.get("refundedOrdersCount")).append(" đơn (")
                    .append(formatVnd((BigDecimal) fin.get("refundedOrdersAmount"))).append(")\n");
            ctx.append("- Đơn đang chờ thanh toán / chờ kế toán đối soát: ").append(pendingOrders.size()).append("\n");
            pendingOrders.stream().limit(5).forEach(o -> ctx.append("  + ").append(o.getOrderCode())
                    .append(" | ").append(o.getCourseTitleSnapshot())
                    .append(" | ").append(formatVnd(o.getFinalAmount()))
                    .append(" | ").append(o.getStatus()).append("\n"));
        }

        if (canViewLeads) {
            ctx.append("\n[LEAD & TƯ VẤN]\n");
            ctx.append("- Tổng Lead toàn hệ thống: ").append(report.getOrDefault("totalLeads", 0)).append("\n");
            ctx.append("- Số Lead trạng thái NEW cần chăm sóc: ").append(recentNewLeads.size()).append("\n");
            recentNewLeads.stream().limit(5).forEach(l -> ctx.append("  + ").append(l.getFullName())
                    .append(" (").append(l.getLeadType()).append(", nguồn ").append(l.getSource())
                    .append(") - Quan tâm: ").append(l.getInterest()).append("\n"));
        }

        if (canViewCatalogLms) {
            ctx.append("\n[LỚP HỌC, LỊCH TẬP & KHÓA ONLINE LMS]\n");
            ctx.append("- Lớp trực tiếp đang mở: ").append(publishedClassCount)
                    .append(" | Lịch học 14 ngày tới: ").append(upcomingScheduleCount)
                    .append(" | Khóa học Online: ").append(publishedCourseCount).append("\n");
            ctx.append("- Tổng học viên: ").append(userRepository.findByRoleCode("STUDENT").size()).append("\n");
        }

        if (canViewCmsFaq || canViewLeads) {
            ctx.append("\n[CHATBOT AI & CMS/FAQ]\n");
            ctx.append("- Phiên Chatbot: ").append(totalChatSessions)
                    .append(" | Tin nhắn: ").append(totalChatMessages)
                    .append(" | Lead từ Chatbot: ").append(chatbotLeadsCaptured)
                    .append(" | FAQ đang bật: ").append(activeFaqCount);
            if (canViewCmsFaq) {
                ctx.append(" | Bài viết Blog đã xuất bản: ").append(publishedBlogCount);
            }
            ctx.append("\n");
        }

        if (canViewAudit) {
            ctx.append("\n[NHẬT KÝ KIỂM TOÁN GẦN ĐÂY (CHỈ ADMIN)]\n");
            recentAuditLogs.stream().limit(5).forEach(a -> ctx.append("  + [")
                    .append(a.getActorRole()).append("] ").append(a.getAction())
                    .append(" trên ").append(a.getEntityType()).append(": ").append(a.getSummary()).append("\n"));
        }

        return new AdminSnapshot(role, canViewFinance, canViewLeads, canViewCatalogLms, canViewCmsFaq, canViewAudit,
                report, pendingOrders, recentNewLeads, publishedClassCount, upcomingScheduleCount,
                publishedCourseCount, publishedBlogCount, activeFaqCount, totalChatSessions,
                chatbotLeadsCaptured, totalChatMessages, recentAuditLogs, ctx.toString());
    }

    public static String formatVnd(BigDecimal amount) {
        if (amount == null) return "0đ";
        NumberFormat nf = NumberFormat.getInstance(new Locale("vi", "VN"));
        return nf.format(amount.longValue()) + "đ";
    }

    public static String formatFee(BigDecimal amount, Boolean contactForPrice) {
        if (Boolean.TRUE.equals(contactForPrice) || amount == null) {
            return "Liên hệ tư vấn";
        }
        return formatVnd(amount);
    }

    public static String formatDiscount(Promotion p) {
        if ("PERCENT".equalsIgnoreCase(p.getDiscountType())) {
            return p.getDiscountValue().stripTrailingZeros().toPlainString() + "%";
        }
        return formatVnd(p.getDiscountValue());
    }
}
