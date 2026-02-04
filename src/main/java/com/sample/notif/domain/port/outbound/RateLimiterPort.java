package com.sample.notif.domain.port.outbound;

/**
 * Port for rate limiting notifications.
 * This is a secondary/driven port in hexagonal architecture.
 */
public interface RateLimiterPort {
    
    /**
     * Try to acquire a permit for the given key.
     * @param key The rate limit key (e.g., recipient ID, channel)
     * @return The rate limit result
     */
    RateLimitResult tryAcquire(String key);
    
    /**
     * Try to acquire a permit with a specific limit configuration.
     * @param key The rate limit key
     * @param maxRequests Maximum requests allowed
     * @param windowSeconds Time window in seconds
     * @return The rate limit result
     */
    RateLimitResult tryAcquire(String key, int maxRequests, int windowSeconds);
    
    /**
     * Get current rate limit info for a key.
     * @param key The rate limit key
     * @return Current rate limit information
     */
    RateLimitInfo getInfo(String key);
    
    /**
     * Reset rate limit for a key.
     * @param key The rate limit key
     */
    void reset(String key);
    
    /**
     * Result of a rate limit check.
     */
    record RateLimitResult(
        boolean allowed,
        int remainingRequests,
        long resetTimeSeconds,
        String reason
    ) {
        public static RateLimitResult allowed(int remaining, long resetTime) {
            return new RateLimitResult(true, remaining, resetTime, null);
        }
        
        public static RateLimitResult denied(int remaining, long resetTime, String reason) {
            return new RateLimitResult(false, remaining, resetTime, reason);
        }
    }
    
    /**
     * Rate limit information.
     */
    record RateLimitInfo(
        String key,
        int maxRequests,
        int currentRequests,
        long windowSeconds,
        long resetTimeSeconds
    ) {
        public int getRemainingRequests() {
            return Math.max(0, maxRequests - currentRequests);
        }
        
        public boolean isLimited() {
            return currentRequests >= maxRequests;
        }
    }
}
