package com.sample.notif.domain.shared.enums;

public enum NotificationStatus {
    PENDING("pending", "Notification is queued for processing"),
    PROCESSING("processing", "Notification is being processed"),
    SENT("sent", "Notification was sent successfully"),
    DELIVERED("delivered", "Notification was delivered to recipient"),
    FAILED("failed", "Notification delivery failed"),
    CANCELLED("cancelled", "Notification was cancelled"),
    RATE_LIMITED("rate_limited", "Notification was rate limited"),
    INVALID("invalid", "Notification failed validation");

    private final String code;
    private final String description;

    NotificationStatus(String code, String description) {
        this.code = code;
        this.description = description;
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    public boolean isTerminal() {
        return this == SENT || this == DELIVERED || this == FAILED || 
               this == CANCELLED || this == INVALID;
    }
}
