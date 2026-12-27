package com.yogastudio.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yogastudio.common.ApiResponse;
import com.yogastudio.common.RequestLoggingFilter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final RequestLoggingFilter requestLoggingFilter;
    private final ObjectMapper objectMapper;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter,
                          RequestLoggingFilter requestLoggingFilter,
                          ObjectMapper objectMapper) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.requestLoggingFilter = requestLoggingFilter;
        this.objectMapper = objectMapper;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .cors(Customizer.withDefaults())
            .headers(h -> h.frameOptions(HeadersConfigurer.FrameOptionsConfig::sameOrigin))
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((req, res, authEx) -> {
                    res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    res.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    res.setCharacterEncoding("UTF-8");
                    objectMapper.writeValue(res.getWriter(), ApiResponse.error("Vui lòng đăng nhập để sử dụng tính năng này"));
                })
                .accessDeniedHandler((req, res, deniedEx) -> {
                    res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    res.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    res.setCharacterEncoding("UTF-8");
                    objectMapper.writeValue(res.getWriter(), ApiResponse.error("Bạn không có quyền truy cập chức năng này"));
                })
            )
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                // Docs, Health, H2
                .requestMatchers("/", "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**",
                        "/h2-console/**", "/actuator/**", "/api/health").permitAll()
                // Auth public (SRS 2.8, 2.9, 1.3.14)
                .requestMatchers("/api/auth/register", "/api/auth/login",
                        "/api/auth/forgot-password", "/api/auth/reset-password").permitAll()
                // Authenticated student schedule registrations & online class payment
                .requestMatchers("/api/schedules/my", "/api/schedules/*/register", "/api/schedules/*/pay").authenticated()
                // Public Website & CMS (SRS 2.1, 2.2, 2.3, 2.6, 2.7, 2.10)
                .requestMatchers(HttpMethod.GET,
                        "/api/site/**",
                        "/api/posts/**",
                        "/api/instructors/**",
                        "/api/classes/**",
                        "/api/schedules/**",
                        "/api/promotions/active",
                        "/api/promotions/preview",
                        "/api/courses",
                        "/api/courses/*",
                        "/api/courses/*/reviews",
                        "/uploads/**").permitAll()
                // Public Lead Forms (SRS 2.4, 2.5, 2.7, 1.3.9)
                .requestMatchers(HttpMethod.POST,
                        "/api/leads/consultation",
                        "/api/free-courses/7-days/register",
                        "/api/contacts",
                        "/api/recruitment/apply").permitAll()
                // Public Customer Chatbot AI (optional JWT handled by JwtAuthenticationFilter)
                .requestMatchers(HttpMethod.GET,
                        "/api/chatbot/suggestions",
                        "/api/chatbot/sessions/*").permitAll()
                .requestMatchers(HttpMethod.POST,
                        "/api/chatbot/message",
                        "/api/chatbot/lead").permitAll()
                // Omnichannel Webhooks (Facebook Messenger & Zalo OA)
                .requestMatchers("/api/webhooks/**").permitAll()
                // Online payment gateway callback/return
                .requestMatchers("/api/payments/gateway/callback", "/api/payments/gateway/return").permitAll()
                // Strict role-based admin separation enforced both here and via @PreAuthorize (SRS 1.4.1)
                .requestMatchers("/api/admin/**").authenticated()
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
            .addFilterAfter(requestLoggingFilter, JwtAuthenticationFilter.class);

        return http.build();
    }
}
