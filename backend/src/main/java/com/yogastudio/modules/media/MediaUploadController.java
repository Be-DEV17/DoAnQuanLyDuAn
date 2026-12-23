package com.yogastudio.modules.media;

import com.yogastudio.common.ApiResponse;
import com.yogastudio.common.BusinessException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

@RestController
@RequestMapping("/api/media")
@Tag(name = "12. Tải lên Ảnh & Video cho Blog/Video (HLV, Nhân viên & Admin)")
public class MediaUploadController {

    private static final Set<String> IMAGE_EXTS = Set.of("jpg", "jpeg", "png", "webp", "gif");
    private static final Set<String> VIDEO_EXTS = Set.of("mp4", "webm", "ogg", "mov");
    private static final long MAX_IMAGE_BYTES = 10L * 1024 * 1024;  // 10 MB
    private static final long MAX_VIDEO_BYTES = 100L * 1024 * 1024; // 100 MB

    private final Path uploadRoot;

    public MediaUploadController(@Value("${app.media.upload-dir:uploads}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR','CONTENT_EDITOR','CONSULTANT','COURSE_MANAGER')")
    @Operation(summary = "Tải file Ảnh hoặc Video cho bài Blog/Video (Role: HLV, Nhân viên, Admin)")
    public ApiResponse<Map<String, Object>> uploadFile(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Vui lòng chọn tệp ảnh hoặc video để tải lên");
        }

        String originalName = Optional.ofNullable(file.getOriginalFilename()).orElse("file");
        String ext = extractExtension(originalName);
        String contentType = Optional.ofNullable(file.getContentType()).orElse("").toLowerCase();

        boolean isImage = IMAGE_EXTS.contains(ext) || contentType.startsWith("image/");
        boolean isVideo = VIDEO_EXTS.contains(ext) || contentType.startsWith("video/");

        if (!isImage && !isVideo) {
            throw new BusinessException("Định dạng tệp không được hỗ trợ. Chỉ chấp nhận Ảnh (jpg, png, webp, gif) hoặc Video (mp4, webm, ogg, mov).");
        }

        if (isImage && !isVideo && file.getSize() > MAX_IMAGE_BYTES) {
            throw new BusinessException("Dung lượng ảnh tối đa là 10MB");
        }
        if (isVideo && file.getSize() > MAX_VIDEO_BYTES) {
            throw new BusinessException("Dung lượng video tối đa là 100MB");
        }

        String subFolder = isVideo ? "videos" : "images";
        String safeExt = ext.isBlank() ? (isVideo ? "mp4" : "jpg") : ext;
        String storedName = UUID.randomUUID().toString().replace("-", "") + "." + safeExt;

        try {
            Path targetDir = uploadRoot.resolve(subFolder);
            Files.createDirectories(targetDir);
            Path targetFile = targetDir.resolve(storedName).normalize();
            if (!targetFile.startsWith(targetDir)) {
                throw new BusinessException("Đường dẫn tệp không hợp lệ", HttpStatus.BAD_REQUEST);
            }
            Files.copy(file.getInputStream(), targetFile, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new BusinessException("Không thể lưu tệp lên máy chủ: " + ex.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }

        String publicPath = "/uploads/" + subFolder + "/" + storedName;
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("url", publicPath);
        data.put("fileName", storedName);
        data.put("originalName", originalName);
        data.put("mediaType", isVideo ? "VIDEO" : "IMAGE");
        data.put("sizeBytes", file.getSize());

        return ApiResponse.ok(data, isVideo ? "Tải lên tệp video thành công" : "Tải lên tệp ảnh thành công");
    }

    private String extractExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) return "";
        return filename.substring(dot + 1).toLowerCase().replaceAll("[^a-z0-9]", "");
    }
}
