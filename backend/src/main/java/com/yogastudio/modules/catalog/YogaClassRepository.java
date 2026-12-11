package com.yogastudio.modules.catalog;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface YogaClassRepository extends JpaRepository<YogaClass, Long> {
    Optional<YogaClass> findByCodeIgnoreCase(String code);
    List<YogaClass> findByPublishStatusInOrderByIdAsc(List<String> statuses);
}
