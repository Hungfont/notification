package com.sample.notif.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Configuration properties for notification features.
 * Uses @ConfigurationProperties for type-safe configuration binding.
 */
@ConfigurationProperties(prefix = "notification.feature")
public record NotificationFeatureProperties(
    RestApiProperties restApi,
    EventBusProperties eventBus,
    SchedulerProperties scheduler
) {
    
    /**
     * REST API feature configuration.
     */
    public record RestApiProperties(
        @DefaultValue("true") boolean enabled
    ) {}
    
    /**
     * Event Bus feature configuration.
     */
    public record EventBusProperties(
        @DefaultValue("true") boolean enabled,
        @DefaultValue("true") boolean async
    ) {}
    
    /**
     * Scheduler feature configuration.
     */
    public record SchedulerProperties(
        @DefaultValue("true") boolean enabled,
        @DefaultValue("50") int batchSize,
        @DefaultValue("5000") long pendingDelay,
        @DefaultValue("60000") long scheduledDelay
    ) {}
}
