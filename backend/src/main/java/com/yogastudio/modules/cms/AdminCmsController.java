package com.yogastudio.modules.cms;

import com.yogastudio.common.ApiResponse;
import com.yogastudio.security.AuthPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "08. Quản trị Nội dung Website & Blog (SRS 1.3.22, 2.17)")
public class AdminCmsController {

    private final CmsService cmsService;

    public AdminCmsController(CmsService cmsService) {
        this.cmsService = cmsService;
    }

    @GetMapping("/site-contents")
    @PreAuthorize("hasAnyRole('CONTENT_EDITOR','ADMIN')")
    @Operation(summary = "Danh sách toàn bộ nội dung trang (kể cả DRAFT/HIDDEN)")
    public ApiResponse<List<SiteContent>> listAllSiteContents() {
        return ApiResponse.ok(cmsService.listAllSiteContents());
    }

    @PostMapping("/site-contents")
    @PreAuthorize("hasAnyRole('CONTENT_EDITOR','ADMIN')")
    @Operation(summary = "Content Editor / Admin tạo trang nội dung mới (mặc định DRAFT)")
    public ApiResponse<SiteContent> createSiteContent(@AuthenticationPrincipal AuthPrincipal actor,
                                                      @Valid @RequestBody CmsDtos.SiteContentRequest req) {
        return ApiResponse.ok(cmsService.createSiteContent(actor, req), "Tạo nội dung trang thành công");
    }

    @PutMapping("/site-contents/{id}")
    @PreAuthorize("hasAnyRole('CONTENT_EDITOR','ADMIN')")
    @Operation(summary = "Cập nhật nội dung trang (hỗ trợ kiểm tra version xung đột đồng thời)")
    public ApiResponse<SiteContent> updateSiteContent(@AuthenticationPrincipal AuthPrincipal actor,
                                                      @PathVariable Long id,
                                                      @Valid @RequestBody CmsDtos.SiteContentRequest req) {
        return ApiResponse.ok(cmsService.updateSiteContent(actor, id, req), "Cập nhật nội dung trang thành công");
    }

    @PatchMapping("/site-contents/{id}/status")
    @PreAuthorize("hasAnyRole('CONTENT_EDITOR','ADMIN')")
    @Operation(summary = "Xuất bản / lưu nháp / ẩn trang nội dung (DRAFT | PUBLISHED | HIDDEN)")
    public ApiResponse<SiteContent> changeSiteContentStatus(@AuthenticationPrincipal AuthPrincipal actor,
                                                            @PathVariable Long id,
                                                            @RequestParam String status) {
        return ApiResponse.ok(cmsService.changeSiteContentStatus(actor, id, status), "Đã cập nhật trạng thái trang");
    }

    @GetMapping("/posts")
    @PreAuthorize("hasAnyRole('CONTENT_EDITOR','INSTRUCTOR','CONSULTANT','COURSE_MANAGER','ADMIN')")
    @Operation(summary = "Danh sách toàn bộ bài viết Blog & Video (kể cả DRAFT/HIDDEN)")
    public ApiResponse<List<BlogPost>> listAllPosts() {
        return ApiResponse.ok(cmsService.listAllPosts());
    }

    @PostMapping("/posts")
    @PreAuthorize("hasAnyRole('CONTENT_EDITOR','INSTRUCTOR','CONSULTANT','COURSE_MANAGER','ADMIN')")
    @Operation(summary = "Tạo bài viết Blog / Video mới (HLV, Nhân viên & Admin)")
    public ApiResponse<BlogPost> createPost(@AuthenticationPrincipal AuthPrincipal actor,
                                            @Valid @RequestBody CmsDtos.BlogPostRequest req) {
        return ApiResponse.ok(cmsService.createPost(actor, req), "Tạo bài viết thành công");
    }

    @PutMapping("/posts/{id}")
    @PreAuthorize("hasAnyRole('CONTENT_EDITOR','INSTRUCTOR','CONSULTANT','COURSE_MANAGER','ADMIN')")
    @Operation(summary = "Cập nhật bài viết Blog / Video (kiểm tra xung đột đồng thời qua version)")
    public ApiResponse<BlogPost> updatePost(@AuthenticationPrincipal AuthPrincipal actor,
                                            @PathVariable Long id,
                                            @Valid @RequestBody CmsDtos.BlogPostRequest req) {
        return ApiResponse.ok(cmsService.updatePost(actor, id, req), "Cập nhật bài viết thành công");
    }

    @PatchMapping("/posts/{id}/status")
    @PreAuthorize("hasAnyRole('CONTENT_EDITOR','INSTRUCTOR','CONSULTANT','COURSE_MANAGER','ADMIN')")
    @Operation(summary = "Xuất bản / lưu nháp / ẩn bài viết (DRAFT | PUBLISHED | HIDDEN)")
    public ApiResponse<BlogPost> changePostStatus(@AuthenticationPrincipal AuthPrincipal actor,
                                                  @PathVariable Long id,
                                                  @RequestParam String status) {
        return ApiResponse.ok(cmsService.changePostStatus(actor, id, status), "Đã cập nhật trạng thái bài viết");
    }

    @DeleteMapping("/posts/{id}")
    @PreAuthorize("hasAnyRole('CONTENT_EDITOR','INSTRUCTOR','CONSULTANT','COURSE_MANAGER','ADMIN')")
    @Operation(summary = "Ẩn bài viết khỏi website công khai")
    public ApiResponse<Void> deletePost(@AuthenticationPrincipal AuthPrincipal actor, @PathVariable Long id) {
        cmsService.deletePost(actor, id);
        return ApiResponse.ok(null, "Đã ẩn bài viết thành công");
    }
}
