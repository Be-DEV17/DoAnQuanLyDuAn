package com.yogastudio.modules.cms;

import jakarta.validation.constraints.NotBlank;

public class CmsDtos {

    public record SiteContentRequest(
            @NotBlank(message = "pageKey không được để trống") String pageKey,
            @NotBlank(message = "sectionType không được để trống") String sectionType,
            @NotBlank(message = "Tiêu đề không được để trống") String title,
            String summary,
            @NotBlank(message = "Nội dung không được để trống") String content,
            String mediaUrl,
            String extraMetadata,
            String status,
            Integer sortOrder,
            Long version
    ) {}

    public record BlogPostRequest(
            @NotBlank(message = "Slug không được để trống") String slug,
            @NotBlank(message = "Tiêu đề bài viết không được để trống") String title,
            @NotBlank(message = "Chuyên mục không được để trống") String category,
            String summary,
            @NotBlank(message = "Nội dung bài viết không được để trống") String content,
            String thumbnailUrl,
            String videoUrl,
            String fallbackVideoUrl,
            String authorName,
            String status,
            Long version
    ) {}
}
