# Kiến trúc hệ thống – ZenFlow Yoga Studio

```mermaid
flowchart LR
    FE["Frontend (HTML5 + CSS3 + Vanilla JS)"] -->|REST JSON + JWT| BE["Backend Java 17 (Spring Boot 3)"]
    MSG["Facebook Messenger / Zalo OA"] -->|Webhook JSON| BE
    BE -->|Spring Data JPA| PG[("PostgreSQL 14+")]
    BE -->|HTTPS + PII Anonymized| GEM["Google Gemini API"]
    BE -.->|Fallback khi chưa có key| DBBOT["DB-Grounded Advisor"]
```

## Lớp cấu trúc Backend (`com.yogastudio`)
- `config/`: `SecurityConfig`, `CorsConfig`, `AppProperties`
- `middlewares/`: `JwtService`, `JwtAuthenticationFilter`, `GlobalExceptionHandler`
- `modules/`: `auth`, `packages`, `promotions`, `memberships`, `classes`, `registrations`, `cart`, `payments`, `notifications`, `dashboard`, `admin`, `ai_chat`
- `services/gemini/`: `GeminiClientService` (nạp prompt từ `resources/prompts/`, ẩn danh SĐT/Email, kiểm tra câu hỏi bệnh lý/khiếu nại để chuyển nhân viên, cache câu trả lời)
