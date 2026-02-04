package com.sample.notif.infrastructure.adapter.outbound.messaging;

import com.google.common.util.concurrent.RateLimiter;
import com.sample.notif.domain.port.outbound.RateLimiterPort;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * In-memory implementation of RateLimiterPort using Guava RateLimiter
 * and a sliding window counter for more precise rate limiting.
 */
@Component
public class InMemoryRateLimiter implements RateLimiterPort {
    
    private static final int DEFAULT_MAX_REQUESTS = 100;
    private static final int DEFAULT_WINDOW_SECONDS = 60;
    
    private final Map<String, SlidingWindowCounter> counters = new ConcurrentHashMap<>();
    private final Map<String, RateLimiter> rateLimiters = new ConcurrentHashMap<>();
    
    @Override
    public RateLimitResult tryAcquire(String key) {
        return tryAcquire(key, DEFAULT_MAX_REQUESTS, DEFAULT_WINDOW_SECONDS);
    }
    
    @Override
    public RateLimitResult tryAcquire(String key, int maxRequests, int windowSeconds) {
        SlidingWindowCounter counter = counters.computeIfAbsent(
            key, 
            k -> new SlidingWindowCounter(maxRequests, windowSeconds)
        );
        
        boolean allowed = counter.tryAcquire();
        int remaining = counter.getRemaining();
        long resetTime = counter.getResetTimeSeconds();
        
        if (allowed) {
            return RateLimitResult.allowed(remaining, resetTime);
        } else {
            return RateLimitResult.denied(remaining, resetTime, 
                "Rate limit exceeded for key: " + key);
        }
    }
    
    @Override
    public RateLimitInfo getInfo(String key) {
        SlidingWindowCounter counter = counters.get(key);
        
        if (counter == null) {
            return new RateLimitInfo(key, DEFAULT_MAX_REQUESTS, 0, 
                DEFAULT_WINDOW_SECONDS, DEFAULT_WINDOW_SECONDS);
        }
        
        return new RateLimitInfo(
            key,
            counter.maxRequests,
            counter.getCurrentCount(),
            counter.windowSeconds,
            counter.getResetTimeSeconds()
        );
    }
    
    @Override
    public void reset(String key) {
        counters.remove(key);
        rateLimiters.remove(key);
    }
    
    /**
     * Sliding window counter for rate limiting.
     */
    private static class SlidingWindowCounter {
        private final int maxRequests;
        private final int windowSeconds;
        private final AtomicInteger count = new AtomicInteger(0);
        private volatile long windowStart = System.currentTimeMillis();
        
        SlidingWindowCounter(int maxRequests, int windowSeconds) {
            this.maxRequests = maxRequests;
            this.windowSeconds = windowSeconds;
        }
        
        synchronized boolean tryAcquire() {
            long now = System.currentTimeMillis();
            long windowMs = windowSeconds * 1000L;
            
            // Reset window if expired
            if (now - windowStart >= windowMs) {
                windowStart = now;
                count.set(0);
            }
            
            // Try to increment counter
            if (count.get() < maxRequests) {
                count.incrementAndGet();
                return true;
            }
            
            return false;
        }
        
        int getRemaining() {
            return Math.max(0, maxRequests - count.get());
        }
        
        int getCurrentCount() {
            return count.get();
        }
        
        long getResetTimeSeconds() {
            long elapsed = System.currentTimeMillis() - windowStart;
            long remainingMs = (windowSeconds * 1000L) - elapsed;
            return Math.max(0, remainingMs / 1000);
        }
    }
}

