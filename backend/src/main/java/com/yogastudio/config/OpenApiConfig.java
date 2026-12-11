package com.yogastudio.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI yogaSrsOpenApi() {
        final String schemeName = "bearerAuth";
        return new OpenAPI()
                .info(new Info()
                        .title("Yoga Platform Backend API (SRS v1.1)")
                        .version("3.0.0")
                        .description("Hệ thống REST API xây dựng 100% theo đặc tả SRS v1.1 (Mục 2.1 – 2.18): "
                                + "Website thương hiệu & CMS/Blog, Lớp học trực tiếp & Lịch tập, "
                                + "Đăng ký tư vấn/Khóa miễn phí 7 ngày/Liên hệ, Nền tảng Khóa học Online LMS, "
                                + "Đặt mua, Thanh toán trực tuyến & Xác nhận thủ công, Mã kích hoạt, Phát Video có bảo vệ, "
                                + "7 vai trò RBAC tách quyền & Nhật ký hệ thống.")
                        .contact(new Contact().name("Backend Team").email("backend@yogadaily.vn")))
                .addSecurityItem(new SecurityRequirement().addList(schemeName))
                .components(new Components()
                        .addSecuritySchemes(schemeName, new SecurityScheme()
                                .name(schemeName)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
