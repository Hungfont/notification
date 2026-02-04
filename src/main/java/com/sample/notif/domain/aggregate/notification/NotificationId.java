package com.sample.notif.domain.aggregate.notification;

import java.util.Objects;
import java.util.UUID;

public record NotificationId(String value) {

    public NotificationId {
        Objects.requireNonNull(value, "NotificationId cannot be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("NotificationId cannot be blank");
        }
    }

    public static NotificationId generate() {
        return new NotificationId(UUID.randomUUID().toString());
    }

    public static NotificationId of(String value) {
        return new NotificationId(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
