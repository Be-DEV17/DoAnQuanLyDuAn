package com.yogastudio.modules.leads;

import com.yogastudio.common.BusinessException;
import com.yogastudio.common.ResourceNotFoundException;
import com.yogastudio.config.AppProperties;
import com.yogastudio.modules.audit.AuditLogService;
import com.yogastudio.modules.auth.User;
import com.yogastudio.modules.auth.UserRepository;
import com.yogastudio.modules.notifications.EmailLog;
import com.yogastudio.modules.notifications.EmailService;
import com.yogastudio.modules.notifications.NotificationService;
import com.yogastudio.security.AuthPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;

@Service
public class LeadService {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^[0-9+\\-\\s]{9,15}$");

    private final LeadRepository leadRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final EmailService emailService;
    private final AuditLogService auditLogService;
    private final AppProperties appProperties;

    public LeadService(LeadRepository leadRepository,
                       UserRepository userRepository,
                       NotificationService notificationService,
                       EmailService emailService,
                       AuditLogService auditLogService,
                       AppProperties appProperties) {
        this.leadRepository = leadRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.emailService = emailService;
        this.auditLogService = auditLogService;
        this.appProperties = appProperties;
    }

    @Transactional
    public Lead submitConsultation(LeadDtos.ConsultationRequest req) {
        String email = normalizeEmail(req.email());
        String phone = normalizePhone(req.phone());
        validateContactPresentAndFormat(email, phone);
        if (Boolean.FALSE.equals(req.consentGiven())) {
            throw new BusinessException("Vui lòng đồng ý chính sách dữ liệu cá nhân để gửi yêu cầu tư vấn");
        }
        checkAntiSpam("CONSULTATION", email, phone);

        Lead lead = new Lead();
        lead.setLeadType("CONSULTATION");
        lead.setFullName(req.fullName().trim());
        lead.setEmail(email);
        lead.setPhone(phone);
        lead.setInterest(req.interest().trim());
        lead.setMessage(req.message());
        lead.setSource(req.source() != null && !req.source().isBlank() ? req.source().trim().toUpperCase() : "WEBSITE_CONSULTATION");
        lead.setConsentGiven(true);
        lead.setStatus("NEW");
        lead.setDeliveryStatus("NOT_APPLICABLE");
        lead = leadRepository.save(lead);

        notifyConsultants("Lead tư vấn mới", "Khách hàng " + lead.getFullName() + " quan tâm: " + lead.getInterest());
        return lead;
    }

    /**
     * SRS 2.5: Đăng ký nhận khóa học miễn phí 7 ngày ("7 ngày trẻ, khỏe, đẹp cùng Yoga").
     * - Chống đăng ký trùng email/SĐT.
     * - Khởi tạo gửi email hướng dẫn chuỗi 7 video; nếu gửi lỗi lưu PENDING_RETRY.
     */
    @Transactional
    public Lead registerFree7DaysCourse(LeadDtos.FreeCourse7DaysRequest req) {
        String email = normalizeEmail(req.email());
        String phone = normalizePhone(req.phone());
        if (phone != null && !PHONE_PATTERN.matcher(phone).matches()) {
            throw new BusinessException("Số điện thoại không đúng định dạng");
        }
        if (leadRepository.existsByLeadTypeAndEmailIgnoreCase("FREE_7_DAYS", email)
                || (phone != null && leadRepository.existsByLeadTypeAndPhone("FREE_7_DAYS", phone))) {
            throw new BusinessException("Email hoặc số điện thoại này đã đăng ký nhận chương trình miễn phí 7 ngày trước đó. Vui lòng kiểm tra hộp thư hoặc liên hệ bộ phận tư vấn để nhận lại hướng dẫn.", HttpStatus.CONFLICT);
        }

        Lead lead = new Lead();
        lead.setLeadType("FREE_7_DAYS");
        lead.setFullName(req.fullName().trim());
        lead.setEmail(email);
        lead.setPhone(phone);
        lead.setInterest("Chương trình 7 ngày trẻ, khỏe, đẹp cùng Yoga");
        lead.setSource(req.source() != null && !req.source().isBlank() ? req.source().trim().toUpperCase() : "FREE_7_DAYS_LANDING");
        lead.setConsentGiven(!Boolean.FALSE.equals(req.consentGiven()));
        lead.setStatus("NEW");

        EmailLog emailLog = emailService.sendEmail(
                email,
                "[Yoga Daily] Chào mừng bạn đến với khóa học miễn phí 7 ngày!",
                "Xin chào " + lead.getFullName() + ",\n"
                        + "Bạn đã đăng ký thành công chương trình '7 ngày trẻ, khỏe, đẹp cùng Yoga'.\n"
                        + "Chuỗi 7 video hướng dẫn sẽ được gửi liên tục trong 7 ngày tới. Video Ngày 1 đã sẵn sàng!",
                "FREE_7_DAYS_COURSE"
        );
        lead.setDeliveryStatus("PENDING_RETRY".equalsIgnoreCase(emailLog.getStatus()) ? "PENDING_RETRY" : "SENT");
        lead = leadRepository.save(lead);

        notifyConsultants("Đăng ký khóa miễn phí 7 ngày", lead.getFullName() + " (" + email + ") vừa đăng ký chương trình 7 ngày miễn phí.");
        return lead;
    }

    @Transactional
    public Lead submitContact(LeadDtos.ContactRequest req) {
        String email = normalizeEmail(req.email());
        String phone = normalizePhone(req.phone());
        validateContactPresentAndFormat(email, phone);
        checkAntiSpam("CONTACT", email, phone);

        Lead lead = new Lead();
        lead.setLeadType("CONTACT");
        lead.setFullName(req.fullName().trim());
        lead.setEmail(email);
        lead.setPhone(phone);
        lead.setInterest(req.subject() != null && !req.subject().isBlank() ? req.subject().trim() : "Liên hệ chung");
        lead.setMessage(req.message().trim());
        lead.setSource(req.source() != null && !req.source().isBlank() ? req.source().trim().toUpperCase() : "CONTACT_PAGE");
        lead.setConsentGiven(true);
        lead.setStatus("NEW");
        lead.setDeliveryStatus("NOT_APPLICABLE");
        lead = leadRepository.save(lead);

        notifyConsultants("Yêu cầu liên hệ mới", lead.getFullName() + ": " + lead.getInterest());
        return lead;
    }

    @Transactional
    public Lead submitRecruitment(LeadDtos.RecruitmentApplyRequest req) {
        String email = normalizeEmail(req.email());
        String phone = normalizePhone(req.phone());
        if (!PHONE_PATTERN.matcher(phone).matches()) {
            throw new BusinessException("Số điện thoại không đúng định dạng");
        }
        checkAntiSpam("RECRUITMENT", email, phone);

        Lead lead = new Lead();
        lead.setLeadType("RECRUITMENT");
        lead.setFullName(req.fullName().trim());
        lead.setEmail(email);
        lead.setPhone(phone);
        lead.setInterest("Ứng tuyển: " + req.position().trim());
        lead.setMessage(req.message());
        lead.setSource("RECRUITMENT_PAGE");
        lead.setConsentGiven(true);
        lead.setStatus("NEW");
        lead.setDeliveryStatus("NOT_APPLICABLE");
        return leadRepository.save(lead);
    }

    @Transactional(readOnly = true)
    public List<Lead> searchLeads(String leadType, String status, String source,
                                  LocalDate fromDate, LocalDate toDate, String keyword) {
        return leadRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(l -> leadType == null || leadType.isBlank() || l.getLeadType().equalsIgnoreCase(leadType.trim()))
                .filter(l -> status == null || status.isBlank() || l.getStatus().equalsIgnoreCase(status.trim()))
                .filter(l -> source == null || source.isBlank() || l.getSource().equalsIgnoreCase(source.trim()))
                .filter(l -> fromDate == null || !l.getCreatedAt().toLocalDate().isBefore(fromDate))
                .filter(l -> toDate == null || !l.getCreatedAt().toLocalDate().isAfter(toDate))
                .filter(l -> keyword == null || keyword.isBlank()
                        || l.getFullName().toLowerCase().contains(keyword.trim().toLowerCase())
                        || (l.getEmail() != null && l.getEmail().toLowerCase().contains(keyword.trim().toLowerCase()))
                        || (l.getPhone() != null && l.getPhone().contains(keyword.trim())))
                .toList();
    }

    @Transactional
    public Lead updateLeadCare(AuthPrincipal actor, Long id, LeadDtos.UpdateLeadRequest req) {
        Lead lead = leadRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ Lead"));
        if (req.status() != null && !req.status().isBlank()) {
            String st = req.status().trim().toUpperCase();
            if (!List.of("NEW", "CONTACTED", "QUALIFIED", "CONVERTED", "CLOSED").contains(st)) {
                throw new BusinessException("Trạng thái Lead không hợp lệ");
            }
            lead.setStatus(st);
        }
        if (req.assignedTo() != null) {
            lead.setAssignedTo(req.assignedTo());
        } else if (lead.getAssignedTo() == null) {
            lead.setAssignedTo(actor.getId());
        }
        if (req.careNotes() != null) {
            lead.setCareNotes(req.careNotes().trim());
        }
        if (req.deliveryStatus() != null && !req.deliveryStatus().isBlank()) {
            lead.setDeliveryStatus(req.deliveryStatus().trim().toUpperCase());
        }
        lead = leadRepository.save(lead);
        auditLogService.record(actor, "UPDATE_LEAD", "LEAD", lead.getId(),
                "Cập nhật chăm sóc Lead #" + lead.getId() + " -> status=" + lead.getStatus());
        return lead;
    }

    private void validateContactPresentAndFormat(String email, String phone) {
        if (email == null && phone == null) {
            throw new BusinessException("Vui lòng cung cấp ít nhất email hoặc số điện thoại liên hệ");
        }
        if (phone != null && !PHONE_PATTERN.matcher(phone).matches()) {
            throw new BusinessException("Số điện thoại không đúng định dạng");
        }
    }

    private void checkAntiSpam(String leadType, String email, String phone) {
        LocalDateTime cutoff = LocalDateTime.now().minusSeconds(appProperties.getSecurity().getLeadCooldownSeconds());
        boolean dupEmail = email != null && leadRepository.existsByLeadTypeAndEmailIgnoreCaseAndCreatedAtAfter(leadType, email, cutoff);
        boolean dupPhone = phone != null && leadRepository.existsByLeadTypeAndPhoneAndCreatedAtAfter(leadType, phone, cutoff);
        if (dupEmail || dupPhone) {
            throw new BusinessException("Bạn vừa gửi yêu cầu tương tự gần đây. Vui lòng chờ giây lát trước khi gửi lại.", HttpStatus.TOO_MANY_REQUESTS);
        }
    }

    private void notifyConsultants(String title, String message) {
        List<User> consultants = userRepository.findByRoleCode("CONSULTANT");
        for (User c : consultants) {
            notificationService.notify(c.getId(), "LEAD_ALERT", title, message);
        }
    }

    private String normalizeEmail(String email) {
        return (email == null || email.isBlank()) ? null : email.trim().toLowerCase();
    }

    private String normalizePhone(String phone) {
        return (phone == null || phone.isBlank()) ? null : phone.trim();
    }
}
