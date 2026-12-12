package com.yogastudio.modules.cms;

import com.yogastudio.common.ApiResponse;
import com.yogastudio.modules.catalog.CatalogService;
import com.yogastudio.modules.lms.CourseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@Tag(name = "01. Trang chủ, Giới thiệu Thương hiệu, Dịch vụ, Tuyển dụng & Blog/Video Công khai (SRS 2.1, 2.6, 2.7)")
public class CmsController {

    private final CmsService cmsService;
    private final CatalogService catalogService;
    private final CourseService courseService;

    public CmsController(CmsService cmsService, CatalogService catalogService, CourseService courseService) {
        this.cmsService = cmsService;
        this.catalogService = catalogService;
        this.courseService = courseService;
    }

    @GetMapping("/site/home")
    @Operation(summary = "Xem dữ liệu Trang chủ công khai (chỉ lấy nội dung đã PUBLISHED) (SRS 2.1)")
    public ApiResponse<Map<String, Object>> home() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("heroAndHighlights", cmsService.listPublishedPages("HOME"));
        data.put("aboutSections", cmsService.listPublishedPages("ABOUT"));
        data.put("services", cmsService.listPublishedPages("SERVICE"));
        data.put("featuredClasses", catalogService.listPublicClasses(null, null, null, null));
        data.put("featuredOnlineCourses", courseService.listPublicCourses(null, null));
        data.put("instructors", catalogService.listActiveInstructors());
        data.put("latestPosts", cmsService.listPublishedPosts(null, null).stream().limit(6).toList());
        return ApiResponse.ok(data);
    }

    @GetMapping("/site/pages")
    @Operation(summary = "Xem danh sách trang nội dung công khai theo sectionType (ABOUT/VISION_MISSION/FOUNDER/HISTORY/SERVICE/COMMUNITY/RECRUITMENT)")
    public ApiResponse<List<SiteContent>> listPublishedPages(@RequestParam(required = false) String sectionType) {
        return ApiResponse.ok(cmsService.listPublishedPages(sectionType));
    }

    @GetMapping("/site/pages/{pageKey}")
    @Operation(summary = "Xem chi tiết một trang giới thiệu / dịch vụ / tuyển dụng đã xuất bản (SRS 2.1)")
    public ApiResponse<SiteContent> getPublishedPage(@PathVariable String pageKey) {
        return ApiResponse.ok(cmsService.getPublishedPage(pageKey));
    }

    @GetMapping("/site/services")
    @Operation(summary = "Xem danh sách dịch vụ Yoga công khai (SRS 1.3.5)")
    public ApiResponse<List<SiteContent>> listServices() {
        return ApiResponse.ok(cmsService.listPublishedPages("SERVICE"));
    }

    @GetMapping("/site/recruitment")
    @Operation(summary = "Xem danh sách vị trí tuyển dụng đang công khai (SRS 1.3.9)")
    public ApiResponse<List<SiteContent>> listRecruitment() {
        return ApiResponse.ok(cmsService.listPublishedPages("RECRUITMENT"));
    }

    @GetMapping("/site/contact-info")
    @Operation(summary = "Xem thông tin liên hệ chính thức (hotline, địa chỉ, email) (SRS 2.7)")
    public ApiResponse<SiteContent> getContactInfo() {
        return ApiResponse.ok(cmsService.getPublishedPage("contact-info"));
    }

    @GetMapping("/posts")
    @Operation(summary = "Xem danh sách Blog, tin tức & thư viện video công khai (SRS 2.6)")
    public ApiResponse<List<BlogPost>> listPosts(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(cmsService.listPublishedPosts(category, keyword));
    }

    @GetMapping("/posts/{slugOrId}")
    @Operation(summary = "Xem chi tiết bài viết Blog / Video công khai (bài DRAFT/HIDDEN trả 404) (SRS 2.6)")
    public ApiResponse<BlogPost> getPost(@PathVariable String slugOrId) {
        return ApiResponse.ok(cmsService.getPublishedPost(slugOrId));
    }
}
