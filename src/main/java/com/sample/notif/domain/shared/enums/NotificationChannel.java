package com.sample.notif.domain.shared.enums;

public enum NotificationChannel {
    EMAIL("email", "Email Notification"),
    SMS("sms", "SMS Notification"),
    PUSH("push", "Push Notification"),
    ZALO("zalo", "Zalo Notification"),
    IN_APP("in_app", "In-App Notification");

    private final String code;
    private final String description;

    NotificationChannel(String code, String description) {
        this.code = code;
        this.description = description;
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    public static NotificationChannel fromCode(String code) {
        for (NotificationChannel channel : values()) {
            if (channel.code.equalsIgnoreCase(code)) {
                return channel;
            }
        }
        throw new IllegalArgumentException("Unknown notification channel: " + code);
    }
}
