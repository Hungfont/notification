package com.sample.notif.infrastructure.adapter.outbound.ratelimit;

import com.sample.notif.domain.port.outbound.CachePort;
import com.sample.notif.domain.port.outbound.RateLimiterPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.TimeUnit;

/**
 * Cache-based (distributed) rate limiter adapter implementing RateLimiterPort.
 * Uses CachePort for distributed rate limiting across multiple instances.
 * 
 * Hexagonal Architecture:
 * - Implements domain port (RateLimiterPort)
 * - Depends on domain port (CachePort) - not Redis directly
 * - Works with any cache implementation (Redis, Memcached, etc.)
 */
public class CacheRateLimiterAdapter implements RateLimiterPort {
    
    private static final Logger log = LoggerFactory.getLogger(CacheRateLimiterAdapter.class);
    
    private static final String RATE_LIMIT_PREFIX = "ratelimit:";
    
    private final CachePort cachePort;
    private final int defaultMaxRequests;
    private final int defaultWindowSeconds;
    
    public CacheRateLimiterAdapter(CachePort cachePort) {
        this(cachePort, 100, 3600);
    }
    
    public CacheRateLimiterAdapter(CachePort cachePort, int defaultMaxRequests, int defaultWindowSeconds) {
        this.cachePort = cachePort;
        this.defaultMaxRequests = defaultMaxRequests;
        this.defaultWindowSeconds = defaultWindowSeconds;
        log.info("Cache-based distributed rate limiter initialized using {}", 
            cachePort.getProviderName());
    }
    
    @Override
    public RateLimitResult tryAcquire(String key) {
        return tryAcquire(key, defaultMaxRequests, defaultWindowSeconds);
    }
    
    @Override
    public RateLimitResult tryAcquire(String key, int maxRequests, int windowSeconds) {
        String cacheKey = RATE_LIMIT_PREFIX + key;
        
        // Get current count
        int currentCount = cachePort.get(cacheKey)
            .map(Integer::parseInt)
            .orElse(0);
        
        if (currentCount >= maxRequests) {
            log.debug("Rate limit exceeded for key: {} ({}/{})", key, currentCount, maxRequests);
            return RateLimitResult.denied(0, windowSeconds, "Rate limit exceeded");
        }
        
        // Increment count with TTL
        int newCount = currentCount + 1;
        cachePort.set(cacheKey, String.valueOf(newCount), windowSeconds, TimeUnit.SECONDS);
        
        int remaining = maxRequests - newCount;
        return RateLimitResult.allowed(remaining, windowSeconds);
    }
    
    @Override
    public RateLimitInfo getInfo(String key) {
        String cacheKey = RATE_LIMIT_PREFIX + key;
        
        int currentCount = cachePort.get(cacheKey)
            .map(Integer::parseInt)
            .orElse(0);
        
        return new RateLimitInfo(key, defaultMaxRequests, currentCount, 
            defaultWindowSeconds, defaultWindowSeconds);
    }
    
    @Override
    public void reset(String key) {
        String cacheKey = RATE_LIMIT_PREFIX + key;
        cachePort.delete(cacheKey);
        log.debug("Reset rate limit for key: {}", key);
    }
}
