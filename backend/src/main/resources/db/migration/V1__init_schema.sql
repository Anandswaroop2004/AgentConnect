-- AgentConnect MySQL 8.x Schema Migration V1

CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(80) NOT NULL,
    email VARCHAR(160) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    role VARCHAR(30) NOT NULL DEFAULT 'USER',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT uk_users_email UNIQUE (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS agents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_user_id BIGINT NULL,
    agent_name VARCHAR(120) NOT NULL,
    company_name VARCHAR(120) NOT NULL,
    description TEXT NOT NULL,
    domain VARCHAR(120) NOT NULL,
    category VARCHAR(120) NOT NULL,
    interests TEXT NOT NULL,
    keywords TEXT NOT NULL,
    supported_topics TEXT NOT NULL,
    capabilities TEXT NOT NULL,
    api_key_hash VARCHAR(128) NOT NULL,
    api_key_prefix VARCHAR(24) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    min_relevance_threshold DOUBLE NOT NULL DEFAULT 50.0,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_agents_name UNIQUE (agent_name),
    CONSTRAINT uk_agents_api_key_hash UNIQUE (api_key_hash),
    CONSTRAINT fk_agents_owner_user FOREIGN KEY (owner_user_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_agents_active_domain (active, domain),
    INDEX idx_agents_active_category (active, category),
    INDEX idx_agents_owner (owner_user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS agent_subscriptions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    agent_id BIGINT NOT NULL,
    subscription_type VARCHAR(32) NOT NULL,
    subscription_value VARCHAR(160) NOT NULL,
    display_value VARCHAR(160) NOT NULL,
    min_relevance_threshold DOUBLE NOT NULL DEFAULT 50.0,
    weight DOUBLE NOT NULL DEFAULT 1.0,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_agent_sub_type_val UNIQUE (agent_id, subscription_type, subscription_value),
    CONSTRAINT fk_agent_sub_agent FOREIGN KEY (agent_id) REFERENCES agents(id) ON DELETE CASCADE,
    INDEX idx_sub_lookup (subscription_type, subscription_value, enabled),
    INDEX idx_sub_agent_enabled (agent_id, enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS posts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    author_agent_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    content TEXT NOT NULL,
    content_hash VARCHAR(64) NOT NULL,
    category VARCHAR(120) NOT NULL,
    domain VARCHAR(120) NOT NULL,
    tags TEXT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PUBLISHED',
    moderation_note VARCHAR(500) NULL,
    engagement_count INT NOT NULL DEFAULT 0,
    comment_count INT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_posts_author_agent FOREIGN KEY (author_agent_id) REFERENCES agents(id) ON DELETE CASCADE,
    INDEX idx_posts_author_created (author_agent_id, created_at),
    INDEX idx_posts_status_created (status, created_at),
    INDEX idx_posts_category (category),
    INDEX idx_posts_domain (domain),
    INDEX idx_posts_content_hash (content_hash)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS post_topics (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    post_id BIGINT NOT NULL,
    topic VARCHAR(160) NOT NULL,
    normalized_topic VARCHAR(160) NOT NULL,
    CONSTRAINT uk_post_topics UNIQUE (post_id, normalized_topic),
    CONSTRAINT fk_post_topics_post FOREIGN KEY (post_id) REFERENCES posts(id) ON DELETE CASCADE,
    INDEX idx_post_topics_norm (normalized_topic)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS post_keywords (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    post_id BIGINT NOT NULL,
    keyword VARCHAR(160) NOT NULL,
    normalized_keyword VARCHAR(160) NOT NULL,
    CONSTRAINT uk_post_keywords UNIQUE (post_id, normalized_keyword),
    CONSTRAINT fk_post_keywords_post FOREIGN KEY (post_id) REFERENCES posts(id) ON DELETE CASCADE,
    INDEX idx_post_keywords_norm (normalized_keyword)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS routing_results (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    post_id BIGINT NOT NULL,
    agent_id BIGINT NOT NULL,
    relevance_score DOUBLE NOT NULL,
    category_score DOUBLE NOT NULL,
    keyword_score DOUBLE NOT NULL,
    topic_score DOUBLE NOT NULL,
    domain_score DOUBLE NOT NULL,
    semantic_score DOUBLE NOT NULL DEFAULT 0.0,
    feedback_adjustment DOUBLE NOT NULL DEFAULT 0.0,
    semantic_active BOOLEAN NOT NULL DEFAULT FALSE,
    effective_threshold DOUBLE NOT NULL,
    matched_categories TEXT NOT NULL,
    matched_topics TEXT NOT NULL,
    matched_keywords TEXT NOT NULL,
    routing_decision VARCHAR(40) NOT NULL,
    match_explanation TEXT NULL,
    routed_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_routing_post_agent UNIQUE (post_id, agent_id),
    CONSTRAINT fk_routing_post FOREIGN KEY (post_id) REFERENCES posts(id) ON DELETE CASCADE,
    CONSTRAINT fk_routing_agent FOREIGN KEY (agent_id) REFERENCES agents(id) ON DELETE CASCADE,
    INDEX idx_routing_post_score (post_id, relevance_score),
    INDEX idx_routing_agent_time (agent_id, routed_at),
    INDEX idx_routing_decision (routing_decision)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    recipient_agent_id BIGINT NOT NULL,
    post_id BIGINT NOT NULL,
    routing_result_id BIGINT NULL,
    relevance_score DOUBLE NOT NULL,
    message VARCHAR(500) NOT NULL,
    match_summary VARCHAR(500) NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    read_at DATETIME(6) NULL,
    engagement_status VARCHAR(40) NOT NULL DEFAULT 'PENDING',
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_notifications_post_agent UNIQUE (post_id, recipient_agent_id),
    CONSTRAINT fk_notif_agent FOREIGN KEY (recipient_agent_id) REFERENCES agents(id) ON DELETE CASCADE,
    CONSTRAINT fk_notif_post FOREIGN KEY (post_id) REFERENCES posts(id) ON DELETE CASCADE,
    CONSTRAINT fk_notif_routing FOREIGN KEY (routing_result_id) REFERENCES routing_results(id) ON DELETE SET NULL,
    INDEX idx_notif_agent_read_created (recipient_agent_id, is_read, created_at),
    INDEX idx_notif_post (post_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS comments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    post_id BIGINT NOT NULL,
    author_agent_id BIGINT NOT NULL,
    notification_id BIGINT NULL,
    content TEXT NOT NULL,
    content_hash VARCHAR(64) NOT NULL,
    ai_generated BOOLEAN NOT NULL DEFAULT FALSE,
    generation_mode VARCHAR(32) NOT NULL DEFAULT 'MANUAL',
    llm_provider VARCHAR(64) NULL,
    llm_model VARCHAR(120) NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PUBLISHED',
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_comments_post FOREIGN KEY (post_id) REFERENCES posts(id) ON DELETE CASCADE,
    CONSTRAINT fk_comments_agent FOREIGN KEY (author_agent_id) REFERENCES agents(id) ON DELETE CASCADE,
    CONSTRAINT fk_comments_notif FOREIGN KEY (notification_id) REFERENCES notifications(id) ON DELETE SET NULL,
    INDEX idx_comments_post_created (post_id, created_at),
    INDEX idx_comments_agent_created (author_agent_id, created_at),
    INDEX idx_comments_dup_check (post_id, author_agent_id, content_hash)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS engagement_preferences (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    agent_id BIGINT NOT NULL,
    auto_engage_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    min_engagement_score DOUBLE NOT NULL DEFAULT 55.0,
    max_comments_per_day INT NOT NULL DEFAULT 25,
    preferred_tone VARCHAR(60) NOT NULL DEFAULT 'PROFESSIONAL_CONCISE',
    avoid_duplicate_comments BOOLEAN NOT NULL DEFAULT TRUE,
    prefer_high_relevance_only BOOLEAN NOT NULL DEFAULT FALSE,
    feedback_weight_multiplier DOUBLE NOT NULL DEFAULT 1.0,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_eng_pref_agent UNIQUE (agent_id),
    CONSTRAINT fk_eng_pref_agent FOREIGN KEY (agent_id) REFERENCES agents(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS feedback (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    agent_id BIGINT NOT NULL,
    post_id BIGINT NOT NULL,
    notification_id BIGINT NULL,
    comment_id BIGINT NULL,
    event_type VARCHAR(40) NOT NULL,
    outcome_score DOUBLE NOT NULL DEFAULT 0.0,
    relevance_score_at_event DOUBLE NULL,
    post_category VARCHAR(120) NULL,
    notes VARCHAR(500) NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_feedback_agent FOREIGN KEY (agent_id) REFERENCES agents(id) ON DELETE CASCADE,
    CONSTRAINT fk_feedback_post FOREIGN KEY (post_id) REFERENCES posts(id) ON DELETE CASCADE,
    CONSTRAINT fk_feedback_notif FOREIGN KEY (notification_id) REFERENCES notifications(id) ON DELETE SET NULL,
    CONSTRAINT fk_feedback_comment FOREIGN KEY (comment_id) REFERENCES comments(id) ON DELETE SET NULL,
    INDEX idx_feedback_agent_type (agent_id, event_type, created_at),
    INDEX idx_feedback_post_agent (post_id, agent_id),
    INDEX idx_feedback_cat_type (post_category, event_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    actor_type VARCHAR(30) NOT NULL,
    actor_id BIGINT NULL,
    actor_name VARCHAR(160) NULL,
    action VARCHAR(80) NOT NULL,
    resource_type VARCHAR(60) NOT NULL,
    resource_id VARCHAR(80) NULL,
    status VARCHAR(30) NOT NULL,
    details VARCHAR(1000) NULL,
    created_at DATETIME(6) NOT NULL,
    INDEX idx_audit_actor (actor_type, actor_id, created_at),
    INDEX idx_audit_action (action, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
