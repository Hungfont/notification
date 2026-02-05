package com.sample.notif.infrastructure.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for Redis cache.
 * Uses @ConfigurationProperties for type-safe configuration binding.
 * Default values are defined in application.properties file.
 */
@ConfigurationProperties(prefix = "notification.cache.redis")
public record RedisCacheProperties(
    boolean enabled,
    String host,
    int port,
    String password,
    int database,
    int timeout,
    int maxActive,
    int maxIdle,
    int minIdle,
    long ttl
) {}
