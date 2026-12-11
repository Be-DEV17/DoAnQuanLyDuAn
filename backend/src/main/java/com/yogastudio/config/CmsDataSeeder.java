package com.yogastudio.config;

import com.yogastudio.modules.cms.BlogPost;
import com.yogastudio.modules.cms.BlogPostRepository;
import com.yogastudio.modules.cms.SiteContent;
import com.yogastudio.modules.cms.SiteContentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
@Order(2)
public class CmsDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CmsDataSeeder.class);

    private final AppProperties appProperties;
    private final SiteContentRepository siteContentRepository;
    private final BlogPostRepository blogPostRepository;

    public CmsDataSeeder(AppProperties appProperties,
                         SiteContentRepository siteContentRepository,
                         BlogPostRepository blogPostRepository) {
        this.appProperties = appProperties;
        this.siteContentRepository = siteContentRepository;
        this.blogPostRepository = blogPostRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!appProperties.getSeed().isEnabled()) return;

        if (siteContentRepository.count() == 0) {
            log.info("Seeding CMS site contents (SRS 2.1, 2.7)...");
            createSite("home-hero", "HOME", "Yoga Daily — Khỏe Thân, An Tâm, Sống Trọn Vẹn",
                    "Trung tâm Yoga trực tiếp & Nền tảng học Yoga Online chuẩn bài bản.",
                    "Chào mừng bạn đến với Yoga Daily. Khám phá lớp học trực tiếp, lịch khai giảng và khóa học video học mọi lúc mọi nơi.",
                    "https://cdn.yogadaily.vn/banners/home-hero.jpg", null, "PUBLISHED", 1);
            createSite("about-brand", "ABOUT", "Giới thiệu Thương hiệu Yoga Daily",
                    "Hơn 10 năm đồng hành cùng sức khỏe cộng đồng Việt Nam.",
                    "Yoga Daily được sáng lập với sứ mệnh lan tỏa phương pháp tập luyện Yoga khoa học, an toàn cho mọi lứa tuổi.",
                    "https://cdn.yogadaily.vn/about/studio.jpg", null, "PUBLISHED", 2);
            createSite("vision-mission", "VISION_MISSION", "Tầm nhìn, Sứ mệnh & Giá trị Cốt lõi",
                    "Sức khỏe bền vững bắt đầu từ hơi thở mỗi ngày.",
                    "Tầm nhìn: Trở thành hệ sinh thái Yoga chuẩn mực hàng đầu. Giá trị: Tận tâm – Khoa học – Cộng đồng.",
                    null, null, "PUBLISHED", 3);
            createSite("service-corporate", "SERVICE", "Dịch vụ Yoga Doanh nghiệp & Workshop",
                    "Thiết kế chương trình chăm sóc sức khỏe nhân sự tại văn phòng.",
                    "Cung cấp HLV chuyên nghiệp đến trực tiếp doanh nghiệp, workshop giảm stress cổ vai gáy và Yoga Retreat.",
                    null, null, "PUBLISHED", 4);
            createSite("recruitment-hlv", "RECRUITMENT", "Tuyển dụng Huấn luyện viên Yoga & Tư vấn viên",
                    "Gia nhập đội ngũ Yoga Daily năng động, chuyên nghiệp.",
                    "Tuyển dụng HLV Yoga có chứng chỉ 200h trở lên và Tư vấn viên tuyển sinh làm việc tại TP.HCM.",
                    null, null, "PUBLISHED", 5);
            createSite("contact-info", "CONTACT_INFO", "Thông tin Liên hệ Chính thức",
                    "Hotline, địa chỉ cơ sở và email hỗ trợ học viên.",
                    "Địa chỉ: 123 Nguyễn Đình Chiểu, Quận 3, TP.HCM | Hotline: 1900 6868 | Email: support@yogadaily.vn | Giờ làm việc: 06:00 - 21:00 hằng ngày.",
                    null, "{\"hotline\":\"1900 6868\",\"email\":\"support@yogadaily.vn\",\"address\":\"123 Nguyễn Đình Chiểu, Quận 3, TP.HCM\"}",
                    "PUBLISHED", 6);
            createSite("draft-secret-promo", "HOME", "Trang Nháp Nội bộ (Chưa xuất bản)",
                    "Bản nháp kiểm tra quy tắc không lộ nội dung DRAFT.",
                    "Nội dung nháp này không bao giờ được hiển thị ở API công khai.",
                    null, null, "DRAFT", 99);
        }

        if (blogPostRepository.count() == 0) {
            log.info("Seeding Blog posts & public videos (SRS 2.6)...");
            createPost("5-tu-the-yoga-buoi-sang", "5 Tư thế Yoga Buổi sáng Đánh thức Năng lượng", "BLOG_YOGA",
                    "Chỉ cần 10 phút mỗi sáng để cơ thể dẻo dai và tinh thần tỉnh táo.",
                    "Hướng dẫn chi tiết 5 tư thế: Mèo-Bò, Chó Úp Mặt, Rắn Hổ Mang, Em Bé và Chiến Binh I...",
                    "https://cdn.yogadaily.vn/blog/morning.jpg", null, "HLV Nguyễn Minh Anh", "PUBLISHED");
            createPost("video-huong-dan-tho-bung", "Video Hướng dẫn Kỹ thuật Thở Bụng Chuẩn", "VIDEO_PUBLIC",
                    "Video công khai giúp người mới làm chủ hơi thở trong Yoga.",
                    "Hít sâu căng tròn bụng, thở ra nhẹ nhàng hóp bụng lại để kích hoạt hệ thần kinh thư giãn.",
                    "https://cdn.yogadaily.vn/blog/breathing.jpg", "https://youtube.com/watch?v=demo-breathing", "HLV Phạm Thu Hà", "PUBLISHED");
            createPost("bai-nhap-chua-xuat-ban", "Bài viết Nháp Chưa Công khai", "NEWS",
                    "Bản nháp nội bộ.", "Nội dung đang chờ biên tập viên duyệt xuất bản.",
                    null, null, "Biên tập Nội dung", "DRAFT");
        }
    }

    private void createSite(String key, String type, String title, String summary, String content,
                            String mediaUrl, String extra, String status, int order) {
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
        siteContentRepository.save(c);
    }

    private void createPost(String slug, String title, String cat, String summary, String content,
                            String thumb, String video, String author, String status) {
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
        blogPostRepository.save(p);
    }
}
