package com.sample.notif.domain.aggregate.notification.event;

import com.sample.notif.domain.aggregate.notification.NotificationId;
import com.sample.notif.domain.shared.event.DomainEvent;

import java.time.Instant;

public record NotificationProcessingStartedEvent(
        NotificationId notificationId,
        Instant occurredAt
) implements DomainEvent {

    @Override
    public String getEventType() {
        return "notification.processing_started";
    }

    @Override
    public String getAggregateId() {
        return notificationId.value();
    }
}
