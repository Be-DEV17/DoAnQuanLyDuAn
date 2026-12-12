package com.yogastudio.common;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
@Tag(name = "00. Hệ thống", description = "Kiểm tra trạng thái máy chủ & kết nối CSDL")
public class HealthController {

    private final JdbcTemplate jdbcTemplate;

    public HealthController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping
    @Operation(summary = "Kiểm tra trạng thái Backend và CSDL")
    public ApiResponse<Map<String, Object>> health() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("status", "UP");
        info.put("service", "Yoga Platform Backend API (SRS v1.1)");
        info.put("time", LocalDateTime.now().toString());
        try {
            Integer ok = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            Integer courseCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM online_courses", Integer.class);
            Integer classCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM yoga_classes", Integer.class);
            Integer userCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM users", Integer.class);
            info.put("database", ok != null && ok == 1 ? "UP" : "UNKNOWN");
            info.put("onlineCoursesCount", courseCount);
            info.put("directClassesCount", classCount);
            info.put("usersCount", userCount);
        } catch (Exception ex) {
            info.put("database", "DOWN");
            info.put("databaseError", ex.getMessage());
        }
        return ApiResponse.ok(info, "Hệ thống hoạt động bình thường");
    }
}
