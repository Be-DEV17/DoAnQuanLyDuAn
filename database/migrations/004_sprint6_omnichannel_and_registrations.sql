-- Migration 004: Omnichannel Webhooks (Messenger & Zalo OA), Centralized Class Registrations,
-- Package Session Tracking & Automated Class Reminders

ALTER TABLE chat_sessions
    ADD COLUMN IF NOT EXISTS external_user_id VARCHAR(120),
    ADD COLUMN IF NOT EXISTS handoff_requested BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS assigned_staff_id BIGINT;

CREATE INDEX IF NOT EXISTS idx_chat_sessions_channel_ext
    ON chat_sessions (channel, external_user_id);

ALTER TABLE class_registrations
    ADD COLUMN IF NOT EXISTS source_channel VARCHAR(30) NOT NULL DEFAULT 'WEB',
    ADD COLUMN IF NOT EXISTS chat_session_id BIGINT,
    ADD COLUMN IF NOT EXISTS registered_by_user_id BIGINT,
    ADD COLUMN IF NOT EXISTS reminder_sent_at TIMESTAMP,
    ADD COLUMN IF NOT EXISTS note VARCHAR(300);

CREATE INDEX IF NOT EXISTS idx_class_registrations_channel_status
    ON class_registrations (source_channel, status);

ALTER TABLE course_enrollments
    ADD COLUMN IF NOT EXISTS total_sessions INTEGER,
    ADD COLUMN IF NOT EXISTS used_sessions INTEGER NOT NULL DEFAULT 0;

CREATE TABLE IF NOT EXISTS channel_tokens (
    id BIGSERIAL PRIMARY KEY,
    channel VARCHAR(30) NOT NULL UNIQUE,
    access_token TEXT,
    refresh_token TEXT,
    expires_at TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS social_channel_links (
    id BIGSERIAL PRIMARY KEY,
    config_key VARCHAR(40) NOT NULL UNIQUE,
    facebook_url VARCHAR(500),
    zalo_url VARCHAR(500),
    facebook_label VARCHAR(120),
    zalo_label VARCHAR(120),
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
