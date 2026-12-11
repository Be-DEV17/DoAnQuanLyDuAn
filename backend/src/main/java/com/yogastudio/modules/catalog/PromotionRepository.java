package com.yogastudio.modules.catalog;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PromotionRepository extends JpaRepository<Promotion, Long> {
    Optional<Promotion> findByCodeIgnoreCase(String code);
    List<Promotion> findByActiveTrueAndValidFromLessThanEqualAndValidUntilGreaterThanEqual(LocalDate d1, LocalDate d2);
}
