package com.sample.notif.infrastructure.adapter.outbound.ratelimit;

import com.sample.notif.domain.port.outbound.RateLimiterPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * In-memory rate limiter adapter implementing RateLimiterPort.
 * Uses sliding window algorithm for rate limiting.
 * 
 * Hexagonal Architecture:
 * - Implements domain port (RateLimiterPort)
 * 
 * Can be replaced with:
 * - CacheRateLimiterAdapter (distributed)
 * - Bucket4jRateLimiter
 * - GuavaRateLimiter
 */
public class InMemoryRateLimiterAdapter implements RateLimiterPort {
    
    private static final Logger log = LoggerFactory.getLogger(InMemoryRateLimiterAdapter.class);
    
    private final Map<String, RateLimitWindow> windows = new ConcurrentHashMap<>();
    private final int defaultMaxRequests;
    private final int defaultWindowSeconds;
    
    public InMemoryRateLimiterAdapter() {
        this(100, 3600);
    }
    
    public InMemoryRateLimiterAdapter(int defaultMaxRequests, int defaultWindowSeconds) {
        this.defaultMaxRequests = defaultMaxRequests;
        this.defaultWindowSeconds = defaultWindowSeconds;
        log.info("In-memory rate limiter initialized (limit: {}, window: {}s)", 
            defaultMaxRequests, defaultWindowSeconds);
    }
    
    @Override
    public RateLimitResult tryAcquire(String key) {
        return tryAcquire(key, defaultMaxRequests, defaultWindowSeconds);
    }
    
    @Override
    public RateLimitResult tryAcquire(String key, int maxRequests, int windowSeconds) {
        RateLimitWindow window = windows.computeIfAbsent(key, 
            k -> new RateLimitWindow(windowSeconds));
        
        long resetTime = (window.getWindowStart() + (windowSeconds * 1000L) - System.currentTimeMillis()) / 1000;
        
        if (window.tryAcquire(maxRequests)) {
            int remaining = maxRequests - window.getCount();
            return RateLimitResult.allowed(remaining, Math.max(0, resetTime));
        } else {
            log.debug("Rate limit exceeded for key: {}", key);
            return RateLimitResult.denied(0, Math.max(0, resetTime), "Rate limit exceeded");
        }
    }
    
    @Override
    public RateLimitInfo getInfo(String key) {
        RateLimitWindow window = windows.get(key);
        if (window == null) {
            return new RateLimitInfo(key, defaultMaxRequests, 0, defaultWindowSeconds, defaultWindowSeconds);
        }
        
        long resetTime = (window.getWindowStart() + (defaultWindowSeconds * 1000L) - System.currentTimeMillis()) / 1000;
        return new RateLimitInfo(key, defaultMaxRequests, window.getCount(), defaultWindowSeconds, Math.max(0, resetTime));
    }
    
    @Override
    public void reset(String key) {
        windows.remove(key);
        log.debug("Reset rate limit for key: {}", key);
    }
    
    /**
     * Sliding window for rate limiting.
     */
    private static class RateLimitWindow {
        private final AtomicInteger count = new AtomicInteger(0);
        private volatile long windowStart;
        private final int windowSeconds;
        
        RateLimitWindow(int windowSeconds) {
            this.windowSeconds = windowSeconds;
            this.windowStart = System.currentTimeMillis();
        }
        
        boolean tryAcquire(int limit) {
            long now = System.currentTimeMillis();
            long windowMs = windowSeconds * 1000L;
            
            if (now - windowStart > windowMs) {
                synchronized (this) {
                    if (now - windowStart > windowMs) {
                        count.set(0);
                        windowStart = now;
                    }
                }
            }
            
            return count.incrementAndGet() <= limit;
        }
        
        int getCount() {
            long now = System.currentTimeMillis();
            long windowMs = windowSeconds * 1000L;
            
            if (now - windowStart > windowMs) {
                return 0;
            }
            
            return count.get();
        }
        
        long getWindowStart() {
            return windowStart;
        }
    }
}
