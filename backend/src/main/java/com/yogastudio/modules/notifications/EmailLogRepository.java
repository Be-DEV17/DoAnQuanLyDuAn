package com.yogastudio.modules.notifications;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EmailLogRepository extends JpaRepository<EmailLog, Long> {
    List<EmailLog> findTop50ByOrderBySentAtDesc();
    List<EmailLog> findByRecipientEmailIgnoreCaseOrderBySentAtDesc(String recipientEmail);
}
