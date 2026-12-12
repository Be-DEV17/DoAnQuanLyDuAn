package com.yogastudio.modules.cms;

import com.yogastudio.common.BusinessException;
import com.yogastudio.common.ResourceNotFoundException;
import com.yogastudio.modules.audit.AuditLogService;
import com.yogastudio.security.AuthPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class CmsService {

    private final SiteContentRepository siteContentRepository;
    private final BlogPostRepository blogPostRepository;
    private final AuditLogService auditLogService;

    public CmsService(SiteContentRepository siteContentRepository,
                      BlogPostRepository blogPostRepository,
                      AuditLogService auditLogService) {
        this.siteContentRepository = siteContentRepository;
        this.blogPostRepository = blogPostRepository;
        this.auditLogService = auditLogService;
    }

    // ===== Public CMS (SRS 2.1, 2.6, 2.7 — NEVER expose DRAFT or HIDDEN) =====

    @Transactional(readOnly = true)
    public List<SiteContent> listPublishedPages(String sectionType) {
        if (sectionType != null && !sectionType.isBlank()) {
            return siteContentRepository.findBySectionTypeIgnoreCaseAndStatusOrderBySortOrderAscIdAsc(
                    sectionType.trim(), "PUBLISHED");
        }
        return siteContentRepository.findByStatusOrderBySortOrderAscIdAsc("PUBLISHED");
    }

    @Transactional(readOnly = true)
    public SiteContent getPublishedPage(String pageKey) {
        return siteContentRepository.findByPageKeyIgnoreCaseAndStatus(pageKey.trim(), "PUBLISHED")
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nội dung công khai cho trang: " + pageKey));
    }

    @Transactional(readOnly = true)
    public List<BlogPost> listPublishedPosts(String category, String keyword) {
        List<BlogPost> list = (category != null && !category.isBlank())
                ? blogPostRepository.findByStatusAndCategoryIgnoreCaseOrderByPublishedAtDescIdDesc("PUBLISHED", category.trim())
                : blogPostRepository.findByStatusOrderByPublishedAtDescIdDesc("PUBLISHED");
        if (keyword == null || keyword.isBlank()) {
            return list;
        }
        String kw = keyword.trim().toLowerCase();
        return list.stream()
                .filter(p -> p.getTitle().toLowerCase().contains(kw)
                        || (p.getSummary() != null && p.getSummary().toLowerCase().contains(kw)))
                .toList();
    }

    @Transactional(readOnly = true)
    public BlogPost getPublishedPost(String slugOrId) {
        if (slugOrId.matches("\\d+")) {
            return blogPostRepository.findByIdAndStatus(Long.parseLong(slugOrId), "PUBLISHED")
                    .orElseThrow(() -> new ResourceNotFoundException("Bài viết không tồn tại hoặc đã bị ẩn"));
        }
        return blogPostRepository.findBySlugIgnoreCaseAndStatus(slugOrId.trim(), "PUBLISHED")
                .orElseThrow(() -> new ResourceNotFoundException("Bài viết không tồn tại hoặc đã bị ẩn"));
    }

    // ===== Admin / Content Editor CMS (SRS 2.17 — Workflow + Version Conflict + Audit) =====

    @Transactional(readOnly = true)
    public List<SiteContent> listAllSiteContents() {
        return siteContentRepository.findAllByOrderBySortOrderAscIdAsc();
    }

    @Transactional
    public SiteContent createSiteContent(AuthPrincipal actor, CmsDtos.SiteContentRequest req) {
        if (siteContentRepository.findByPageKeyIgnoreCase(req.pageKey().trim()).isPresent()) {
            throw new BusinessException("pageKey này đã tồn tại", HttpStatus.CONFLICT);
        }
        SiteContent c = new SiteContent();
        applySiteContent(c, req, actor);
        c = siteContentRepository.save(c);
        auditLogService.record(actor, "CREATE_SITE_CONTENT", "SITE_CONTENT", c.getId(),
                "Tạo trang CMS '" + c.getPageKey() + "' trạng thái " + c.getStatus());
        return c;
    }

    @Transactional
    public SiteContent updateSiteContent(AuthPrincipal actor, Long id, CmsDtos.SiteContentRequest req) {
        SiteContent c = siteContentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nội dung trang"));
        if (req.version() != null && !Objects.equals(req.version(), c.getVersion())) {
            throw new BusinessException("Dữ liệu trang đã bị người khác cập nhật đồng thời. Vui lòng tải lại trước khi lưu.", HttpStatus.CONFLICT);
        }
        applySiteContent(c, req, actor);
        c = siteContentRepository.saveAndFlush(c);
        auditLogService.record(actor, "UPDATE_SITE_CONTENT", "SITE_CONTENT", c.getId(),
                "Cập nhật trang CMS '" + c.getPageKey() + "' trạng thái " + c.getStatus());
        return c;
    }

    @Transactional
    public SiteContent changeSiteContentStatus(AuthPrincipal actor, Long id, String status) {
        SiteContent c = siteContentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nội dung trang"));
        String normalized = normalizeStatus(status);
        c.setStatus(normalized);
        c.setUpdatedBy(actor.getId());
        c = siteContentRepository.save(c);
        auditLogService.record(actor, "CHANGE_SITE_CONTENT_STATUS", "SITE_CONTENT", c.getId(),
                "Đổi trạng thái trang '" + c.getPageKey() + "' -> " + normalized);
        return c;
    }

    @Transactional(readOnly = true)
    public List<BlogPost> listAllPosts() {
        return blogPostRepository.findAllByOrderByUpdatedAtDesc();
    }

    @Transactional
    public BlogPost createPost(AuthPrincipal actor, CmsDtos.BlogPostRequest req) {
        if (blogPostRepository.findBySlugIgnoreCase(req.slug().trim()).isPresent()) {
            throw new BusinessException("Slug bài viết đã tồn tại", HttpStatus.CONFLICT);
        }
        BlogPost p = new BlogPost();
        applyBlogPost(p, req, actor);
        p = blogPostRepository.save(p);
        auditLogService.record(actor, "CREATE_BLOG_POST", "BLOG_POST", p.getId(),
                "Tạo bài viết '" + p.getTitle() + "' trạng thái " + p.getStatus());
        return p;
    }

    @Transactional
    public BlogPost updatePost(AuthPrincipal actor, Long id, CmsDtos.BlogPostRequest req) {
        BlogPost p = blogPostRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài viết"));
        if (req.version() != null && !Objects.equals(req.version(), p.getVersion())) {
            throw new BusinessException("Bài viết đã bị người khác cập nhật đồng thời. Vui lòng tải lại trước khi lưu.", HttpStatus.CONFLICT);
        }
        applyBlogPost(p, req, actor);
        p = blogPostRepository.saveAndFlush(p);
        auditLogService.record(actor, "UPDATE_BLOG_POST", "BLOG_POST", p.getId(),
                "Cập nhật bài viết '" + p.getTitle() + "' trạng thái " + p.getStatus());
        return p;
    }

    @Transactional
    public BlogPost changePostStatus(AuthPrincipal actor, Long id, String status) {
        BlogPost p = blogPostRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài viết"));
        String normalized = normalizeStatus(status);
        p.setStatus(normalized);
        if ("PUBLISHED".equals(normalized) && p.getPublishedAt() == null) {
            p.setPublishedAt(LocalDateTime.now());
        }
        p.setUpdatedBy(actor.getId());
        p = blogPostRepository.save(p);
        auditLogService.record(actor, "CHANGE_BLOG_STATUS", "BLOG_POST", p.getId(),
                "Đổi trạng thái bài viết '" + p.getSlug() + "' -> " + normalized);
        return p;
    }

    @Transactional
    public void deletePost(AuthPrincipal actor, Long id) {
        BlogPost p = blogPostRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài viết"));
        p.setStatus("HIDDEN");
        p.setUpdatedBy(actor.getId());
        blogPostRepository.save(p);
        auditLogService.record(actor, "HIDE_BLOG_POST", "BLOG_POST", p.getId(), "Ẩn bài viết '" + p.getSlug() + "'");
    }

    private void applySiteContent(SiteContent c, CmsDtos.SiteContentRequest req, AuthPrincipal actor) {
        c.setPageKey(req.pageKey().trim().toLowerCase());
        c.setSectionType(req.sectionType().trim().toUpperCase());
        c.setTitle(req.title().trim());
        c.setSummary(req.summary());
        c.setContent(req.content());
        c.setMediaUrl(req.mediaUrl());
        c.setExtraMetadata(req.extraMetadata());
        c.setStatus(req.status() != null && !req.status().isBlank() ? normalizeStatus(req.status()) : "DRAFT");
        c.setSortOrder(req.sortOrder() != null ? req.sortOrder() : 0);
        c.setUpdatedBy(actor.getId());
    }

    private void applyBlogPost(BlogPost p, CmsDtos.BlogPostRequest req, AuthPrincipal actor) {
        p.setSlug(req.slug().trim().toLowerCase());
        p.setTitle(req.title().trim());
        p.setCategory(req.category().trim().toUpperCase());
        p.setSummary(req.summary());
        p.setContent(req.content());
        p.setThumbnailUrl(req.thumbnailUrl());
        p.setVideoUrl(req.videoUrl());
        p.setFallbackVideoUrl(req.fallbackVideoUrl());
        p.setAuthorName(req.authorName() != null && !req.authorName().isBlank() ? req.authorName().trim() : actor.getEmail());
        String status = req.status() != null && !req.status().isBlank() ? normalizeStatus(req.status()) : "DRAFT";
        p.setStatus(status);
        if ("PUBLISHED".equals(status) && p.getPublishedAt() == null) {
            p.setPublishedAt(LocalDateTime.now());
        }
        p.setUpdatedBy(actor.getId());
    }

    private String normalizeStatus(String status) {
        String s = status.trim().toUpperCase();
        if (!List.of("DRAFT", "PUBLISHED", "HIDDEN").contains(s)) {
            throw new BusinessException("Trạng thái không hợp lệ (chỉ chấp nhận DRAFT, PUBLISHED, HIDDEN)");
        }
        return s;
    }
}
