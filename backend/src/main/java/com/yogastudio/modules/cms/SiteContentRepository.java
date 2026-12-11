package com.yogastudio.modules.cms;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface SiteContentRepository extends JpaRepository<SiteContent, Long> {
    Optional<SiteContent> findByPageKeyIgnoreCase(String pageKey);
    Optional<SiteContent> findByPageKeyIgnoreCaseAndStatus(String pageKey, String status);
    List<SiteContent> findByStatusOrderBySortOrderAscIdAsc(String status);
    List<SiteContent> findBySectionTypeIgnoreCaseAndStatusOrderBySortOrderAscIdAsc(String sectionType, String status);
    List<SiteContent> findAllByOrderBySortOrderAscIdAsc();
}
