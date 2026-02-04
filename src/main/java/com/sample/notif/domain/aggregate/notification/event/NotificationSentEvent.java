package com.sample.notif.domain.aggregate.notification.event;

import com.sample.notif.domain.aggregate.notification.NotificationId;
import com.sample.notif.domain.aggregate.notification.RecipientId;
import com.sample.notif.domain.shared.enums.NotificationChannel;
import com.sample.notif.domain.shared.event.DomainEvent;

import java.time.Instant;

public record NotificationSentEvent(
        NotificationId notificationId,
        RecipientId recipientId,
        NotificationChannel channel,
        String externalId,
        Instant occurredAt
) implements DomainEvent {

    @Override
    public String getEventType() {
        return "notification.sent";
    }

    @Override
    public String getAggregateId() {
        return notificationId.value();
    }
}
