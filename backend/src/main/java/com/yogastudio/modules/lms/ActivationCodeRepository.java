package com.yogastudio.modules.lms;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ActivationCodeRepository extends JpaRepository<ActivationCode, Long> {
    Optional<ActivationCode> findByCodeIgnoreCase(String code);
    List<ActivationCode> findAllByOrderByCreatedAtDesc();
}
