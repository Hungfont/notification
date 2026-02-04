-- Initial Schema for Notification System
-- Run this script to create the database schema

-- System Configuration Table (for DatabaseConfigSource)
CREATE TABLE IF NOT EXISTS system_config (
    id VARCHAR(36) PRIMARY KEY,
    config_key VARCHAR(255) NOT NULL UNIQUE,
    config_value TEXT,
    description VARCHAR(500),
    active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP
);

CREATE INDEX idx_system_config_key ON system_config(config_key);
CREATE INDEX idx_system_config_active ON system_config(active);

-- Insert default configurations
INSERT INTO system_config (id, config_key, config_value, description, active) VALUES
    ('1', 'notification.ratelimit.email.limit', '100', 'Email rate limit per hour', true),
    ('2', 'notification.ratelimit.sms.limit', '50', 'SMS rate limit per hour', true),
    ('3', 'notification.ratelimit.push.limit', '200', 'Push notification rate limit per hour', true);
