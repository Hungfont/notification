package com.sample.notif.infrastructure.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import com.sample.notif.infrastructure.config.autoconfig.*;

/**
 * Infrastructure configuration entry point.
 * Imports all auto-configurations for the infrastructure layer.
 * 
 * Hexagonal Architecture Structure:
 * 
 * infrastructure/
 * ├── config/
 * │   ├── InfrastructureConfig.java          # This file - entry point
 * │   ├── ApplicationConfig.java             # Domain service wiring
 * │   ├── properties/                        # Configuration properties
 * │   │   ├── NotificationSenderProperties
 * │   │   ├── NotificationFeatureProperties
 * │   │   └── RedisCacheProperties
 * │   └── autoconfig/                        # Auto-configurations
 * │       ├── SenderAutoConfiguration        # Sender adapters
 * │       ├── RedisCacheAutoConfiguration    # Cache adapter
 * │       ├── ConfigRepositoryAutoConfiguration
 * │       ├── FeatureAutoConfiguration
 * │       ├── RestApiAutoConfiguration
 * │       └── ValidationStrategyConfiguration
 * └── adapter/
 *     ├── inbound/                           # Driving adapters
 *     │   ├── rest/                          # REST controllers
 *     │   └── scheduler/                     # Scheduled tasks
 *     └── outbound/                          # Driven adapters
 *         ├── cache/                         # Cache adapters (Redis, etc.)
 *         ├── config/                        # Config adapters (DB, Properties)
 *         ├── persistence/                   # Repository adapters
 *         ├── sender/                        # Notification sender adapters
 *         ├── template/                      # Template renderer adapters
 *         ├── ratelimit/                     # Rate limiter adapters
 *         └── event/                         # Event publisher adapters
 */
@Configuration
@Import({
    // Auto-configurations for adapters
    SenderAutoConfiguration.class,
    RedisCacheAutoConfiguration.class,
    ConfigRepositoryAutoConfiguration.class,
    FeatureAutoConfiguration.class,
    RestApiAutoConfiguration.class,
    ValidationStrategyConfiguration.class,
    RateLimiterAutoConfiguration.class,
    TemplateAutoConfiguration.class
})
@ComponentScan(basePackages = {
    "com.sample.notif.infrastructure.adapter.outbound.persistence",
    "com.sample.notif.infrastructure.adapter.outbound.event"
})
public class InfrastructureConfig {
    
    // All infrastructure beans are configured via @Import and @ComponentScan
    // This class serves as the central entry point for infrastructure configuration
}
