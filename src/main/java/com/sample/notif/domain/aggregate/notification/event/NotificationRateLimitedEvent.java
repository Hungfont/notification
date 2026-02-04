package com.sample.notif.domain.aggregate.notification.event;

import com.sample.notif.domain.aggregate.notification.NotificationId;
import com.sample.notif.domain.shared.event.DomainEvent;

import java.time.Instant;

public record NotificationRateLimitedEvent(
        NotificationId notificationId,
        String reason,
        Instant occurredAt
) implements DomainEvent {

    @Override
    public String getEventType() {
        return "notification.rate_limited";
    }

    @Override
    public String getAggregateId() {
        return notificationId.value();
    }
}
