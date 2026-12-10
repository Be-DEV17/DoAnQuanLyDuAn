package com.yogastudio.modules.notifications;

import com.yogastudio.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final EmailLogRepository emailLogRepository;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final AppProperties appProperties;
    private final String mailHost;

    public EmailService(EmailLogRepository emailLogRepository,
                        ObjectProvider<JavaMailSender> mailSenderProvider,
                        AppProperties appProperties,
                        @Value("${spring.mail.host:}") String mailHost) {
        this.emailLogRepository = emailLogRepository;
        this.mailSenderProvider = mailSenderProvider;
        this.appProperties = appProperties;
        this.mailHost = mailHost;
    }

    @Transactional
    public EmailLog sendEmail(String to, String subject, String body, String emailType) {
        String status = "LOGGED";
        String errorMessage = null;
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender != null && mailHost != null && !mailHost.isBlank()) {
            try {
                SimpleMailMessage msg = new SimpleMailMessage();
                msg.setFrom(appProperties.getMail().getFrom());
                msg.setTo(to);
                msg.setSubject(subject);
                msg.setText(body);
                sender.send(msg);
                status = "SENT";
            } catch (Exception ex) {
                log.warn("SMTP send failed for {}, marked PENDING_RETRY: {}", to, ex.getMessage());
                status = "PENDING_RETRY";
                errorMessage = ex.getMessage();
            }
        } else {
            log.info("[EMAIL-OUTBOX] to={} | type={} | subject={}", to, emailType, subject);
        }

        EmailLog entry = new EmailLog();
        entry.setRecipientEmail(to);
        entry.setSubject(subject);
        entry.setBody(body);
        entry.setEmailType(emailType != null ? emailType : "CONFIRMATION");
        entry.setStatus(status);
        entry.setErrorMessage(errorMessage);
        return emailLogRepository.save(entry);
    }
}
