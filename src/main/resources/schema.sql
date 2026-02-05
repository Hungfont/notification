-- ====================================
-- Notification System - MySQL Schema
-- ====================================
-- Run this script to create the database schema

-- Create database (optional - run manually if needed)
-- CREATE DATABASE IF NOT EXISTS notification DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
-- USE notification;

-- ====================================
-- Notification Templates Table
-- ====================================
CREATE TABLE IF NOT EXISTS notification_templates (
    id VARCHAR(36) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    code VARCHAR(100) UNIQUE,
    description VARCHAR(500),
    channel VARCHAR(20) NOT NULL,
    subject VARCHAR(500),
    body_template TEXT NOT NULL,
    locale VARCHAR(10) DEFAULT 'en',
    engine VARCHAR(50) DEFAULT 'thymeleaf',
    active BOOLEAN DEFAULT TRUE,
    version INT DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NULL ON UPDATE CURRENT_TIMESTAMP,
    jpa_version BIGINT DEFAULT 0,
    INDEX idx_templates_channel (channel),
    INDEX idx_templates_code (code),
    INDEX idx_templates_active (active),
    INDEX idx_templates_locale (locale)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ====================================
-- Notifications Table
-- ====================================
CREATE TABLE IF NOT EXISTS notifications (
    id VARCHAR(36) PRIMARY KEY,
    channel VARCHAR(20) NOT NULL,
    recipient_id VARCHAR(100) NOT NULL,
    recipient_address VARCHAR(255) NOT NULL,
    subject VARCHAR(500),
    body TEXT NOT NULL,
    template_name VARCHAR(100),
    status VARCHAR(20) NOT NULL,
    priority VARCHAR(20) NOT NULL,
    external_id VARCHAR(255),
    retry_count INT DEFAULT 0,
    last_error VARCHAR(1000),
    scheduled_at TIMESTAMP NULL,
    sent_at TIMESTAMP NULL,
    delivered_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NULL ON UPDATE CURRENT_TIMESTAMP,
    version BIGINT DEFAULT 0,
    INDEX idx_notifications_status (status),
    INDEX idx_notifications_channel (channel),
    INDEX idx_notifications_recipient (recipient_id),
    INDEX idx_notifications_scheduled (scheduled_at),
    INDEX idx_notifications_created (created_at),
    INDEX idx_notifications_status_scheduled (status, scheduled_at),
    INDEX idx_notifications_status_retry (status, retry_count)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ====================================
-- Notification Metadata Table (for ElementCollection)
-- ====================================
CREATE TABLE IF NOT EXISTS notification_metadata (
    notification_id VARCHAR(36) NOT NULL,
    meta_key VARCHAR(255) NOT NULL,
    meta_value VARCHAR(1000),
    PRIMARY KEY (notification_id, meta_key),
    CONSTRAINT fk_metadata_notification 
        FOREIGN KEY (notification_id) 
        REFERENCES notifications(id) 
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ====================================
-- System Configuration Table (for DatabaseConfigRepository)
-- ====================================
CREATE TABLE IF NOT EXISTS notification_config (
    id VARCHAR(36) PRIMARY KEY,
    config_key VARCHAR(255) NOT NULL UNIQUE,
    config_value TEXT,
    description VARCHAR(500),
    active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NULL ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_config_key (config_key),
    INDEX idx_config_active (active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ====================================
-- Audit/Event Log Table (optional)
-- ====================================
CREATE TABLE IF NOT EXISTS notification_events (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    notification_id VARCHAR(36) NOT NULL,
    event_type VARCHAR(50) NOT NULL,
    event_data TEXT,
    occurred_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_events_notification (notification_id),
    INDEX idx_events_type (event_type),
    INDEX idx_events_occurred (occurred_at),
    CONSTRAINT fk_events_notification 
        FOREIGN KEY (notification_id) 
        REFERENCES notifications(id) 
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
