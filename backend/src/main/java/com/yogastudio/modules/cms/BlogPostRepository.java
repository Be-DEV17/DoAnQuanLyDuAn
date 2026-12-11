package com.yogastudio.modules.cms;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface BlogPostRepository extends JpaRepository<BlogPost, Long> {
    Optional<BlogPost> findBySlugIgnoreCase(String slug);
    Optional<BlogPost> findBySlugIgnoreCaseAndStatus(String slug, String status);
    Optional<BlogPost> findByIdAndStatus(Long id, String status);
    List<BlogPost> findByStatusOrderByPublishedAtDescIdDesc(String status);
    List<BlogPost> findByStatusAndCategoryIgnoreCaseOrderByPublishedAtDescIdDesc(String status, String category);
    List<BlogPost> findAllByOrderByUpdatedAtDesc();
}
