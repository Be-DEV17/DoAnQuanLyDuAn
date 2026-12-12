-- =====================================================================
-- YOGA PLATFORM BACKEND — DATABASE SCHEMA (SRS v1.1 — 100% ALIGNED)
-- 21 Tables covering SRS Section 1.3 & Section 2 (2.1 - 2.18)
-- =====================================================================

-- 1. Roles (7 authenticated SRS roles: STUDENT, INSTRUCTOR, CONSULTANT, CONTENT_EDITOR, COURSE_MANAGER, ACCOUNTANT, ADMIN)
CREATE TABLE IF NOT EXISTS roles (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(80) NOT NULL,
    description VARCHAR(255)
);

-- 2. Permissions
CREATE TABLE IF NOT EXISTS permissions (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(60) NOT NULL UNIQUE,
    description VARCHAR(255)
);

-- 3. Role-Permissions
CREATE TABLE IF NOT EXISTS role_permissions (
    role_id BIGINT NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id BIGINT NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

-- 4. Users (SRS 2.8, 2.9, 1.3.27)
CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    phone VARCHAR(20),
    avatar_url VARCHAR(500),
    role_id BIGINT NOT NULL REFERENCES roles(id),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    failed_login_attempts INT NOT NULL DEFAULT 0,
    locked_until TIMESTAMP,
    reset_token VARCHAR(100),
    reset_expires TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 5. Revoked Tokens (SRS 2.9 logout session invalidation)
CREATE TABLE IF NOT EXISTS revoked_tokens (
    id BIGSERIAL PRIMARY KEY,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL,
    revoked_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 6. Audit Logs (SRS 2.13, 2.17, 2.18, 1.3.27)
CREATE TABLE IF NOT EXISTS audit_logs (
    id BIGSERIAL PRIMARY KEY,
    actor_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    actor_email VARCHAR(150),
    actor_role VARCHAR(30),
    action VARCHAR(80) NOT NULL,
    entity_type VARCHAR(60) NOT NULL,
    entity_id VARCHAR(60),
    summary VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 7. Site Contents / CMS Pages (SRS 1.3.1, 1.3.5, 1.3.8, 1.3.9, 2.1, 2.7, 2.17)
CREATE TABLE IF NOT EXISTS site_contents (
    id BIGSERIAL PRIMARY KEY,
    page_key VARCHAR(80) NOT NULL UNIQUE,
    section_type VARCHAR(40) NOT NULL, -- HOME, ABOUT, VISION_MISSION, FOUNDER, HISTORY, SERVICE, COMMUNITY, RECRUITMENT, CONTACT_INFO
    title VARCHAR(200) NOT NULL,
    summary TEXT,
    content TEXT NOT NULL,
    media_url VARCHAR(500),
    extra_metadata TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT', -- DRAFT, PUBLISHED, HIDDEN
    sort_order INT NOT NULL DEFAULT 0,
    version BIGINT NOT NULL DEFAULT 0,
    updated_by BIGINT REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 8. Blog Posts & Public Videos (SRS 1.3.7, 2.6, 2.17)
CREATE TABLE IF NOT EXISTS blog_posts (
    id BIGSERIAL PRIMARY KEY,
    slug VARCHAR(160) NOT NULL UNIQUE,
    title VARCHAR(220) NOT NULL,
    category VARCHAR(40) NOT NULL, -- BLOG_YOGA, NGHE_THUAT_SONG, SUC_KHOE_CONG_DONG, VIDEO_PUBLIC, NEWS
    summary TEXT,
    content TEXT NOT NULL,
    thumbnail_url VARCHAR(500),
    video_url VARCHAR(500),
    fallback_video_url VARCHAR(500),
    author_name VARCHAR(120) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT', -- DRAFT, PUBLISHED, HIDDEN
    published_at TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    updated_by BIGINT REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 9. Instructors (SRS 1.3.2, 2.1, 2.2, 2.10)
CREATE TABLE IF NOT EXISTS instructors (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    full_name VARCHAR(120) NOT NULL,
    title VARCHAR(120),
    level VARCHAR(60), -- MASTER, SENIOR_TRAINER, CERTIFIED_INSTRUCTOR
    specialty VARCHAR(200) NOT NULL,
    experience_years INT NOT NULL DEFAULT 1,
    bio TEXT,
    avatar_url VARCHAR(500),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 10. Direct Yoga Classes (SRS 1.3.3, 2.2, 2.17)
CREATE TABLE IF NOT EXISTS yoga_classes (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    name VARCHAR(160) NOT NULL,
    category VARCHAR(60) NOT NULL, -- YOGA_CO_BAN, LOP_THUONG_XUYEN, CHUYEN_DE, TRI_LIEU, NANG_CAO, DAO_TAO_HLV
    level VARCHAR(40) NOT NULL,
    target_audience VARCHAR(255),
    learning_format VARCHAR(40) NOT NULL DEFAULT 'OFFLINE', -- OFFLINE, HYBRID
    duration_minutes INT NOT NULL DEFAULT 60,
    fee NUMERIC(12,2),
    contact_for_price BOOLEAN NOT NULL DEFAULT FALSE,
    description TEXT,
    content TEXT,
    instructor_id BIGINT REFERENCES instructors(id) ON DELETE SET NULL,
    publish_status VARCHAR(30) NOT NULL DEFAULT 'PUBLISHED', -- DRAFT, PUBLISHED, CLOSED_ENROLLMENT
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 11. Class Schedules / Opening Schedules (SRS 1.3.4, 2.3)
CREATE TABLE IF NOT EXISTS class_schedules (
    id BIGSERIAL PRIMARY KEY,
    class_id BIGINT NOT NULL REFERENCES yoga_classes(id) ON DELETE CASCADE,
    instructor_id BIGINT REFERENCES instructors(id) ON DELETE SET NULL,
    schedule_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    location VARCHAR(150) NOT NULL,
    learning_format VARCHAR(40) NOT NULL DEFAULT 'OFFLINE',
    capacity INT NOT NULL DEFAULT 20,
    enrolled_count INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN', -- OPEN, FULL, EXPIRED, CANCELLED
    note VARCHAR(300),
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 12. Online Courses (SRS 1.3.11, 1.3.12, 2.10, 2.17)
CREATE TABLE IF NOT EXISTS online_courses (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    slug VARCHAR(160) NOT NULL UNIQUE,
    title VARCHAR(200) NOT NULL,
    category VARCHAR(50) NOT NULL, -- YOGA_CO_BAN, TRI_LIEU_PHUC_HOI, GIAM_CAN, DAO_TAO_HLV
    instructor_id BIGINT REFERENCES instructors(id) ON DELETE SET NULL,
    summary TEXT,
    description TEXT,
    thumbnail_url VARCHAR(500),
    intro_video_url VARCHAR(500),
    price NUMERIC(12,2),
    sale_price NUMERIC(12,2),
    contact_for_price BOOLEAN NOT NULL DEFAULT FALSE,
    access_type VARCHAR(20) NOT NULL DEFAULT 'LIFETIME', -- LIFETIME, FIXED_DAYS
    access_duration_days INT,
    status VARCHAR(25) NOT NULL DEFAULT 'DRAFT', -- DRAFT, PUBLISHED, DISCONTINUED
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 13. Course Modules (SRS 1.3.23, 2.16)
CREATE TABLE IF NOT EXISTS course_modules (
    id BIGSERIAL PRIMARY KEY,
    course_id BIGINT NOT NULL REFERENCES online_courses(id) ON DELETE CASCADE,
    title VARCHAR(200) NOT NULL,
    sort_order INT NOT NULL DEFAULT 1,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 14. Course Lessons (SRS 1.3.19, 1.3.23, 2.16)
CREATE TABLE IF NOT EXISTS course_lessons (
    id BIGSERIAL PRIMARY KEY,
    module_id BIGINT NOT NULL REFERENCES course_modules(id) ON DELETE CASCADE,
    course_id BIGINT NOT NULL REFERENCES online_courses(id) ON DELETE CASCADE,
    title VARCHAR(200) NOT NULL,
    content TEXT,
    video_url VARCHAR(500),
    duration_seconds INT NOT NULL DEFAULT 600,
    sort_order INT NOT NULL DEFAULT 1,
    preview_free BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(25) NOT NULL DEFAULT 'PUBLISHED', -- DRAFT, PUBLISHED, UNAVAILABLE
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 15. Promotions & Vouchers (SRS 1.3.8, 1.3.25)
CREATE TABLE IF NOT EXISTS promotions (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    title VARCHAR(160) NOT NULL,
    description TEXT,
    discount_type VARCHAR(20) NOT NULL DEFAULT 'PERCENT', -- PERCENT, FIXED
    discount_value NUMERIC(12,2) NOT NULL,
    min_order_amount NUMERIC(12,2) NOT NULL DEFAULT 0,
    max_uses INT,
    used_count INT NOT NULL DEFAULT 0,
    applicable_course_id BIGINT REFERENCES online_courses(id) ON DELETE SET NULL,
    valid_from DATE NOT NULL,
    valid_until DATE NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 16. Leads (Consultation, 7-Day Free Course, Contact, Recruitment) (SRS 2.4, 2.5, 2.7, 1.3.9, 2.18)
CREATE TABLE IF NOT EXISTS leads (
    id BIGSERIAL PRIMARY KEY,
    lead_type VARCHAR(30) NOT NULL, -- CONSULTATION, FREE_7_DAYS, CONTACT, RECRUITMENT
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(150),
    phone VARCHAR(25),
    interest VARCHAR(200),
    message TEXT,
    source VARCHAR(80) NOT NULL DEFAULT 'WEBSITE',
    consent_given BOOLEAN NOT NULL DEFAULT TRUE,
    status VARCHAR(25) NOT NULL DEFAULT 'NEW', -- NEW, CONTACTED, QUALIFIED, CONVERTED, CLOSED
    delivery_status VARCHAR(25) NOT NULL DEFAULT 'NOT_APPLICABLE', -- NOT_APPLICABLE, SCHEDULED, SENT, PENDING_RETRY
    assigned_to BIGINT REFERENCES users(id) ON DELETE SET NULL,
    care_notes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 17. Orders (Online Course Purchase) (SRS 2.11, 2.12, 2.13, 2.18)
CREATE TABLE IF NOT EXISTS orders (
    id BIGSERIAL PRIMARY KEY,
    order_code VARCHAR(50) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    course_id BIGINT NOT NULL REFERENCES online_courses(id),
    course_title_snapshot VARCHAR(200) NOT NULL,
    original_price_snapshot NUMERIC(12,2) NOT NULL,
    effective_price_snapshot NUMERIC(12,2) NOT NULL,
    discount_amount NUMERIC(12,2) NOT NULL DEFAULT 0,
    final_amount NUMERIC(12,2) NOT NULL,
    promotion_code VARCHAR(40),
    payment_method VARCHAR(30), -- ONLINE_GATEWAY, BANK_TRANSFER, CASH
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING', -- PENDING, AWAITING_VERIFICATION, PAID, COMPLETED, FAILED, CANCELLED, REFUNDED
    note VARCHAR(400),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 18. Payments (Online Gateway + Manual Transfer/Cash Verification) (SRS 2.12, 2.13, 2.18)
CREATE TABLE IF NOT EXISTS payments (
    id BIGSERIAL PRIMARY KEY,
    order_id BIGINT NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    amount NUMERIC(12,2) NOT NULL,
    method VARCHAR(30) NOT NULL, -- ONLINE_GATEWAY, BANK_TRANSFER, CASH
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING', -- PENDING, PENDING_VERIFICATION, PAID, REJECTED, FAILED, REFUNDED
    transaction_ref VARCHAR(120) UNIQUE,
    transfer_content VARCHAR(150),
    proof_note VARCHAR(500),
    proof_url VARCHAR(500),
    duplicate_flagged BOOLEAN NOT NULL DEFAULT FALSE,
    verified_by BIGINT REFERENCES users(id) ON DELETE SET NULL,
    verified_at TIMESTAMP,
    verification_note VARCHAR(500),
    paid_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 19. Activation Codes (SRS 1.3.17, 1.3.24, 2.14)
CREATE TABLE IF NOT EXISTS activation_codes (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(60) NOT NULL UNIQUE,
    course_id BIGINT NOT NULL REFERENCES online_courses(id) ON DELETE CASCADE,
    max_uses INT NOT NULL DEFAULT 1,
    used_count INT NOT NULL DEFAULT 0,
    expires_at TIMESTAMP,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_by BIGINT REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 20. Course Enrollments (SRS 2.14, 2.15, 2.16)
CREATE TABLE IF NOT EXISTS course_enrollments (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    course_id BIGINT NOT NULL REFERENCES online_courses(id) ON DELETE CASCADE,
    order_id BIGINT REFERENCES orders(id) ON DELETE SET NULL,
    activation_code_id BIGINT REFERENCES activation_codes(id) ON DELETE SET NULL,
    grant_source VARCHAR(30) NOT NULL, -- ONLINE_PAYMENT, MANUAL_APPROVAL, ACTIVATION_CODE, ADMIN_GRANT
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE', -- ACTIVE, EXPIRED, REVOKED
    granted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP,
    revoked_reason VARCHAR(300),
    progress_percent INT NOT NULL DEFAULT 0,
    UNIQUE (user_id, course_id)
);

-- 21. Lesson Progress (SRS 1.3.20, 2.16)
CREATE TABLE IF NOT EXISTS lesson_progress (
    id BIGSERIAL PRIMARY KEY,
    enrollment_id BIGINT NOT NULL REFERENCES course_enrollments(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    lesson_id BIGINT NOT NULL REFERENCES course_lessons(id) ON DELETE CASCADE,
    watched_seconds INT NOT NULL DEFAULT 0,
    completed BOOLEAN NOT NULL DEFAULT FALSE,
    last_watched_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (user_id, lesson_id)
);

-- 22. Notifications & Email Logs (SRS 2.4, 2.5, 2.14)
CREATE TABLE IF NOT EXISTS notifications (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    type VARCHAR(40) NOT NULL,
    title VARCHAR(180) NOT NULL,
    message TEXT NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS email_logs (
    id BIGSERIAL PRIMARY KEY,
    recipient_email VARCHAR(150) NOT NULL,
    subject VARCHAR(200) NOT NULL,
    body TEXT NOT NULL,
    email_type VARCHAR(40) NOT NULL,
    status VARCHAR(25) NOT NULL DEFAULT 'LOGGED', -- SENT, LOGGED, PENDING_RETRY, FAILED
    error_message VARCHAR(500),
    sent_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 23. Course Reviews (Real user ratings & reviews after purchasing and participating)
CREATE TABLE IF NOT EXISTS course_reviews (
    id BIGSERIAL PRIMARY KEY,
    course_id BIGINT NOT NULL REFERENCES online_courses(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    rating SMALLINT NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (course_id, user_id)
);

-- 24. Cancellation Requests & Prorated Refund History
CREATE TABLE IF NOT EXISTS cancellation_requests (
    id BIGSERIAL PRIMARY KEY,
    enrollment_id BIGINT NOT NULL REFERENCES course_enrollments(id) ON DELETE CASCADE,
    order_id BIGINT REFERENCES orders(id) ON DELETE SET NULL,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    course_id BIGINT NOT NULL REFERENCES online_courses(id) ON DELETE CASCADE,
    reason TEXT,
    total_sessions INT NOT NULL DEFAULT 1,
    used_sessions INT NOT NULL DEFAULT 0,
    paid_amount NUMERIC(12, 2) NOT NULL DEFAULT 0,
    unit_price NUMERIC(12, 2) NOT NULL DEFAULT 0,
    deducted_amount NUMERIC(12, 2) NOT NULL DEFAULT 0,
    refund_amount NUMERIC(12, 2) NOT NULL DEFAULT 0,
    request_status VARCHAR(30) NOT NULL DEFAULT 'PENDING_APPROVAL', -- PENDING_APPROVAL, APPROVED, REJECTED
    refund_status VARCHAR(30) NOT NULL DEFAULT 'PENDING', -- PENDING, REFUNDED, NO_REFUND, REJECTED
    reviewed_by BIGINT REFERENCES users(id) ON DELETE SET NULL,
    reviewed_at TIMESTAMP,
    review_note TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 25. Real Direct Class Schedule Registrations (real enrolled_count + online payment)
CREATE TABLE IF NOT EXISTS class_registrations (
    id BIGSERIAL PRIMARY KEY,
    schedule_id BIGINT NOT NULL REFERENCES class_schedules(id) ON DELETE CASCADE,
    class_id BIGINT NOT NULL REFERENCES yoga_classes(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    order_code VARCHAR(50),
    amount NUMERIC(12, 2) NOT NULL DEFAULT 0,
    discount_amount NUMERIC(12, 2) NOT NULL DEFAULT 0,
    final_amount NUMERIC(12, 2) NOT NULL DEFAULT 0,
    promotion_code VARCHAR(40),
    payment_method VARCHAR(30),
    payment_status VARCHAR(30) NOT NULL DEFAULT 'UNPAID', -- UNPAID, PENDING, PENDING_VERIFICATION, PAID, CANCELLED
    transaction_ref VARCHAR(80),
    proof_note TEXT,
    paid_at TIMESTAMP,
    status VARCHAR(25) NOT NULL DEFAULT 'REGISTERED', -- REGISTERED, CANCELLED
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (schedule_id, user_id)
);
