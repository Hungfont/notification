package com.sample.notif.domain.shared.enums;

public enum NotificationPriority {
    LOW(1, "Low priority - can be delayed"),
    NORMAL(2, "Normal priority - standard processing"),
    HIGH(3, "High priority - processed before normal"),
    CRITICAL(4, "Critical - immediate processing required");

    private final int level;
    private final String description;

    NotificationPriority(int level, String description) {
        this.level = level;
        this.description = description;
    }

    public int getLevel() {
        return level;
    }

    public String getDescription() {
        return description;
    }

    public boolean isHigherThan(NotificationPriority other) {
        return this.level > other.level;
    }
}
