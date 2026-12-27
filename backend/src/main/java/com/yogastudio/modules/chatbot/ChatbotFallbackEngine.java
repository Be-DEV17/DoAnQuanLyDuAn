package com.yogastudio.modules.chatbot;

import com.yogastudio.modules.audit.AuditLog;
import com.yogastudio.modules.catalog.ClassSchedule;
import com.yogastudio.modules.catalog.Instructor;
import com.yogastudio.modules.catalog.Promotion;
import com.yogastudio.modules.catalog.YogaClass;
import com.yogastudio.modules.leads.Lead;
import com.yogastudio.modules.lms.CourseEnrollment;
import com.yogastudio.modules.lms.CourseOrder;
import com.yogastudio.modules.lms.OnlineCourse;
import com.yogastudio.security.AuthPrincipal;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Component
public class ChatbotFallbackEngine {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    public record EngineResult(
            String intent,
            String replyText,
            List<ChatbotDtos.RecommendedItem> recommendedItems,
            List<String> quickReplies,
            boolean showLeadCapture,
            boolean bypassExternalAi
    ) {}

    public boolean isAdminRestrictedQuery(String rawMessage) {
        String norm = normalize(rawMessage);
        return containsAny(norm,
                "tong doanh thu", "doanh thu he thong", "bao cao doanh thu", "doanh thu thang",
                "danh sach lead", "danh sach khach hang", "thong tin khach hang khac",
                "don hang cua nguoi khac", "audit log", "nhat ky he thong", "nhat ky kiem toan",
                "toan bo nguoi dung", "danh sach tai khoan", "du lieu quan tri", "doi soat ke toan");
    }

    public EngineResult buildCustomerReply(String rawMessage,
                                           AuthPrincipal actor,
                                           ChatbotKnowledgeContextService.CustomerSnapshot snap) {
        String norm = normalize(rawMessage);

        // 1. Strict Customer RBAC Guardrail: never expose internal admin data
        if (isAdminRestrictedQuery(rawMessage)) {
            return new EngineResult(
                    "ADMIN_RESTRICTED",
                    "Xin lỗi bạn, tôi đang hoạt động ở chế độ **Trợ lý Khách hàng ZenflowYOGA** nên không có quyền truy cập dữ liệu quản trị nội bộ (doanh thu, danh sách khách hàng, đơn hàng của người khác hay nhật ký hệ thống).\n\n" +
                            "Nếu bạn là quản trị viên, vui lòng đăng nhập trang Quản trị (`admin.html`) để sử dụng **Admin AI Copilot**. Với học viên, tôi luôn sẵn sàng hỗ trợ về lớp học, lịch tập, khóa Online và đơn hàng cá nhân của bạn!",
                    List.of(new ChatbotDtos.RecommendedItem("PAGE", null, "Khám phá Lớp học & Lịch tập", "Xem toàn bộ lớp trực tiếp đang mở", null, "classes.html")),
                    List.of("Xem lớp Yoga cơ bản", "Khóa học Online", "Mã ưu đãi hiện có", "Đơn hàng của tôi"),
                    false,
                    true
            );
        }

        // 2. Greeting
        if (matchesGreeting(norm)) {
            String greetingName = actor != null ? (" " + actor.getFullName()) : "";
            return new EngineResult(
                    "GREETING",
                    "Xin chào" + greetingName + "! Tôi là Trợ lý AI của **ZenflowYOGA** 🌿.\n" +
                            "Tôi có thể giúp bạn tra cứu trực tiếp **lớp học tại phòng tập, lịch khai giảng, khóa học Yoga Online, mã ưu đãi**, hoặc kết nối nhanh với tư vấn viên.\n\nBạn đang quan tâm đến nội dung nào hôm nay?",
                    List.of(),
                    List.of("Xem lớp Yoga trực tiếp", "Lịch học tuần này", "Khóa học Online", "Mã khuyến mãi", "Gặp tư vấn viên"),
                    false,
                    false
            );
        }

        // 3. Explicit Lead / Consultant handoff
        if (containsAny(norm, "tu van vien", "goi lai", "lien he tu van", "de lai sdt", "de lai so dien thoai",
                "dang ky tu van", "can tu van 1-1", "gap nhan vien", "ho tro truc tiep")) {
            return new EngineResult(
                    "LEAD_HANDOFF",
                    "Tuyệt vời! Bạn hãy điền nhanh họ tên cùng số điện thoại hoặc email ở biểu mẫu ngay bên dưới để **Tư vấn viên ZenflowYOGA** liên hệ hỗ trợ lộ trình phù hợp nhất cho bạn nhé.",
                    List.of(),
                    List.of("Xem lớp Yoga trực tiếp", "Khóa học Online", "Khóa miễn phí 7 ngày"),
                    true,
                    false
            );
        }

        // 4. Student personal status (my orders / my courses)
        if (containsAny(norm, "don hang cua toi", "khoa hoc cua toi", "tien do hoc", "da mua", "lich su mua", "trang thai don")) {
            if (actor == null) {
                return new EngineResult(
                        "STUDENT_STATUS",
                        "Để kiểm tra **khóa học đã sở hữu** hoặc **trạng thái đơn hàng cá nhân**, bạn vui lòng đăng nhập tài khoản học viên trước nhé.",
                        List.of(new ChatbotDtos.RecommendedItem("PAGE", null, "Đăng nhập tài khoản học viên", "Xem khóa học, tiến độ & đơn hàng cá nhân", null, "auth.html")),
                        List.of("Xem lớp Yoga trực tiếp", "Khóa học Online", "Mã khuyến mãi"),
                        false,
                        false
                );
            }
            StringBuilder sb = new StringBuilder();
            sb.append("Chào **").append(actor.getFullName()).append("**, đây là thông tin tài khoản của bạn:\n\n");
            sb.append("🎓 **Khóa học Online đang sở hữu (").append(snap.myEnrollments().size()).append("):**\n");
            if (snap.myEnrollments().isEmpty()) {
                sb.append("- Bạn chưa kích hoạt khóa học Online nào.\n");
            } else {
                snap.myEnrollments().stream().limit(4).forEach(e -> sb.append("- ")
                        .append(e.getCourse().getTitle()).append(" • Trạng thái: ")
                        .append(e.getStatus()).append(" • Tiến độ: ").append(e.getProgressPercent()).append("%\n"));
            }
            sb.append("\n🧾 **Đơn hàng gần đây (").append(snap.myOrders().size()).append("):**\n");
            if (snap.myOrders().isEmpty()) {
                sb.append("- Bạn chưa có đơn hàng nào.\n");
            } else {
                snap.myOrders().stream().limit(4).forEach(o -> sb.append("- Mã **")
                        .append(o.getOrderCode()).append("** — ").append(o.getCourseTitleSnapshot())
                        .append(" (").append(ChatbotKnowledgeContextService.formatVnd(o.getFinalAmount()))
                        .append(" • ").append(o.getStatus()).append(")\n"));
            }
            return new EngineResult(
                    "STUDENT_STATUS",
                    sb.toString().trim(),
                    List.of(new ChatbotDtos.RecommendedItem("PAGE", null, "Mở Không gian Học viên", "Học video, kích hoạt mã & theo dõi đơn hàng", null, "student.html")),
                    List.of("Khóa học Online khác", "Mã khuyến mãi", "Gặp tư vấn viên"),
                    false,
                    false
            );
        }

        // 5. Promotions / Vouchers
        if (containsAny(norm, "khuyen mai", "uu dai", "voucher", "ma giam gia", "giam gia", "promo")) {
            StringBuilder sb = new StringBuilder();
            if (snap.activePromotions().isEmpty()) {
                sb.append("Hiện tại hệ thống chưa có mã khuyến mãi công khai đang diễn ra. Bạn có thể để lại thông tin để nhận ưu đãi sớm nhất từ tư vấn viên nhé!");
            } else {
                sb.append("🎁 **Các mã ưu đãi đang áp dụng tại ZenflowYOGA:**\n");
                for (Promotion p : snap.activePromotions()) {
                    sb.append("- Mã **`").append(p.getCode()).append("`**: ").append(p.getTitle())
                            .append(" (Giảm **").append(ChatbotKnowledgeContextService.formatDiscount(p)).append("**")
                            .append(", áp dụng đến ").append(p.getValidUntil().format(DATE_FMT)).append(")\n");
                }
                sb.append("\nBạn có thể nhập trực tiếp mã ưu đãi ở bước đặt mua khóa học Online.");
            }
            return new EngineResult(
                    "PROMOTIONS",
                    sb.toString().trim(),
                    List.of(new ChatbotDtos.RecommendedItem("PAGE", null, "Khám phá Khóa học Online", "Áp mã ưu đãi ngay khi đăng ký khóa học", null, "courses.html")),
                    List.of("Khóa học Online", "Lớp học trực tiếp", "Gặp tư vấn viên"),
                    false,
                    false
            );
        }

        // 6. Free 7-day course
        if (containsAny(norm, "7 ngay", "mien phi", "hoc thu", "free")) {
            return new EngineResult(
                    "FREE_7_DAYS",
                    "🌿 **Khóa học Yoga nền tảng Miễn phí 7 ngày** gồm chuỗi 7 video hướng dẫn bài bản (15–20 phút/ngày) dành cho người mới bắt đầu và dân văn phòng.\n\n" +
                            "Bạn có thể đăng ký nhận miễn phí ngay tại banner Trang chủ (`index.html`) hoặc bấm nút **Đăng ký tư vấn / Học thử 7 ngày** ở góc màn hình!",
                    List.of(new ChatbotDtos.RecommendedItem("PAGE", null, "Đăng ký khóa 7 ngày miễn phí", "Nhận chuỗi 7 video Yoga nền tảng qua email", "Miễn phí", "index.html")),
                    List.of("Xem lớp Yoga trực tiếp", "Khóa học Online", "Gặp tư vấn viên"),
                    false,
                    false
            );
        }

        // 6b. High-confidence FAQ match (explicit keyword match from Admin-managed FAQ KB)
        Optional<ChatbotFaq> keywordFaq = findBestFaqMatch(snap.activeFaqs(), norm, true);
        if (keywordFaq.isPresent()) {
            return buildFaqResult(keywordFaq.get());
        }

        // 7. Schedules
        if (containsAny(norm, "lich hoc", "lich tap", "khai giang", "khung gio", "may gio", "tuan nay")) {
            StringBuilder sb = new StringBuilder();
            List<ChatbotDtos.RecommendedItem> items = new ArrayList<>();
            if (snap.upcomingSchedules().isEmpty()) {
                sb.append("Hiện chưa có lịch khai giảng công bố trong 14 ngày tới. Bạn có thể để lại thông tin để tư vấn viên xếp lớp theo khung giờ rảnh của bạn.");
            } else {
                sb.append("📅 **Lịch tập trực tiếp sắp diễn ra (14 ngày tới):**\n");
                snap.upcomingSchedules().stream().limit(5).forEach(s -> {
                    sb.append("- **").append(s.getYogaClass().getName()).append("** | ")
                            .append(s.getScheduleDate().format(DATE_FMT)).append(" (")
                            .append(s.getStartTime().format(TIME_FMT)).append("–").append(s.getEndTime().format(TIME_FMT))
                            .append(") | ").append(s.getLocation())
                            .append(" • Còn ").append(s.getAvailableSlots()).append(" chỗ\n");
                    items.add(new ChatbotDtos.RecommendedItem(
                            "SCHEDULE", s.getId(), s.getYogaClass().getName(),
                            s.getScheduleDate().format(DATE_FMT) + " • " + s.getStartTime().format(TIME_FMT) + " • " + s.getLocation(),
                            "Còn " + s.getAvailableSlots() + " chỗ",
                            "classes.html"
                    ));
                });
            }
            return new EngineResult(
                    "SCHEDULES",
                    sb.toString().trim(),
                    items.stream().limit(3).toList(),
                    List.of("Xem học phí lớp trực tiếp", "Đội ngũ Huấn luyện viên", "Gặp tư vấn viên"),
                    false,
                    false
            );
        }

        // 8. Online Courses
        if (containsAny(norm, "online", "khoa hoc", "video", "tu hoc", "hoc tai nha", "lms", "mua khoa")) {
            List<OnlineCourse> matched = matchCoursesByKeyword(snap.publishedCourses(), norm);
            List<OnlineCourse> toShow = matched.isEmpty() ? snap.publishedCourses() : matched;
            StringBuilder sb = new StringBuilder();
            List<ChatbotDtos.RecommendedItem> items = new ArrayList<>();
            if (toShow.isEmpty()) {
                sb.append("Hiện hệ thống đang cập nhật danh mục khóa học Online mới.");
            } else {
                sb.append("🎓 **Các khóa học Yoga Online nổi bật tại ZenflowYOGA:**\n");
                toShow.stream().limit(4).forEach(c -> {
                    String price = ChatbotKnowledgeContextService.formatFee(c.getEffectivePrice(), c.getContactForPrice());
                    sb.append("- **").append(c.getTitle()).append("** — ").append(price).append("\n");
                    items.add(new ChatbotDtos.RecommendedItem(
                            "COURSE", c.getId(), c.getTitle(),
                            c.getSummary() != null ? truncate(c.getSummary(), 70) : "Khóa học Online theo chương bài bản",
                            price,
                            "courses.html"
                    ));
                });
                sb.append("\nBạn có thể bấm trực tiếp vào thẻ khóa học bên dưới để xem chương trình chi tiết và đặt mua!");
            }
            return new EngineResult(
                    "COURSES",
                    sb.toString().trim(),
                    items.stream().limit(3).toList(),
                    List.of("Mã khuyến mãi", "Lớp học trực tiếp", "Cách kích hoạt mã khóa học", "Gặp tư vấn viên"),
                    false,
                    false
            );
        }

        // 9. Direct Yoga Classes
        if (containsAny(norm, "lop ", "lop hoc", "phong tap", "hoc phi", "co ban", "tri lieu", "vai gay",
                "cot song", "nang cao", "hatha", "vinyasa", "dao tao hlv", "nguoi moi")) {
            List<YogaClass> matched = matchClassesByKeyword(snap.publishedClasses(), norm);
            List<YogaClass> toShow = matched.isEmpty() ? snap.publishedClasses() : matched;
            StringBuilder sb = new StringBuilder();
            List<ChatbotDtos.RecommendedItem> items = new ArrayList<>();
            if (toShow.isEmpty()) {
                sb.append("Hiện chưa có lớp trực tiếp nào công bố.");
            } else {
                sb.append("🧘 **Các lớp Yoga trực tiếp phù hợp dành cho bạn:**\n");
                toShow.stream().limit(4).forEach(c -> {
                    String fee = ChatbotKnowledgeContextService.formatFee(c.getFee(), c.getContactForPrice());
                    sb.append("- **").append(c.getName()).append("** (Trình độ: ").append(c.getLevel())
                            .append(", ").append(c.getDurationMinutes()).append(" phút) — ").append(fee).append("\n");
                    items.add(new ChatbotDtos.RecommendedItem(
                            "CLASS", c.getId(), c.getName(),
                            c.getLevel() + " • " + c.getDurationMinutes() + " phút",
                            fee,
                            "classes.html"
                    ));
                });
                sb.append("\nBạn muốn xem lịch khai giảng gần nhất hay để lại SĐT để tư vấn viên xếp lớp phù hợp?");
            }
            return new EngineResult(
                    "CLASSES",
                    sb.toString().trim(),
                    items.stream().limit(3).toList(),
                    List.of("Lịch học tuần này", "Đội ngũ Huấn luyện viên", "Gặp tư vấn viên"),
                    false,
                    false
            );
        }

        // 10. Instructors
        if (containsAny(norm, "huan luyen vien", "hlv", "giang vien", "giao vien", "thay", "co day")) {
            StringBuilder sb = new StringBuilder("👩‍🏫 **Đội ngũ Huấn luyện viên tại ZenflowYOGA:**\n");
            List<ChatbotDtos.RecommendedItem> items = new ArrayList<>();
            snap.activeInstructors().stream().limit(4).forEach(i -> {
                sb.append("- **").append(i.getFullName()).append("** — ").append(i.getSpecialty())
                        .append(" (").append(i.getExperienceYears()).append(" năm kinh nghiệm)\n");
                items.add(new ChatbotDtos.RecommendedItem(
                        "INSTRUCTOR", i.getId(), i.getFullName(),
                        i.getSpecialty(), i.getExperienceYears() + " năm KN", "instructors.html"
                ));
            });
            return new EngineResult(
                    "INSTRUCTORS",
                    sb.toString().trim(),
                    items.stream().limit(3).toList(),
                    List.of("Xem lớp Yoga trực tiếp", "Lịch học tuần này", "Gặp tư vấn viên"),
                    false,
                    false
            );
        }

        // 10b. Official Facebook / Fanpage link (dynamically loaded from Admin social link settings)
        if (containsAny(norm, "facebook", "fanpage", "trang fb", "link fb", "page fb", "kenh facebook")
                || norm.equals("fb") || norm.startsWith("fb ") || norm.endsWith(" fb") || norm.contains(" fb ")) {
            String fbUrl = (snap.facebookUrl() != null && !snap.facebookUrl().isBlank())
                    ? snap.facebookUrl()
                    : "https://www.facebook.com/thanh.phuc.930603";
            return new EngineResult(
                    "SOCIAL_FACEBOOK",
                    "📘 Bạn có thể kết nối trực tiếp với **Facebook chính thức của ZenflowYOGA** tại đây:\n" +
                            "👉 " + fbUrl + "\n\n" +
                            "Nhấn vào liên kết hoặc thẻ bên dưới để mở trang Facebook và nhắn tin ngay với đội ngũ hỗ trợ nhé!",
                    List.of(new ChatbotDtos.RecommendedItem(
                            "SOCIAL", null,
                            "Mở Facebook chính thức ↗",
                            fbUrl,
                            "Facebook",
                            fbUrl
                    )),
                    List.of("Liên hệ qua Zalo", "Lịch học tuần này", "Gặp tư vấn viên"),
                    false,
                    false
            );
        }

        // 10c. Official Zalo / Zalo OA link (dynamically loaded from Admin social link settings)
        if (containsAny(norm, "zalo", "zalo oa", "link zalo", "nhan zalo", "ket ban zalo")) {
            String zUrl = snap.zaloUrl() != null ? snap.zaloUrl().trim() : "";
            if (!zUrl.isBlank()) {
                return new EngineResult(
                        "SOCIAL_ZALO",
                        "💬 Bạn có thể kết nối trực tiếp với **Zalo chính thức của ZenflowYOGA** tại đây:\n" +
                                "👉 " + zUrl + "\n\n" +
                                "Nhấn vào liên kết hoặc thẻ bên dưới để mở Zalo và trao đổi ngay với tư vấn viên nhé!",
                        List.of(new ChatbotDtos.RecommendedItem(
                                "SOCIAL", null,
                                "Mở Zalo liên hệ ↗",
                                zUrl,
                                "Zalo",
                                zUrl
                        )),
                        List.of("Liên hệ qua Facebook", "Lịch học tuần này", "Gặp tư vấn viên"),
                        false,
                        false
                );
            }
        }

        // 11. Contact / Address / Hours
        if (containsAny(norm, "dia chi", "o dau", "hotline", "so dien thoai", "gio mo cua", "lien he")) {
            String info = snap.contactInfo().map(c -> c.getContent())
                    .orElse("📍 128 Đường Hoa Sứ, Phú Nhuận, TP.HCM\n📞 Hotline: 028 3899 6868\n⏰ Mở cửa: 05:30 – 21:30 (Thứ 2 – Chủ nhật)");
            return new EngineResult(
                    "CONTACT",
                    "📍 **Thông tin liên hệ ZenflowYOGA:**\n" + info,
                    List.of(new ChatbotDtos.RecommendedItem("PAGE", null, "Trang Giới thiệu & Liên hệ", "Gửi biểu mẫu liên hệ hoặc xem bản đồ", null, "about.html#contact")),
                    List.of("Lịch học tuần này", "Xem lớp Yoga trực tiếp", "Gặp tư vấn viên"),
                    false,
                    false
            );
        }

        // 12. Match dynamic FAQ Knowledge Base from DB (broader question-token match)
        Optional<ChatbotFaq> matchedFaq = findBestFaqMatch(snap.activeFaqs(), norm, false);
        if (matchedFaq.isPresent()) {
            return buildFaqResult(matchedFaq.get());
        }

        // 13. General helpful fallback
        return new EngineResult(
                "GENERAL",
                "Cảm ơn bạn đã nhắn tin cho **ZenflowYOGA** 🌿! Hiện tại hệ thống đang có **" +
                        snap.publishedClasses().size() + " lớp trực tiếp**, **" +
                        snap.publishedCourses().size() + " khóa học Online** và **" +
                        snap.activePromotions().size() + " chương trình ưu đãi**.\n\n" +
                        "Bạn có thể chọn nhanh chủ đề bên dưới hoặc để lại thông tin để tư vấn viên hỗ trợ chi tiết cho bạn nhé!",
                List.of(),
                List.of("Xem lớp Yoga trực tiếp", "Lịch học tuần này", "Khóa học Online", "Mã khuyến mãi", "Gặp tư vấn viên"),
                true,
                false
        );
    }

    public EngineResult buildAdminReply(String rawMessage,
                                        AuthPrincipal actor,
                                        ChatbotKnowledgeContextService.AdminSnapshot snap) {
        String norm = normalize(rawMessage);
        String role = snap.role();

        // 1. Audit log query (ADMIN only)
        if (containsAny(norm, "audit", "nhat ky", "kiem toan", "log he thong")) {
            if (!snap.canViewAudit()) {
                return forbiddenRoleResult(role, "nhật ký kiểm toán (Audit Log)", "ADMIN");
            }
            StringBuilder sb = new StringBuilder("🛡️ **Nhật ký kiểm toán gần nhất (Audit Logs):**\n");
            if (snap.recentAuditLogs().isEmpty()) {
                sb.append("- Chưa có bản ghi kiểm toán nào.\n");
            } else {
                snap.recentAuditLogs().stream().limit(6).forEach(a -> sb.append("- **[")
                        .append(a.getActorRole()).append("]** `").append(a.getAction())
                        .append("` trên ").append(a.getEntityType()).append(" — ").append(a.getSummary()).append("\n"));
            }
            return new EngineResult(
                    "ADMIN_AUDIT",
                    sb.toString().trim(),
                    List.of(new ChatbotDtos.RecommendedItem("ADMIN_TAB", null, "Mở tab Tài khoản & Audit", "Xem toàn bộ nhật ký hệ thống", null, "admin.html")),
                    List.of("Tóm tắt doanh thu", "Đơn chờ đối soát", "Lead mới cần chăm sóc", "Thống kê Chatbot"),
                    false,
                    false
            );
        }

        // 2. Revenue & Finance query (ADMIN, ACCOUNTANT)
        if (containsAny(norm, "doanh thu", "tai chinh", "bao cao", "hoan tien", "don huy", "thu nhap")) {
            if (!snap.canViewFinance()) {
                return forbiddenRoleResult(role, "báo cáo doanh thu & tài chính", "ADMIN hoặc ACCOUNTANT");
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> fin = (Map<String, Object>) snap.reportSummary().getOrDefault("financialSummary", Map.of());
            @SuppressWarnings("unchecked")
            Map<String, Object> ord = (Map<String, Object>) snap.reportSummary().getOrDefault("ordersSummary", Map.of());
            BigDecimal confirmed = (BigDecimal) fin.getOrDefault("confirmedRevenue", BigDecimal.ZERO);
            BigDecimal cancelled = (BigDecimal) fin.getOrDefault("cancelledOrdersAmount", BigDecimal.ZERO);
            BigDecimal refunded = (BigDecimal) fin.getOrDefault("refundedOrdersAmount", BigDecimal.ZERO);

            String text = "📊 **Tóm tắt Doanh thu & Tài chính (chuẩn SRS 2.18):**\n" +
                    "- Doanh thu đã xác nhận (`PAID`/`COMPLETED`): **" + ChatbotKnowledgeContextService.formatVnd(confirmed) + "** (" + ord.getOrDefault("confirmedOrdersCount", 0) + " đơn)\n" +
                    "- Đơn hủy (tách riêng): **" + ord.getOrDefault("cancelledOrdersCount", 0) + " đơn** (" + ChatbotKnowledgeContextService.formatVnd(cancelled) + ")\n" +
                    "- Đơn hoàn tiền (tách riêng): **" + ord.getOrDefault("refundedOrdersCount", 0) + " đơn** (" + ChatbotKnowledgeContextService.formatVnd(refunded) + ")\n" +
                    "- Đơn chờ thanh toán / chờ đối soát: **" + snap.pendingOrders().size() + " đơn**";
            return new EngineResult(
                    "ADMIN_REVENUE",
                    text,
                    List.of(new ChatbotDtos.RecommendedItem("ADMIN_TAB", null, "Mở tab Báo cáo Tổng hợp", "Lọc theo kỳ và xuất CSV", null, "admin.html")),
                    List.of("Đơn hàng chờ kế toán duyệt", "Lead mới cần chăm sóc", "Thống kê Chatbot"),
                    false,
                    false
            );
        }

        // 3. Pending orders / accounting reconciliation (ADMIN, ACCOUNTANT)
        if (containsAny(norm, "cho duyet", "doi soat", "don hang", "chuyen khoan", "ke toan", "thanh toan")) {
            if (!snap.canViewFinance()) {
                return forbiddenRoleResult(role, "đối soát đơn hàng & chứng từ kế toán", "ADMIN hoặc ACCOUNTANT");
            }
            StringBuilder sb = new StringBuilder("💳 **Đơn hàng đang chờ thanh toán / chờ đối soát (" + snap.pendingOrders().size() + "):**\n");
            if (snap.pendingOrders().isEmpty()) {
                sb.append("- Tuyệt vời! Hiện không có đơn hàng nào tồn đọng chờ xử lý.\n");
            } else {
                snap.pendingOrders().stream().limit(6).forEach(o -> sb.append("- **")
                        .append(o.getOrderCode()).append("** — ").append(o.getCourseTitleSnapshot())
                        .append(" | ").append(ChatbotKnowledgeContextService.formatVnd(o.getFinalAmount()))
                        .append(" | `").append(o.getStatus()).append("`\n"));
            }
            return new EngineResult(
                    "ADMIN_PENDING_ORDERS",
                    sb.toString().trim(),
                    List.of(new ChatbotDtos.RecommendedItem("ADMIN_TAB", null, "Mở tab Đối soát Kế toán", "Duyệt chứng từ chuyển khoản & đơn hàng", null, "admin.html")),
                    List.of("Tóm tắt doanh thu", "Lead mới cần chăm sóc", "Thống kê Chatbot"),
                    false,
                    false
            );
        }

        // 4. Leads care (ADMIN, CONSULTANT)
        if (containsAny(norm, "lead", "tu van", "khach hang tiem nang", "cham soc")) {
            if (!snap.canViewLeads()) {
                return forbiddenRoleResult(role, "danh sách Lead & chăm sóc khách hàng", "ADMIN hoặc CONSULTANT");
            }
            StringBuilder sb = new StringBuilder("📞 **Tình hình Lead & Tư vấn:**\n");
            sb.append("- Tổng Lead: **").append(snap.reportSummary().getOrDefault("totalLeads", 0))
                    .append("** | Lead mới (`NEW`) cần gọi: **").append(snap.recentNewLeads().size()).append("**\n");
            snap.recentNewLeads().stream().limit(5).forEach(l -> sb.append("- **")
                    .append(l.getFullName()).append("** (").append(l.getLeadType())
                    .append(" • Nguồn: ").append(l.getSource()).append(") — ")
                    .append(l.getInterest()).append("\n"));
            return new EngineResult(
                    "ADMIN_LEADS",
                    sb.toString().trim(),
                    List.of(new ChatbotDtos.RecommendedItem("ADMIN_TAB", null, "Mở tab Chăm sóc Lead", "Cập nhật trạng thái & ghi chú liên hệ", null, "admin.html")),
                    List.of("Thống kê Chatbot", "Tóm tắt doanh thu", "Tổng quan vận hành"),
                    false,
                    false
            );
        }

        // 5. Chatbot & FAQ metrics (ADMIN, CONSULTANT, CONTENT_EDITOR, INSTRUCTOR)
        if (containsAny(norm, "chatbot", "faq", "hoi thoai", "tro ly", "tri thuc")) {
            if (!snap.canViewCmsFaq() && !snap.canViewLeads()) {
                return forbiddenRoleResult(role, "thống kê Chatbot & kho tri thức FAQ", "ADMIN, CONSULTANT hoặc CONTENT_EDITOR");
            }
            String text = "🤖 **Hoạt động Chatbot AI & Kho FAQ:**\n" +
                    "- Tổng phiên hội thoại: **" + snap.totalChatSessions() + "**\n" +
                    "- Tổng tin nhắn trao đổi: **" + snap.totalChatMessages() + "**\n" +
                    "- Lead chuyển đổi từ Chatbot: **" + snap.chatbotLeadsCaptured() + "**\n" +
                    "- Mục FAQ đang kích hoạt: **" + snap.activeFaqCount() + "**";
            return new EngineResult(
                    "ADMIN_CHATBOT_STATS",
                    text,
                    List.of(new ChatbotDtos.RecommendedItem("ADMIN_TAB", null, "Mở tab Chatbot AI & FAQ", "Xem lịch sử chat & cập nhật FAQ", null, "admin.html")),
                    List.of("Lead mới cần chăm sóc", "Tổng quan vận hành"),
                    false,
                    false
            );
        }

        // 6. Catalog & LMS (ADMIN, COURSE_MANAGER)
        if (containsAny(norm, "lop", "khoa hoc", "lich", "hoc vien", "lms", "ghi danh")) {
            if (!snap.canViewCatalogLms()) {
                return forbiddenRoleResult(role, "thống kê lớp học & khóa Online LMS", "ADMIN hoặc COURSE_MANAGER");
            }
            String text = "🎓 **Tổng quan Đào tạo & Khóa học:**\n" +
                    "- Lớp trực tiếp đang mở: **" + snap.publishedClassCount() + "**\n" +
                    "- Lịch học trong 14 ngày tới: **" + snap.upcomingScheduleCount() + "**\n" +
                    "- Khóa học Online đang phát hành: **" + snap.publishedCourseCount() + "**\n" +
                    "- Tổng học viên trên hệ thống: **" + snap.reportSummary().getOrDefault("totalStudents", 0) + "**";
            return new EngineResult(
                    "ADMIN_CATALOG_LMS",
                    text,
                    List.of(new ChatbotDtos.RecommendedItem("ADMIN_TAB", null, "Mở tab Khóa Online / Lớp trực tiếp", "Quản lý lớp học, lịch tập & bài giảng", null, "admin.html")),
                    List.of("Tóm tắt doanh thu", "Lead mới cần chăm sóc", "Thống kê Chatbot"),
                    false,
                    false
            );
        }

        // 7. Role-aware Operational Overview
        StringBuilder sb = new StringBuilder("🛡️ **Admin AI Copilot — Tổng quan nhanh cho vai trò `" + role + "`:**\n");
        List<String> quickReplies = new ArrayList<>();
        if (snap.canViewFinance()) {
            @SuppressWarnings("unchecked")
            Map<String, Object> fin = (Map<String, Object>) snap.reportSummary().getOrDefault("financialSummary", Map.of());
            BigDecimal confirmed = (BigDecimal) fin.getOrDefault("confirmedRevenue", BigDecimal.ZERO);
            sb.append("- 💳 Doanh thu xác nhận: **").append(ChatbotKnowledgeContextService.formatVnd(confirmed))
                    .append("** | Đơn chờ xử lý: **").append(snap.pendingOrders().size()).append("**\n");
            quickReplies.add("Tóm tắt doanh thu");
            quickReplies.add("Đơn hàng chờ kế toán duyệt");
        }
        if (snap.canViewLeads()) {
            sb.append("- 📞 Lead mới (`NEW`) cần chăm sóc: **").append(snap.recentNewLeads().size()).append("**\n");
            quickReplies.add("Lead mới cần chăm sóc");
        }
        if (snap.canViewCatalogLms()) {
            sb.append("- 🎓 Lớp trực tiếp: **").append(snap.publishedClassCount())
                    .append("** | Khóa Online: **").append(snap.publishedCourseCount()).append("**\n");
            quickReplies.add("Thống kê lớp & khóa học");
        }
        if (snap.canViewCmsFaq()) {
            sb.append("- 🤖 Phiên Chatbot: **").append(snap.totalChatSessions())
                    .append("** | FAQ đang bật: **").append(snap.activeFaqCount())
                    .append("** | Blog đã xuất bản: **").append(snap.publishedBlogCount()).append("**\n");
            quickReplies.add("Thống kê Chatbot & FAQ");
        }
        if (snap.canViewAudit()) {
            quickReplies.add("Xem Audit Log gần nhất");
        }
        sb.append("\nBạn muốn tôi đi sâu vào mảng nào?");

        return new EngineResult(
                "ADMIN_OVERVIEW",
                sb.toString().trim(),
                List.of(),
                quickReplies.stream().limit(4).toList(),
                false,
                false
        );
    }

    private EngineResult forbiddenRoleResult(String currentRole, String resourceLabel, String allowedRoles) {
        return new EngineResult(
                "ROLE_RESTRICTED",
                "🔒 Tài khoản của bạn hiện có vai trò **`" + currentRole + "`** nên không có quyền truy cập **" +
                        resourceLabel + "** (chỉ cấp cho **" + allowedRoles + "**).\n\n" +
                        "Hãy hỏi tôi các số liệu thuộc phân hệ quản trị được phân quyền cho bạn nhé!",
                List.of(),
                List.of("Tổng quan vận hành của tôi"),
                false,
                true
        );
    }

    private EngineResult buildFaqResult(ChatbotFaq faq) {
        List<ChatbotDtos.RecommendedItem> items = new ArrayList<>();
        if (faq.getActionUrl() != null && !faq.getActionUrl().isBlank()) {
            items.add(new ChatbotDtos.RecommendedItem(
                    "PAGE", faq.getId(),
                    faq.getActionLabel() != null && !faq.getActionLabel().isBlank() ? faq.getActionLabel() : faq.getQuestion(),
                    "Hướng dẫn từ ZenflowYOGA",
                    null,
                    faq.getActionUrl()
            ));
        }
        return new EngineResult(
                "FAQ",
                faq.getAnswer(),
                items,
                List.of("Xem lớp Yoga trực tiếp", "Khóa học Online", "Mã khuyến mãi", "Gặp tư vấn viên"),
                false,
                false
        );
    }

    private Optional<ChatbotFaq> findBestFaqMatch(List<ChatbotFaq> faqs, String normQuery, boolean requireExplicitKeyword) {
        ChatbotFaq best = null;
        int bestScore = 0;
        for (ChatbotFaq faq : faqs) {
            int keywordHits = 0;
            int score = 0;
            if (faq.getKeywords() != null && !faq.getKeywords().isBlank()) {
                for (String kw : faq.getKeywords().split(",")) {
                    String nk = normalize(kw);
                    if (nk.length() >= 2 && normQuery.contains(nk)) {
                        keywordHits++;
                        score += 4;
                    }
                }
            }
            if (requireExplicitKeyword && keywordHits == 0) {
                continue;
            }
            String normQ = normalize(faq.getQuestion());
            for (String token : normQ.split("\\s+")) {
                if (token.length() >= 4 && normQuery.contains(token)) {
                    score += 1;
                }
            }
            int threshold = requireExplicitKeyword ? 4 : 3;
            if (score > bestScore && score >= threshold) {
                bestScore = score;
                best = faq;
            }
        }
        return Optional.ofNullable(best);
    }

    private List<YogaClass> matchClassesByKeyword(List<YogaClass> classes, String norm) {
        List<YogaClass> matched = new ArrayList<>();
        for (YogaClass c : classes) {
            String hay = normalize(c.getName() + " " + c.getCategory() + " " + c.getLevel() + " " + c.getTargetAudience());
            if ((norm.contains("co ban") || norm.contains("nguoi moi")) && hay.contains("co ban")) {
                matched.add(c);
            } else if ((norm.contains("tri lieu") || norm.contains("vai gay") || norm.contains("cot song")) && hay.contains("tri lieu")) {
                matched.add(c);
            } else if (norm.contains("hlv") && hay.contains("hlv")) {
                matched.add(c);
            } else if (norm.contains("nang cao") && hay.contains("nang cao")) {
                matched.add(c);
            }
        }
        return matched;
    }

    private List<OnlineCourse> matchCoursesByKeyword(List<OnlineCourse> courses, String norm) {
        List<OnlineCourse> matched = new ArrayList<>();
        for (OnlineCourse c : courses) {
            String hay = normalize(c.getTitle() + " " + c.getCategory() + " " + c.getSummary());
            if ((norm.contains("co ban") || norm.contains("nguoi moi")) && hay.contains("co ban")) {
                matched.add(c);
            } else if ((norm.contains("tri lieu") || norm.contains("vai gay") || norm.contains("phuc hoi")) && (hay.contains("tri lieu") || hay.contains("phuc hoi"))) {
                matched.add(c);
            } else if (norm.contains("giam can") && hay.contains("giam can")) {
                matched.add(c);
            }
        }
        return matched;
    }

    private boolean matchesGreeting(String norm) {
        return norm.equals("hi") || norm.equals("hello") || norm.equals("alo")
                || norm.startsWith("xin chao") || norm.startsWith("chao ")
                || norm.equals("chao") || norm.startsWith("hey");
    }

    private boolean containsAny(String text, String... keywords) {
        for (String kw : keywords) {
            if (text.contains(kw)) return true;
        }
        return false;
    }

    private String truncate(String s, int max) {
        if (s == null || s.length() <= max) return s;
        return s.substring(0, max - 1) + "…";
    }

    public static String normalize(String input) {
        if (input == null) return "";
        String lower = input.trim().toLowerCase(Locale.ROOT).replace('đ', 'd');
        String decomposed = Normalizer.normalize(lower, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .replaceAll("\\s+", " ");
    }
}
