package com.yogastudio.modules.leads;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface LeadRepository extends JpaRepository<Lead, Long> {
    List<Lead> findAllByOrderByCreatedAtDesc();
    boolean existsByLeadTypeAndEmailIgnoreCase(String leadType, String email);
    boolean existsByLeadTypeAndPhone(String leadType, String phone);
    boolean existsByLeadTypeAndEmailIgnoreCaseAndCreatedAtAfter(String leadType, String email, LocalDateTime after);
    boolean existsByLeadTypeAndPhoneAndCreatedAtAfter(String leadType, String phone, LocalDateTime after);
}
