package com.sample.notif.domain.aggregate.notification;

import java.util.Objects;

public record RecipientId(String value) {

    public RecipientId {
        Objects.requireNonNull(value, "RecipientId cannot be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("RecipientId cannot be blank");
        }
    }

    public static RecipientId of(String value) {
        return new RecipientId(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
