package com.sample.notif.infrastructure.config.autoconfig;

import com.sample.notif.application.port.inbound.ManageNotificationUseCase;
import com.sample.notif.infrastructure.adapter.inbound.scheduler.NotificationScheduler;
import com.sample.notif.infrastructure.adapter.outbound.messaging.NotificationDomainEventListener;
import com.sample.notif.infrastructure.config.properties.NotificationFeatureProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Auto-configuration for notification features.
 * Uses @ConditionalOnProperty to conditionally enable features based on configuration.
 */
@Configuration
@EnableConfigurationProperties(NotificationFeatureProperties.class)
public class FeatureAutoConfiguration {
    
    private static final Logger log = LoggerFactory.getLogger(FeatureAutoConfiguration.class);
    
    /**
     * Notification Scheduler - enabled when notification.feature.scheduler.enabled=true
     */
    @Bean
    @ConditionalOnProperty(
        prefix = "notification.feature.scheduler",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
    )
    public NotificationScheduler notificationScheduler(
            ManageNotificationUseCase manageUseCase,
            NotificationFeatureProperties properties
    ) {
        var schedulerProps = properties.scheduler();
        log.info("Configuring Notification Scheduler with batch size: {}", 
            schedulerProps.batchSize());
        return new NotificationScheduler(manageUseCase, schedulerProps.batchSize());
    }
    
    /**
     * Event Bus Listener - enabled when notification.feature.event-bus.enabled=true
     */
    @Bean
    @ConditionalOnProperty(
        prefix = "notification.feature.event-bus",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
    )
    public NotificationDomainEventListener notificationDomainEventListener() {
        log.info("Configuring Notification Event Bus Listener");
        return new NotificationDomainEventListener();
    }
}
