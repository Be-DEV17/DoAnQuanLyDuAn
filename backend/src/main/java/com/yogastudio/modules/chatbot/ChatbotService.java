package com.yogastudio.modules.chatbot;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yogastudio.common.BusinessException;
import com.yogastudio.common.ResourceNotFoundException;
import com.yogastudio.config.AppProperties;
import com.yogastudio.modules.audit.AuditLogService;
import com.yogastudio.modules.leads.Lead;
import com.yogastudio.modules.leads.LeadDtos;
import com.yogastudio.modules.leads.LeadService;
import com.yogastudio.security.AuthPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

@Service
public class ChatbotService {

    private static final Set<String> BACKOFFICE_ROLES = Set.of(
            "ADMIN", "ACCOUNTANT", "COURSE_MANAGER", "CONSULTANT", "CONTENT_EDITOR", "INSTRUCTOR"
    );

    private static final Pattern EMAIL_PATTERN = Pattern.compile("(?i)[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}");
    private static final Pattern PHONE_PATTERN = Pattern.compile("(?<!\\d)(?:\\+84|0)[35789]\\d{8}(?!\\d)");
    private static final Pattern ID_CARD_PATTERN = Pattern.compile("(?<!\\d)\\d{9,12}(?!\\d)");

    private static final List<String> HANDOFF_KEYWORDS = List.of(
            "chấn thương", "chan thuong", "thoát vị", "thoat vi", "phẫu thuật", "phau thuat",
            "bệnh lý", "benh ly", "đau cấp", "dau cap", "gãy xương", "gay xuong",
            "khiếu nại", "khieu nai", "phàn nàn", "phan nan", "hoàn tiền", "hoan tien",
            "gặp nhân viên", "gap nhan vien", "nhân viên hỗ trợ", "nhan vien ho tro",
            "gặp tư vấn viên", "gap tu van vien", "gặp lễ tân", "gap le tan", "nói chuyện với người"
    );

    public record ExternalMessageOutcome(
            ChatSession session,
            ChatMessage botMessage,
            boolean handoffRequested
    ) {}

    private final ChatSessionRepository sessionRepository;
    private final ChatMessageRepository messageRepository;
    private final ChatbotFaqRepository faqRepository;
    private final ChatbotKnowledgeContextService contextService;
    private final ChatbotFallbackEngine fallbackEngine;
    private final GeminiChatClient geminiChatClient;
    private final LeadService leadService;
    private final AuditLogService auditLogService;
    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;

    private final Map<String, Deque<Long>> rateLimitBuckets = new ConcurrentHashMap<>();

    public ChatbotService(ChatSessionRepository sessionRepository,
                          ChatMessageRepository messageRepository,
                          ChatbotFaqRepository faqRepository,
                          ChatbotKnowledgeContextService contextService,
                          ChatbotFallbackEngine fallbackEngine,
                          GeminiChatClient geminiChatClient,
                          LeadService leadService,
                          AuditLogService auditLogService,
                          AppProperties appProperties,
                          ObjectMapper objectMapper) {
        this.sessionRepository = sessionRepository;
        this.messageRepository = messageRepository;
        this.faqRepository = faqRepository;
        this.contextService = contextService;
        this.fallbackEngine = fallbackEngine;
        this.geminiChatClient = geminiChatClient;
        this.leadService = leadService;
        this.auditLogService = auditLogService;
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
    }

    public ChatbotDtos.SuggestionsResponse getCustomerSuggestions(AuthPrincipal actor) {
        String role = actor != null ? actor.getRole() : "GUEST";
        String welcome = actor != null
                ? "Xin chào " + actor.getFullName() + "! Tôi là Trợ lý ZenflowYOGA 🌿. Bạn cần tra cứu lớp học, khóa Online hay đơn hàng của mình?"
                : "Xin chào! Tôi là Trợ lý AI ZenflowYOGA 🌿. Tôi có thể giúp gì cho hành trình tập luyện của bạn hôm nay?";
        List<String> quick = actor != null
                ? List.of("Xem lớp Yoga trực tiếp", "Lịch học tuần này", "Khóa học Online", "Đơn hàng của tôi", "Mã khuyến mãi", "Gặp tư vấn viên")
                : List.of("Xem lớp Yoga trực tiếp", "Lịch học tuần này", "Khóa học Online", "Khóa miễn phí 7 ngày", "Mã khuyến mãi", "Gặp tư vấn viên");
        return new ChatbotDtos.SuggestionsResponse(
                ChatSession.MODE_CUSTOMER,
                role,
                welcome,
                quick,
                geminiChatClient.isConfigured()
        );
    }

    public ChatbotDtos.SuggestionsResponse getAdminSuggestions(AuthPrincipal actor) {
        requireBackofficeActor(actor);
        String role = actor.getRole().toUpperCase();
        List<String> quick = new ArrayList<>();
        if ("ADMIN".equals(role) || "ACCOUNTANT".equals(role)) {
            quick.add("Tóm tắt doanh thu hôm nay");
            quick.add("Đơn hàng chờ kế toán duyệt");
        }
        if ("ADMIN".equals(role) || "CONSULTANT".equals(role)) {
            quick.add("Lead mới cần chăm sóc");
        }
        if ("ADMIN".equals(role) || "COURSE_MANAGER".equals(role)) {
            quick.add("Thống kê lớp & khóa học");
        }
        if ("ADMIN".equals(role) || "CONTENT_EDITOR".equals(role) || "INSTRUCTOR".equals(role) || "CONSULTANT".equals(role)) {
            quick.add("Thống kê Chatbot & FAQ");
        }
        if ("ADMIN".equals(role)) {
            quick.add("Xem Audit Log gần nhất");
        }
        if (quick.isEmpty()) {
            quick.add("Tổng quan vận hành");
        }
        String welcome = "Xin chào " + actor.getFullName() + " (" + role + ") 🛡️. Tôi là **Admin AI Copilot** — sẵn sàng tổng hợp số liệu vận hành trong phạm vi quyền của bạn.";
        return new ChatbotDtos.SuggestionsResponse(
                ChatSession.MODE_ADMIN,
                role,
                welcome,
                quick.stream().limit(5).toList(),
                geminiChatClient.isConfigured()
        );
    }

    @Transactional
    public ChatbotDtos.ChatReplyResponse sendCustomerMessage(AuthPrincipal actor,
                                                             ChatbotDtos.SendMessageRequest req,
                                                             String clientKey) {
        ensureEnabled();
        enforceRateLimit("CUST:" + (actor != null ? "U" + actor.getId() : clientKey));

        ChatSession session = resolveOrCreateSession(req.sessionToken(), ChatSession.MODE_CUSTOMER, actor);
        List<ChatMessage> history = messageRepository.findBySessionIdOrderByCreatedAtAscIdAsc(session.getId());

        saveUserMessage(session, req.message().trim());

        long startNs = System.nanoTime();
        ChatbotKnowledgeContextService.CustomerSnapshot snapshot = contextService.loadCustomerSnapshot(actor);
        ChatbotFallbackEngine.EngineResult fallback = fallbackEngine.buildCustomerReply(req.message(), actor, snapshot);

        String finalReply = fallback.replyText();
        String responseSource = "DB_KNOWLEDGE_ENGINE";

        if (!fallback.bypassExternalAi() && geminiChatClient.isConfigured()) {
            String systemInstruction = buildCustomerSystemInstruction(snapshot.promptContext());
            String conversationPrompt = buildConversationPrompt(history, maskSensitiveData(req.message()), req.currentPage());
            Optional<String> aiReply = geminiChatClient.generateReply(systemInstruction, conversationPrompt);
            if (aiReply.isPresent()) {
                finalReply = aiReply.get();
                responseSource = "GEMINI_AI";
            }
        }

        boolean handoff = detectHandoffNeed(req.message());
        if (handoff) {
            session.setHandoffRequested(true);
            if (!"LEAD_CAPTURED".equalsIgnoreCase(session.getStatus())) {
                session.setStatus("HANDOFF_REQUESTED");
            }
            sessionRepository.save(session);
        }

        int latencyMs = (int) Math.max(1, (System.nanoTime() - startNs) / 1_000_000L);
        ChatMessage botMsg = saveBotMessage(session, finalReply, fallback.intent(), responseSource, fallback.recommendedItems(), latencyMs);

        return new ChatbotDtos.ChatReplyResponse(
                session.getSessionToken(),
                session.getAssistantMode(),
                actor != null ? actor.getRole() : "GUEST",
                toMessageDto(botMsg),
                fallback.quickReplies(),
                fallback.showLeadCapture() || handoff,
                session.getStatus()
        );
    }

    @Transactional
    public ChatbotDtos.ChatReplyResponse sendAdminMessage(AuthPrincipal actor,
                                                          ChatbotDtos.SendMessageRequest req) {
        ensureEnabled();
        requireBackofficeActor(actor);
        enforceRateLimit("ADM:U" + actor.getId());

        ChatSession session = resolveOrCreateSession(req.sessionToken(), ChatSession.MODE_ADMIN, actor);
        List<ChatMessage> history = messageRepository.findBySessionIdOrderByCreatedAtAscIdAsc(session.getId());

        saveUserMessage(session, req.message().trim());

        long startNs = System.nanoTime();
        ChatbotKnowledgeContextService.AdminSnapshot snapshot = contextService.loadAdminSnapshot(actor);
        ChatbotFallbackEngine.EngineResult fallback = fallbackEngine.buildAdminReply(req.message(), actor, snapshot);

        String finalReply = fallback.replyText();
        String responseSource = "DB_KNOWLEDGE_ENGINE";

        if (!fallback.bypassExternalAi() && geminiChatClient.isConfigured()) {
            String systemInstruction = buildAdminSystemInstruction(actor.getRole(), snapshot.promptContext());
            String conversationPrompt = buildConversationPrompt(history, req.message(), "admin.html");
            Optional<String> aiReply = geminiChatClient.generateReply(systemInstruction, conversationPrompt);
            if (aiReply.isPresent()) {
                finalReply = aiReply.get();
                responseSource = "GEMINI_AI";
            }
        }

        int latencyMs = (int) Math.max(1, (System.nanoTime() - startNs) / 1_000_000L);
        ChatMessage botMsg = saveBotMessage(session, finalReply, fallback.intent(), responseSource, fallback.recommendedItems(), latencyMs);

        return new ChatbotDtos.ChatReplyResponse(
                session.getSessionToken(),
                session.getAssistantMode(),
                actor.getRole(),
                toMessageDto(botMsg),
                fallback.quickReplies(),
                false,
                session.getStatus()
        );
    }

    @Transactional(readOnly = true)
    public ChatbotDtos.SessionDetailDto getCustomerSession(String sessionToken, AuthPrincipal actor) {
        ChatSession session = sessionRepository.findBySessionToken(sessionToken)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiên hội thoại"));

        // Never expose ADMIN Copilot sessions via the public customer endpoint
        if (ChatSession.MODE_ADMIN.equalsIgnoreCase(session.getAssistantMode())) {
            throw new BusinessException("Phiên hội thoại quản trị không thể truy cập từ kênh khách hàng", HttpStatus.FORBIDDEN);
        }
        // Protect authenticated user's session from IDOR (Admin inspects other users' chats via /api/admin/chatbot/sessions/{id})
        if (session.getUserId() != null) {
            boolean isOwner = actor != null && Objects.equals(actor.getId(), session.getUserId());
            if (!isOwner) {
                throw new BusinessException("Bạn không có quyền xem phiên hội thoại của tài khoản khác", HttpStatus.FORBIDDEN);
            }
        }
        return toSessionDetail(session);
    }

    @Transactional(readOnly = true)
    public ChatbotDtos.SessionDetailDto getAdminAssistantSession(String sessionToken, AuthPrincipal actor) {
        requireBackofficeActor(actor);
        ChatSession session = sessionRepository.findBySessionToken(sessionToken)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiên hội thoại quản trị"));
        if (!ChatSession.MODE_ADMIN.equalsIgnoreCase(session.getAssistantMode())) {
            throw new BusinessException("Phiên này không phải phiên Admin AI Copilot", HttpStatus.FORBIDDEN);
        }
        boolean isOwner = Objects.equals(actor.getId(), session.getUserId());
        boolean isAdmin = "ADMIN".equalsIgnoreCase(actor.getRole());
        if (!isOwner && !isAdmin) {
            throw new BusinessException("Bạn không có quyền truy cập phiên Admin AI của nhân sự khác", HttpStatus.FORBIDDEN);
        }
        return toSessionDetail(session);
    }

    @Transactional
    public ChatbotDtos.CaptureLeadResponse captureLeadFromChat(AuthPrincipal actor,
                                                               ChatbotDtos.CaptureLeadRequest req) {
        ChatSession session = resolveOrCreateSession(req.sessionToken(), ChatSession.MODE_CUSTOMER, actor);
        String interest = (req.interest() != null && !req.interest().isBlank())
                ? req.interest().trim()
                : "Tư vấn lớp học / khóa học từ Chatbot AI";

        Lead lead = leadService.submitConsultation(new LeadDtos.ConsultationRequest(
                req.fullName(),
                req.email(),
                req.phone(),
                interest,
                req.message(),
                "CHATBOT",
                true
        ));

        session.setLeadId(lead.getId());
        session.setStatus("LEAD_CAPTURED");
        session.setVisitorName(lead.getFullName());
        session.setVisitorContact(lead.getPhone() != null ? lead.getPhone() : lead.getEmail());
        sessionRepository.save(session);

        String confirmation = "✅ Cảm ơn **" + lead.getFullName() + "**! Yêu cầu tư vấn của bạn đã được chuyển tới đội ngũ Tư vấn viên ZenflowYOGA (Mã Lead #" + lead.getId() + "). Chúng tôi sẽ liên hệ trong thời gian sớm nhất!";
        saveBotMessage(session, confirmation, "LEAD_CAPTURED", "SYSTEM", List.of(), 1);

        return new ChatbotDtos.CaptureLeadResponse(
                lead.getId(),
                session.getSessionToken(),
                session.getStatus(),
                "Đã ghi nhận thông tin tư vấn thành công"
        );
    }

    @Transactional
    public ExternalMessageOutcome processExternalChannelMessage(String channel,
                                                                String externalUserId,
                                                                String visitorName,
                                                                String messageText) {
        ensureEnabled();
        String normChannel = (channel != null && !channel.isBlank())
                ? channel.trim().toUpperCase(Locale.ROOT)
                : ChatSession.CHANNEL_MESSENGER;
        String extId = externalUserId != null ? externalUserId.trim() : "unknown";
        String text = messageText != null ? messageText.trim() : "";
        if (text.isBlank()) {
            throw new BusinessException("Nội dung tin nhắn không được để trống");
        }

        ChatSession session = sessionRepository
                .findFirstByChannelIgnoreCaseAndExternalUserIdOrderByLastMessageAtDesc(normChannel, extId)
                .filter(s -> !"CLOSED".equalsIgnoreCase(s.getStatus()))
                .orElseGet(() -> {
                    ChatSession created = new ChatSession();
                    created.setSessionToken(UUID.randomUUID().toString());
                    created.setAssistantMode(ChatSession.MODE_CUSTOMER);
                    created.setChannel(normChannel);
                    created.setExternalUserId(extId);
                    created.setActorRole("GUEST");
                    created.setVisitorName(visitorName != null && !visitorName.isBlank()
                            ? visitorName.trim()
                            : (ChatSession.CHANNEL_ZALO_OA.equals(normChannel) ? "Khách Zalo OA" : "Khách Messenger"));
                    created.setVisitorContact(extId);
                    created.setStatus("OPEN");
                    return sessionRepository.save(created);
                });

        if (visitorName != null && !visitorName.isBlank()
                && (session.getVisitorName() == null || session.getVisitorName().startsWith("Khách "))) {
            session.setVisitorName(visitorName.trim());
            sessionRepository.save(session);
        }

        List<ChatMessage> history = messageRepository.findBySessionIdOrderByCreatedAtAscIdAsc(session.getId());
        saveUserMessage(session, text);

        long startNs = System.nanoTime();
        boolean handoff = detectHandoffNeed(text);
        String finalReply;
        String responseSource = "DB_KNOWLEDGE_ENGINE";
        String intent;
        List<ChatbotDtos.RecommendedItem> items = List.of();

        if (handoff) {
            session.setHandoffRequested(true);
            session.setStatus("HANDOFF_REQUESTED");
            sessionRepository.save(session);
            intent = "STAFF_HANDOFF";
            responseSource = "SYSTEM";
            finalReply = "Cảm ơn bạn đã chia sẻ với ZenflowYOGA. Với yêu cầu cần tư vấn chuyên sâu hoặc hỗ trợ trực tiếp này, hệ thống đã chuyển hội thoại sang nhân viên phụ trách. Tư vấn viên sẽ phản hồi bạn ngay trong giây lát; bạn có thể để lại SĐT và khung giờ thuận tiện nhé!";
        } else {
            ChatbotKnowledgeContextService.CustomerSnapshot snapshot = contextService.loadCustomerSnapshot(null);
            ChatbotFallbackEngine.EngineResult fallback = fallbackEngine.buildCustomerReply(text, null, snapshot);
            finalReply = fallback.replyText();
            intent = fallback.intent();
            items = fallback.recommendedItems();

            if (!fallback.bypassExternalAi() && geminiChatClient.isConfigured()) {
                String systemInstruction = buildCustomerSystemInstruction(snapshot.promptContext());
                String conversationPrompt = buildConversationPrompt(history, maskSensitiveData(text), normChannel);
                Optional<String> aiReply = geminiChatClient.generateReply(systemInstruction, conversationPrompt);
                if (aiReply.isPresent()) {
                    finalReply = aiReply.get();
                    responseSource = "GEMINI_AI";
                }
            }
        }

        int latencyMs = (int) Math.max(1, (System.nanoTime() - startNs) / 1_000_000L);
        ChatMessage botMsg = saveBotMessage(session, finalReply, intent, responseSource, items, latencyMs);
        return new ExternalMessageOutcome(session, botMsg, handoff);
    }

    @Transactional
    public ChatbotDtos.ChatMessageDto replyAsStaff(AuthPrincipal actor, Long sessionId, String replyText) {
        requireBackofficeActor(actor);
        ChatSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiên hội thoại"));
        String clean = replyText != null ? replyText.trim() : "";
        if (clean.isBlank()) {
            throw new BusinessException("Nội dung phản hồi không được để trống");
        }
        session.setAssignedStaffId(actor.getId());
        if ("HANDOFF_REQUESTED".equalsIgnoreCase(session.getStatus())) {
            session.setStatus("STAFF_HANDLING");
        }
        session.setHandoffRequested(false);
        sessionRepository.save(session);

        ChatMessage msg = new ChatMessage();
        msg.setSessionId(session.getId());
        msg.setSender("STAFF");
        msg.setContent("[" + actor.getFullName() + "] " + clean);
        msg.setIntent("STAFF_REPLY");
        msg.setResponseSource("STAFF");
        msg.setLatencyMs(1);
        msg = messageRepository.save(msg);

        session.setMessageCount((session.getMessageCount() == null ? 0 : session.getMessageCount()) + 1);
        session.setLastMessageAt(LocalDateTime.now());
        sessionRepository.save(session);

        auditLogService.record(actor, "CHATBOT_STAFF_REPLY", "CHAT_SESSION", session.getId(),
                "Nhân viên phản hồi hội thoại kênh " + session.getChannel());
        return toMessageDto(msg);
    }

    @Transactional
    public ChatbotDtos.SessionSummaryDto updateHandoff(AuthPrincipal actor, Long sessionId, Boolean assignToMe, String newStatus) {
        requireBackofficeActor(actor);
        ChatSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiên hội thoại"));
        if (Boolean.TRUE.equals(assignToMe)) {
            session.setAssignedStaffId(actor.getId());
            session.setHandoffRequested(false);
            if (newStatus == null || newStatus.isBlank()) {
                session.setStatus("STAFF_HANDLING");
            }
        }
        if (newStatus != null && !newStatus.isBlank()) {
            String st = newStatus.trim().toUpperCase(Locale.ROOT);
            session.setStatus(st);
            if ("CLOSED".equals(st) || "RESOLVED".equals(st) || "OPEN".equals(st)) {
                session.setHandoffRequested(false);
            }
        }
        session = sessionRepository.save(session);
        auditLogService.record(actor, "UPDATE_CHAT_HANDOFF", "CHAT_SESSION", session.getId(),
                "Cập nhật trạng thái hội thoại #" + session.getId() + " -> " + session.getStatus());
        return toSessionSummary(session);
    }

    public String maskSensitiveData(String text) {
        if (text == null || text.isBlank()) return "";
        String masked = EMAIL_PATTERN.matcher(text).replaceAll("[EMAIL_AN_DANH]");
        masked = PHONE_PATTERN.matcher(masked).replaceAll("[SDT_AN_DANH]");
        masked = ID_CARD_PATTERN.matcher(masked).replaceAll("[MA_SO_AN_DANH]");
        return masked;
    }

    public boolean detectHandoffNeed(String text) {
        if (text == null || text.isBlank()) return false;
        String lower = text.toLowerCase(Locale.ROOT);
        for (String kw : HANDOFF_KEYWORDS) {
            if (lower.contains(kw)) {
                return true;
            }
        }
        return false;
    }

    // ==================== BACKOFFICE MANAGEMENT ====================

    @Transactional(readOnly = true)
    public ChatbotDtos.ChatbotStatsDto getStats() {
        return new ChatbotDtos.ChatbotStatsDto(
                sessionRepository.count(),
                sessionRepository.countByAssistantModeIgnoreCase(ChatSession.MODE_CUSTOMER),
                sessionRepository.countByAssistantModeIgnoreCase(ChatSession.MODE_ADMIN),
                messageRepository.count(),
                sessionRepository.countByStatusIgnoreCase("LEAD_CAPTURED"),
                faqRepository.countByActiveTrue(),
                messageRepository.countByResponseSourceIgnoreCase("GEMINI_AI"),
                messageRepository.countByResponseSourceIgnoreCase("DB_KNOWLEDGE_ENGINE"),
                geminiChatClient.isConfigured()
        );
    }

    @Transactional(readOnly = true)
    public List<ChatbotDtos.SessionSummaryDto> searchSessions(AuthPrincipal actor,
                                                              String assistantMode,
                                                              String status,
                                                              String channel,
                                                              Boolean handoffOnly,
                                                              String keyword) {
        boolean isAdmin = actor != null && "ADMIN".equalsIgnoreCase(actor.getRole());
        String kw = keyword != null ? keyword.trim().toLowerCase(Locale.ROOT) : null;

        return sessionRepository.findAllByOrderByLastMessageAtDesc().stream()
                // Only ADMIN can inspect other staff's ADMIN Copilot sessions; Consultant/Editor see CUSTOMER sessions + their own
                .filter(s -> isAdmin
                        || ChatSession.MODE_CUSTOMER.equalsIgnoreCase(s.getAssistantMode())
                        || (actor != null && Objects.equals(actor.getId(), s.getUserId())))
                .filter(s -> assistantMode == null || assistantMode.isBlank()
                        || assistantMode.equalsIgnoreCase(s.getAssistantMode()))
                .filter(s -> status == null || status.isBlank()
                        || status.equalsIgnoreCase(s.getStatus()))
                .filter(s -> channel == null || channel.isBlank()
                        || channel.equalsIgnoreCase(s.getChannel()))
                .filter(s -> !Boolean.TRUE.equals(handoffOnly)
                        || s.isHandoffRequested()
                        || "HANDOFF_REQUESTED".equalsIgnoreCase(s.getStatus()))
                .map(this::toSessionSummary)
                .filter(dto -> kw == null || kw.isBlank()
                        || containsIgnoreCase(dto.visitorName(), kw)
                        || containsIgnoreCase(dto.visitorContact(), kw)
                        || containsIgnoreCase(dto.externalUserId(), kw)
                        || containsIgnoreCase(dto.sessionToken(), kw)
                        || containsIgnoreCase(dto.lastMessagePreview(), kw))
                .toList();
    }

    @Transactional(readOnly = true)
    public ChatbotDtos.SessionDetailDto getAdminSessionById(AuthPrincipal actor, Long id) {
        ChatSession session = sessionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiên hội thoại #" + id));
        boolean isAdmin = actor != null && "ADMIN".equalsIgnoreCase(actor.getRole());
        if (!isAdmin && ChatSession.MODE_ADMIN.equalsIgnoreCase(session.getAssistantMode())
                && !Objects.equals(actor != null ? actor.getId() : null, session.getUserId())) {
            throw new BusinessException("Chỉ Quản trị viên mới được xem phiên Admin AI của nhân sự khác", HttpStatus.FORBIDDEN);
        }
        return toSessionDetail(session);
    }

    @Transactional(readOnly = true)
    public List<ChatbotFaq> listAllFaqs() {
        return faqRepository.findAllByOrderByPriorityAscIdAsc();
    }

    @Transactional
    public ChatbotFaq createFaq(AuthPrincipal actor, ChatbotDtos.FaqUpsertRequest req) {
        ChatbotFaq faq = new ChatbotFaq();
        applyFaqRequest(faq, req);
        faq = faqRepository.save(faq);
        auditLogService.record(actor, "CREATE_CHATBOT_FAQ", "ChatbotFaq", faq.getId(),
                "Thêm FAQ Chatbot: " + faq.getQuestion());
        return faq;
    }

    @Transactional
    public ChatbotFaq updateFaq(AuthPrincipal actor, Long id, ChatbotDtos.FaqUpsertRequest req) {
        ChatbotFaq faq = faqRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy FAQ #" + id));
        applyFaqRequest(faq, req);
        faq = faqRepository.save(faq);
        auditLogService.record(actor, "UPDATE_CHATBOT_FAQ", "ChatbotFaq", faq.getId(),
                "Cập nhật FAQ Chatbot: " + faq.getQuestion());
        return faq;
    }

    @Transactional
    public void deleteFaq(AuthPrincipal actor, Long id) {
        ChatbotFaq faq = faqRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy FAQ #" + id));
        faqRepository.delete(faq);
        auditLogService.record(actor, "DELETE_CHATBOT_FAQ", "ChatbotFaq", id,
                "Xóa FAQ Chatbot: " + faq.getQuestion());
    }

    // ==================== INTERNAL HELPERS ====================

    private void applyFaqRequest(ChatbotFaq faq, ChatbotDtos.FaqUpsertRequest req) {
        faq.setCategory(req.category().trim().toUpperCase(Locale.ROOT));
        faq.setQuestion(req.question().trim());
        faq.setKeywords(req.keywords() != null ? req.keywords().trim() : "");
        faq.setAnswer(req.answer().trim());
        faq.setActionLabel(req.actionLabel() != null && !req.actionLabel().isBlank() ? req.actionLabel().trim() : null);
        faq.setActionUrl(req.actionUrl() != null && !req.actionUrl().isBlank() ? req.actionUrl().trim() : null);
        faq.setPriority(req.priority() != null ? req.priority() : 10);
        faq.setActive(req.active() == null || req.active());
    }

    private ChatSession resolveOrCreateSession(String rawToken, String targetMode, AuthPrincipal actor) {
        if (rawToken != null && !rawToken.isBlank()) {
            Optional<ChatSession> existing = sessionRepository.findBySessionToken(rawToken.trim());
            if (existing.isPresent()) {
                ChatSession s = existing.get();
                if (!targetMode.equalsIgnoreCase(s.getAssistantMode())) {
                    throw new BusinessException("Phiên hội thoại không khớp chế độ trợ lý", HttpStatus.FORBIDDEN);
                }
                if (s.getUserId() != null && (actor == null || !Objects.equals(actor.getId(), s.getUserId()))) {
                    throw new BusinessException("Phiên hội thoại thuộc về tài khoản khác", HttpStatus.FORBIDDEN);
                }
                if (s.getUserId() == null && actor != null) {
                    s.setUserId(actor.getId());
                    s.setActorRole(actor.getRole());
                    s.setVisitorName(actor.getFullName());
                    s.setVisitorContact(actor.getEmail());
                    s = sessionRepository.save(s);
                }
                return s;
            }
        }

        ChatSession created = new ChatSession();
        created.setSessionToken(UUID.randomUUID().toString());
        created.setAssistantMode(targetMode);
        created.setChannel(ChatSession.MODE_ADMIN.equals(targetMode) ? "ADMIN_COPILOT" : "WEB_WIDGET");
        created.setStatus("OPEN");
        if (actor != null) {
            created.setUserId(actor.getId());
            created.setActorRole(actor.getRole());
            created.setVisitorName(actor.getFullName());
            created.setVisitorContact(actor.getEmail());
        } else {
            created.setActorRole("GUEST");
        }
        return sessionRepository.save(created);
    }

    private void saveUserMessage(ChatSession session, String content) {
        ChatMessage msg = new ChatMessage();
        msg.setSessionId(session.getId());
        msg.setSender("USER");
        msg.setContent(content);
        messageRepository.save(msg);

        session.setMessageCount((session.getMessageCount() == null ? 0 : session.getMessageCount()) + 1);
        session.setLastMessageAt(LocalDateTime.now());
        sessionRepository.save(session);
    }

    private ChatMessage saveBotMessage(ChatSession session,
                                       String content,
                                       String intent,
                                       String source,
                                       List<ChatbotDtos.RecommendedItem> items,
                                       int latencyMs) {
        ChatMessage msg = new ChatMessage();
        msg.setSessionId(session.getId());
        msg.setSender("BOT");
        msg.setContent(content);
        msg.setIntent(intent);
        msg.setResponseSource(source);
        msg.setLatencyMs(latencyMs);
        msg.setSuggestedItemsJson(serializeItems(items));
        msg = messageRepository.save(msg);

        session.setMessageCount((session.getMessageCount() == null ? 0 : session.getMessageCount()) + 1);
        session.setLastMessageAt(LocalDateTime.now());
        sessionRepository.save(session);
        return msg;
    }

    private String buildCustomerSystemInstruction(String dbContext) {
        return "Bạn là Trợ lý AI chăm sóc khách hàng của trung tâm ZenflowYOGA.\n" +
                "QUY TẮC BẮT BUỘC:\n" +
                "1. Trả lời bằng tiếng Việt tự nhiên, ấm áp, ngắn gọn, dễ đọc (có thể dùng gạch đầu dòng).\n" +
                "2. CHỈ được sử dụng thông tin có trong DỮ LIỆU CSDL dưới đây. TUYỆT ĐỐI KHÔNG bịa thêm tên lớp học, giá tiền, lịch tập hay mã giảm giá ngoài dữ liệu cung cấp.\n" +
                "3. TUYỆT ĐỐI KHÔNG tiết lộ dữ liệu quản trị nội bộ (doanh thu trung tâm, danh sách khách hàng khác, audit log). Nếu bị hỏi, lịch sự từ chối.\n" +
                "4. Khi không có dữ liệu hoặc khách muốn tư vấn chuyên sâu, hãy mời khách để lại SĐT/Email để tư vấn viên liên hệ.\n\n" +
                dbContext;
    }

    private String buildAdminSystemInstruction(String role, String dbContext) {
        return "Bạn là Admin AI Copilot hỗ trợ điều hành nội bộ hệ thống ZenflowYOGA cho nhân sự có vai trò " + role + ".\n" +
                "QUY TẮC BẮT BUỘC:\n" +
                "1. Trả lời bằng tiếng Việt chuyên nghiệp, súc tích, nêu rõ số liệu thật từ ngữ cảnh dưới đây.\n" +
                "2. TUYỆT ĐỐI KHÔNG bịa số liệu và KHÔNG suy đoán ngoài phạm vi dữ liệu đã được phân quyền cho vai trò " + role + ".\n" +
                "3. Nếu nhân sự hỏi số liệu không có trong ngữ cảnh của vai trò họ, lịch sự thông báo quyền hạn không đủ.\n\n" +
                dbContext;
    }

    private String buildConversationPrompt(List<ChatMessage> history, String currentMessage, String currentPage) {
        int maxMessages = Math.max(2, appProperties.getChatbot().getMaxHistoryTurns() * 2);
        List<ChatMessage> recent = history.size() > maxMessages
                ? history.subList(history.size() - maxMessages, history.size())
                : history;
        StringBuilder sb = new StringBuilder();
        if (currentPage != null && !currentPage.isBlank()) {
            sb.append("[Trang hiện tại: ").append(currentPage).append("]\n");
        }
        if (!recent.isEmpty()) {
            sb.append("Lịch sử hội thoại gần nhất:\n");
            for (ChatMessage m : recent) {
                sb.append("USER".equalsIgnoreCase(m.getSender()) ? "Người dùng: " : "Trợ lý: ")
                        .append(m.getContent()).append("\n");
            }
            sb.append("\n");
        }
        sb.append("Câu hỏi mới nhất của người dùng:\n").append(currentMessage);
        return sb.toString();
    }

    private void ensureEnabled() {
        if (!appProperties.getChatbot().isEnabled()) {
            throw new BusinessException("Tính năng Chatbot hiện đang tạm tắt", HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    private void requireBackofficeActor(AuthPrincipal actor) {
        if (actor == null || actor.getRole() == null || !BACKOFFICE_ROLES.contains(actor.getRole().toUpperCase())) {
            throw new BusinessException("Chỉ tài khoản Quản trị / Nội bộ mới được sử dụng Admin AI Copilot", HttpStatus.FORBIDDEN);
        }
    }

    private void enforceRateLimit(String bucketKey) {
        int limit = Math.max(1, appProperties.getChatbot().getRateLimitPerMinute());
        long now = System.currentTimeMillis();
        long cutoff = now - 60_000L;
        Deque<Long> deque = rateLimitBuckets.computeIfAbsent(bucketKey, k -> new ArrayDeque<>());
        synchronized (deque) {
            while (!deque.isEmpty() && deque.peekFirst() < cutoff) {
                deque.pollFirst();
            }
            if (deque.size() >= limit) {
                throw new BusinessException("Bạn gửi tin nhắn quá nhanh. Vui lòng đợi một lát rồi thử lại.", HttpStatus.TOO_MANY_REQUESTS);
            }
            deque.addLast(now);
        }
    }

    private ChatbotDtos.SessionSummaryDto toSessionSummary(ChatSession s) {
        List<ChatMessage> msgs = messageRepository.findBySessionIdOrderByCreatedAtAscIdAsc(s.getId());
        String preview = msgs.isEmpty() ? "" : msgs.get(msgs.size() - 1).getContent();
        if (preview.length() > 110) preview = preview.substring(0, 109) + "…";
        return new ChatbotDtos.SessionSummaryDto(
                s.getId(), s.getSessionToken(), s.getAssistantMode(),
                s.getChannel(), s.getExternalUserId(), s.isHandoffRequested(), s.getAssignedStaffId(),
                s.getUserId(), s.getActorRole(),
                s.getVisitorName(), s.getVisitorContact(), s.getStatus(), s.getLeadId(),
                s.getMessageCount(), preview, s.getCreatedAt(), s.getLastMessageAt()
        );
    }

    private ChatbotDtos.SessionDetailDto toSessionDetail(ChatSession s) {
        List<ChatbotDtos.ChatMessageDto> msgs = messageRepository
                .findBySessionIdOrderByCreatedAtAscIdAsc(s.getId())
                .stream().map(this::toMessageDto).toList();
        return new ChatbotDtos.SessionDetailDto(
                s.getId(), s.getSessionToken(), s.getAssistantMode(),
                s.getChannel(), s.getExternalUserId(), s.isHandoffRequested(), s.getAssignedStaffId(),
                s.getUserId(), s.getActorRole(),
                s.getVisitorName(), s.getVisitorContact(), s.getStatus(), s.getLeadId(),
                s.getMessageCount(), s.getCreatedAt(), s.getLastMessageAt(), msgs
        );
    }

    private ChatbotDtos.ChatMessageDto toMessageDto(ChatMessage m) {
        return new ChatbotDtos.ChatMessageDto(
                m.getId(), m.getSender(), m.getContent(), m.getIntent(),
                m.getResponseSource(), deserializeItems(m.getSuggestedItemsJson()),
                m.getLatencyMs(), m.getCreatedAt()
        );
    }

    private String serializeItems(List<ChatbotDtos.RecommendedItem> items) {
        if (items == null || items.isEmpty()) return null;
        try {
            return objectMapper.writeValueAsString(items);
        } catch (Exception e) {
            return null;
        }
    }

    private List<ChatbotDtos.RecommendedItem> deserializeItems(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private boolean containsIgnoreCase(String value, String kwLower) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(kwLower);
    }
}
