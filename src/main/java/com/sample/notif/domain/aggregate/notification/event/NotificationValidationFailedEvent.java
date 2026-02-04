package com.sample.notif.domain.aggregate.notification.event;

import com.sample.notif.domain.aggregate.notification.NotificationId;
import com.sample.notif.domain.shared.event.DomainEvent;

import java.time.Instant;
import java.util.List;

public record NotificationValidationFailedEvent(
        NotificationId notificationId,
        List<String> validationErrors,
        Instant occurredAt
) implements DomainEvent {

    public NotificationValidationFailedEvent(NotificationId notificationId, String error, Instant occurredAt) {
        this(notificationId, List.of(error), occurredAt);
    }

    @Override
    public String getEventType() {
        return "notification.validation_failed";
    }

    @Override
    public String getAggregateId() {
        return notificationId.value();
    }
}
