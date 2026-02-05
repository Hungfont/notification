package com.sample.notif.infrastructure.config.autoconfig;

import com.sample.notif.domain.port.outbound.CachePort;
import com.sample.notif.domain.port.outbound.RateLimiterPort;
import com.sample.notif.infrastructure.adapter.outbound.ratelimit.CacheRateLimiterAdapter;
import com.sample.notif.infrastructure.adapter.outbound.ratelimit.InMemoryRateLimiterAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * Auto-configuration for rate limiter adapters.
 * 
 * Hexagonal Architecture:
 * - Creates RateLimiterPort (domain port) implementation
 * - Uses CachePort when available for distributed rate limiting
 * - Falls back to in-memory implementation otherwise
 */
@Configuration
public class RateLimiterAutoConfiguration {
    
    private static final Logger log = LoggerFactory.getLogger(RateLimiterAutoConfiguration.class);
    
    @Value("${notification.ratelimit.default.limit:100}")
    private int defaultLimit;
    
    @Value("${notification.ratelimit.default.window-seconds:3600}")
    private int defaultWindowSeconds;
    
    /**
     * Distributed rate limiter using cache (Redis, etc.)
     * Used when CachePort is available.
     */
    @Bean
    @Primary
    @ConditionalOnBean(CachePort.class)
    public RateLimiterPort cacheRateLimiter(CachePort cachePort) {
        log.info("Creating distributed rate limiter using {}", cachePort.getProviderName());
        return new CacheRateLimiterAdapter(cachePort, defaultLimit, defaultWindowSeconds);
    }
    
    /**
     * In-memory rate limiter fallback.
     * Used when no cache is available (single instance deployment).
     */
    @Bean
    @ConditionalOnMissingBean(RateLimiterPort.class)
    public RateLimiterPort inMemoryRateLimiter() {
        log.info("Creating in-memory rate limiter (single instance mode)");
        return new InMemoryRateLimiterAdapter(defaultLimit, defaultWindowSeconds);
    }
}
