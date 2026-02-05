package com.sample.notif.infrastructure.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for notification features.
 * Uses @ConfigurationProperties for type-safe configuration binding.
 * Default values are defined in application.properties file.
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
        boolean enabled
    ) {}
    
    /**
     * Event Bus feature configuration.
     */
    public record EventBusProperties(
        boolean enabled,
        boolean async
    ) {}
    
    /**
     * Scheduler feature configuration.
     */
    public record SchedulerProperties(
        boolean enabled,
        int batchSize,
        long pendingDelay,
        long scheduledDelay
    ) {}
}
