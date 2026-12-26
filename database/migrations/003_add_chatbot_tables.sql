-- ============================================================================
-- Migration 003: Chatbot AI Hybrid (Customer AI + Admin Copilot + FAQ KB)
-- Branch: feature/Kiet-tech-chatbot
-- ============================================================================

CREATE TABLE IF NOT EXISTS chat_sessions (
    id BIGSERIAL PRIMARY KEY,
    session_token VARCHAR(64) NOT NULL UNIQUE,
    assistant_mode VARCHAR(20) NOT NULL DEFAULT 'CUSTOMER', -- CUSTOMER, ADMIN
    user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    actor_role VARCHAR(40),
    visitor_name VARCHAR(120),
    visitor_contact VARCHAR(160),
    channel VARCHAR(30) NOT NULL DEFAULT 'WEB_WIDGET',
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN', -- OPEN, LEAD_CAPTURED, CLOSED
    lead_id BIGINT REFERENCES leads(id) ON DELETE SET NULL,
    message_count INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_message_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS chat_messages (
    id BIGSERIAL PRIMARY KEY,
    session_id BIGINT NOT NULL REFERENCES chat_sessions(id) ON DELETE CASCADE,
    sender VARCHAR(20) NOT NULL, -- USER, BOT
    content TEXT NOT NULL,
    intent VARCHAR(50),
    response_source VARCHAR(30), -- GEMINI_AI, DB_KNOWLEDGE_ENGINE, SYSTEM
    suggested_items_json TEXT,
    latency_ms INT DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS chatbot_faqs (
    id BIGSERIAL PRIMARY KEY,
    category VARCHAR(40) NOT NULL DEFAULT 'GENERAL',
    question VARCHAR(300) NOT NULL,
    keywords VARCHAR(500),
    answer TEXT NOT NULL,
    action_label VARCHAR(120),
    action_url VARCHAR(255),
    priority INT NOT NULL DEFAULT 10,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_chat_sessions_token ON chat_sessions(session_token);
CREATE INDEX IF NOT EXISTS idx_chat_sessions_mode_last ON chat_sessions(assistant_mode, last_message_at DESC);
CREATE INDEX IF NOT EXISTS idx_chat_sessions_user_id ON chat_sessions(user_id);
CREATE INDEX IF NOT EXISTS idx_chat_messages_session_created ON chat_messages(session_id, created_at ASC);
CREATE INDEX IF NOT EXISTS idx_chatbot_faqs_active_priority ON chatbot_faqs(active, priority ASC);
