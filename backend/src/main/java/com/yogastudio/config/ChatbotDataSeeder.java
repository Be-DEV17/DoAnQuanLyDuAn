package com.yogastudio.config;

import com.yogastudio.modules.chatbot.ChatbotFaq;
import com.yogastudio.modules.chatbot.ChatbotFaqRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(7)
public class ChatbotDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(ChatbotDataSeeder.class);

    private final AppProperties appProperties;
    private final ChatbotFaqRepository faqRepository;

    public ChatbotDataSeeder(AppProperties appProperties, ChatbotFaqRepository faqRepository) {
        this.appProperties = appProperties;
        this.faqRepository = faqRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!appProperties.getSeed().isEnabled()) return;
        if (faqRepository.count() > 0) return;

        log.info("Seeding default Chatbot FAQ knowledge base for ZenflowYOGA...");

        save("COURSES", "Cách kích hoạt mã khóa học Online như thế nào?",
                "kich hoat,ma kich hoat,activation code,nhap ma",
                "Để kích hoạt mã khóa học Online:\n1. Đăng nhập tài khoản học viên.\n2. Vào mục **Học viên → Kích hoạt mã khóa học** (`student.html#activate`).\n3. Nhập mã kích hoạt được cấp và bấm xác nhận — khóa học sẽ mở khóa ngay lập tức!",
                "Mở trang Kích hoạt mã", "student.html#activate", 1);

        save("PAYMENT", "ZenflowYOGA hỗ trợ những hình thức thanh toán nào?",
                "thanh toan,chuyen khoan,vnpay,cong thanh toan,chung tu",
                "ZenflowYOGA hỗ trợ 2 hình thức thanh toán linh hoạt:\n- **Thanh toán Online trực tuyến**: xác nhận tự động và mở khóa học ngay tức thì.\n- **Chuyển khoản ngân hàng**: nộp chứng từ/ảnh biên lai tại trang Học viên để Kế toán đối soát và kích hoạt khóa học.",
                "Xem Khóa học Online", "courses.html", 2);

        save("CLASSES", "Người mới chưa từng tập Yoga nên chọn lớp nào?",
                "chua tung tap,bat dau,moi tap,nen chon lop nao",
                "Với người mới hoàn toàn, bạn nên bắt đầu với **Yoga Cơ bản (Hatha / Nền tảng)** để làm quen kỹ thuật hít thở và định tuyến an toàn, hoặc thử ngay **Khóa Yoga Miễn phí 7 ngày** trước khi đăng ký lớp chính thức.",
                "Xem các lớp trực tiếp", "classes.html", 3);

        save("POLICY", "Chính sách bảo lưu, đổi lịch hoặc hỗ trợ học viên ra sao?",
                "bao luu,doi lich,hoan tien,chinh sach,huy khoa",
                "ZenflowYOGA hỗ trợ học viên đổi khung giờ linh hoạt và giải quyết các yêu cầu hoàn/hủy theo quy định minh bạch của trung tâm. Bạn có thể liên hệ Hotline hoặc để lại thông tin ngay trong khung chat để Tư vấn viên hỗ trợ cụ thể cho đơn hàng của bạn.",
                "Liên hệ trung tâm", "about.html#contact", 4);

        save("GENERAL", "Cần chuẩn bị gì khi đi tập Yoga tại phòng tập?",
                "chuan bi,tham tap,quan ao,trang phuc,mang theo gi",
                "Trung tâm đã trang bị sẵn thảm tập tiêu chuẩn, gạch Yoga, dây tập và khu vực nước uống. Bạn chỉ cần mặc trang phục co giãn thoải mái, mang khăn cá nhân và đến trước giờ tập khoảng 10 phút nhé!",
                "Xem lịch tập tuần này", "classes.html", 5);

        save("COURSES", "Khóa học Yoga Online có giới hạn thời gian xem video không?",
                "thoi han,xem lai,tron doi,bao lau,video",
                "Tùy từng khóa học Online sẽ có quyền truy cập **Trọn đời (LIFETIME)** hoặc theo số ngày cố định hiển thị rõ trên thẻ thông tin khóa học. Hệ thống tự động lưu tiến độ từng bài học để bạn dễ dàng học tiếp trên mọi thiết bị.",
                "Khám phá Khóa Online", "courses.html", 6);

        save("GENERAL", "Trang Facebook chính thức của ZenflowYOGA là gì?",
                "facebook,fb,fanpage,trang facebook,link facebook,page",
                "Bạn có thể truy cập và nhắn tin trực tiếp qua Facebook chính thức tại: https://www.facebook.com/thanh.phuc.930603",
                "Mở Facebook chính thức ↗", "https://www.facebook.com/thanh.phuc.930603", 7);
    }

    private void save(String category, String question, String keywords, String answer,
                      String actionLabel, String actionUrl, int priority) {
        ChatbotFaq faq = new ChatbotFaq();
        faq.setCategory(category);
        faq.setQuestion(question);
        faq.setKeywords(keywords);
        faq.setAnswer(answer);
        faq.setActionLabel(actionLabel);
        faq.setActionUrl(actionUrl);
        faq.setPriority(priority);
        faq.setActive(true);
        faqRepository.save(faq);
    }
}
