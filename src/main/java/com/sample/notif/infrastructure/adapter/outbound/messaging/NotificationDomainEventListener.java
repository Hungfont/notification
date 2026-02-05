package com.sample.notif.infrastructure.adapter.outbound.messaging;

import com.sample.notif.domain.aggregate.notification.event.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;

/**
 * Event listener for notification domain events.
 * Handles cross-cutting concerns like auditing, metrics, and notifications.
 * 
 * Configured via @ConditionalOnProperty in FeatureAutoConfiguration.
 */
public class NotificationDomainEventListener {
    
    private static final Logger log = LoggerFactory.getLogger(NotificationDomainEventListener.class);
    
    @EventListener
    @Async
    public void onNotificationCreated(NotificationCreatedEvent event) {
        log.info("Notification created: {} via {} for recipient: {}",
            event.notificationId().value(),
            event.channel(),
            event.recipientId().value());
        
        // TODO: Record metrics, update dashboards, etc.
    }
    
    @EventListener
    @Async
    public void onNotificationSent(NotificationSentEvent event) {
        log.info("Notification sent: {} with external ID: {}",
            event.notificationId().value(),
            event.externalId());
        
        // TODO: Update delivery tracking, trigger webhooks, etc.
    }
    
    @EventListener
    @Async
    public void onNotificationDelivered(NotificationDeliveredEvent event) {
        log.info("Notification delivered: {}",
            event.notificationId().value());
        
        // TODO: Update success metrics, notify integrations, etc.
    }
    
    @EventListener
    @Async
    public void onNotificationFailed(NotificationFailedEvent event) {
        log.warn("Notification failed: {} - Reason: {} (Retry: {})",
            event.notificationId().value(),
            event.reason(),
            event.retryCount());
        
        // TODO: Alert on critical failures, update failure metrics, etc.
    }
    
    @EventListener
    @Async
    public void onNotificationRateLimited(NotificationRateLimitedEvent event) {
        log.warn("Notification rate limited: {} - Reason: {}",
            event.notificationId().value(),
            event.reason());
        
        // TODO: Track rate limit hits for monitoring
    }
    
    @EventListener
    @Async
    public void onNotificationCancelled(NotificationCancelledEvent event) {
        log.info("Notification cancelled: {} - Reason: {}",
            event.notificationId().value(),
            event.reason());
    }
    
    @EventListener
    @Async
    public void onNotificationValidationFailed(NotificationValidationFailedEvent event) {
        log.warn("Notification validation failed: {} - Errors: {}",
            event.notificationId().value(),
            String.join(", ", event.validationErrors()));
    }
}

