package com.yogastudio.modules.omnichannel;

import com.yogastudio.common.BusinessException;
import com.yogastudio.modules.audit.AuditLogService;
import com.yogastudio.modules.chatbot.ChatbotFaq;
import com.yogastudio.modules.chatbot.ChatbotFaqRepository;
import com.yogastudio.security.AuthPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class SocialChannelLinkService {

    private final SocialChannelLinkRepository repository;
    private final ChatbotFaqRepository faqRepository;
    private final AuditLogService auditLogService;

    public SocialChannelLinkService(SocialChannelLinkRepository repository,
                                    ChatbotFaqRepository faqRepository,
                                    AuditLogService auditLogService) {
        this.repository = repository;
        this.faqRepository = faqRepository;
        this.auditLogService = auditLogService;
    }

    public record SocialLinksDto(
            String facebookUrl,
            String zaloUrl,
            String facebookLabel,
            String zaloLabel,
            LocalDateTime updatedAt
    ) {
        public static SocialLinksDto from(SocialChannelLink e) {
            return new SocialLinksDto(
                    e.getFacebookUrl() != null ? e.getFacebookUrl() : "",
                    e.getZaloUrl() != null ? e.getZaloUrl() : "",
                    e.getFacebookLabel() != null ? e.getFacebookLabel() : "Facebook ZenflowYOGA",
                    e.getZaloLabel() != null ? e.getZaloLabel() : "Zalo ZenflowYOGA",
                    e.getUpdatedAt()
            );
        }
    }

    public record UpdateSocialLinksRequest(
            String facebookUrl,
            String zaloUrl,
            String facebookLabel,
            String zaloLabel
    ) {}

    @Transactional
    public SocialLinksDto getLinks() {
        SocialChannelLink link = repository.findByConfigKey(SocialChannelLink.DEFAULT_KEY)
                .orElseGet(() -> repository.save(new SocialChannelLink()));
        return SocialLinksDto.from(link);
    }

    @Transactional
    public SocialLinksDto updateLinks(AuthPrincipal actor, UpdateSocialLinksRequest req) {
        String fb = normalizeUrl(req.facebookUrl(), "Facebook");
        String zalo = normalizeUrl(req.zaloUrl(), "Zalo");

        SocialChannelLink link = repository.findByConfigKey(SocialChannelLink.DEFAULT_KEY)
                .orElseGet(SocialChannelLink::new);
        link.setConfigKey(SocialChannelLink.DEFAULT_KEY);
        link.setFacebookUrl(fb);
        link.setZaloUrl(zalo);
        if (req.facebookLabel() != null && !req.facebookLabel().isBlank()) {
            link.setFacebookLabel(req.facebookLabel().trim());
        }
        if (req.zaloLabel() != null && !req.zaloLabel().isBlank()) {
            link.setZaloLabel(req.zaloLabel().trim());
        }
        link = repository.save(link);

        syncChannelFaq("facebook", "Trang Facebook chính thức của ZenflowYOGA là gì?",
                "facebook,fb,fanpage,trang facebook,link facebook,page",
                fb.isBlank()
                        ? "Hiện trung tâm đang cập nhật đường dẫn Facebook. Bạn vui lòng để lại SĐT để tư vấn viên liên hệ nhé!"
                        : "Bạn có thể truy cập và nhắn tin trực tiếp qua Facebook chính thức tại: " + fb,
                "Mở Facebook chính thức ↗", fb, 7);

        syncChannelFaq("zalo", "Liên hệ Zalo chính thức của ZenflowYOGA như thế nào?",
                "zalo,zalo oa,link zalo,nhan zalo,ket ban zalo",
                zalo.isBlank()
                        ? "Hiện trung tâm đang cập nhật đường dẫn Zalo. Bạn vui lòng liên hệ qua khung chat hoặc Hotline nhé!"
                        : "Bạn có thể kết nối và nhắn tin trực tiếp qua Zalo chính thức tại: " + zalo,
                "Mở Zalo liên hệ ↗", zalo, 8);

        if (actor != null) {
            auditLogService.record(actor, "UPDATE_SOCIAL_LINKS", "SOCIAL_CHANNEL_LINK", link.getId(),
                    "Cập nhật liên kết Facebook & Zalo liên hệ trực tiếp");
        }
        return SocialLinksDto.from(link);
    }

    private void syncChannelFaq(String marker, String defaultQuestion, String keywords,
                                String answer, String actionLabel, String url, int priority) {
        List<ChatbotFaq> all = faqRepository.findAllByOrderByPriorityAscIdAsc();
        ChatbotFaq target = all.stream()
                .filter(f -> (f.getKeywords() != null && f.getKeywords().toLowerCase(Locale.ROOT).contains(marker))
                        || (f.getQuestion() != null && f.getQuestion().toLowerCase(Locale.ROOT).contains(marker)))
                .findFirst()
                .orElseGet(ChatbotFaq::new);
        target.setCategory("GENERAL");
        if (target.getQuestion() == null || target.getQuestion().isBlank()) {
            target.setQuestion(defaultQuestion);
        }
        if (target.getKeywords() == null || target.getKeywords().isBlank()) {
            target.setKeywords(keywords);
        }
        target.setAnswer(answer);
        target.setActionLabel(url.isBlank() ? null : actionLabel);
        target.setActionUrl(url.isBlank() ? null : url);
        if (target.getPriority() == null) {
            target.setPriority(priority);
        }
        target.setActive(!url.isBlank());
        faqRepository.save(target);
    }

    private String normalizeUrl(String raw, String channelName) {
        if (raw == null || raw.isBlank()) return "";
        String trimmed = raw.trim();
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
            throw new BusinessException("Đường dẫn " + channelName + " phải bắt đầu bằng https:// hoặc http://");
        }
        return trimmed;
    }
}
