package com.sample.notif.domain.port.outbound;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Port for cache operations.
 * Abstracts cache implementation (Redis, Memcached, Hazelcast, etc.)
 * Following Hexagonal Architecture - domain defines the port, infrastructure provides adapters.
 */
public interface CachePort {
    
    /**
     * Get a value from cache.
     * @param key The cache key
     * @return Optional containing the value if found
     */
    Optional<String> get(String key);
    
    /**
     * Set a value in cache with default TTL.
     * @param key The cache key
     * @param value The value to cache
     */
    void set(String key, String value);
    
    /**
     * Set a value in cache with custom TTL.
     * @param key The cache key
     * @param value The value to cache
     * @param ttl Time-to-live value
     * @param unit Time unit for TTL
     */
    void set(String key, String value, long ttl, TimeUnit unit);
    
    /**
     * Delete a value from cache.
     * @param key The cache key
     */
    void delete(String key);
    
    /**
     * Check if a key exists in cache.
     * @param key The cache key
     * @return true if exists
     */
    boolean exists(String key);
    
    /**
     * Get all keys matching a pattern.
     * @param pattern The pattern (e.g., "config:*")
     * @return Set of matching keys
     */
    Set<String> keys(String pattern);
    
    /**
     * Get multiple values by keys.
     * @param keys The cache keys
     * @return Map of key-value pairs
     */
    Map<String, String> getAll(Set<String> keys);
    
    /**
     * Set multiple values.
     * @param entries Map of key-value pairs
     */
    void setAll(Map<String, String> entries);
    
    /**
     * Add a value to a set.
     * @param setKey The set key
     * @param value The value to add
     */
    void addToSet(String setKey, String value);
    
    /**
     * Remove a value from a set.
     * @param setKey The set key
     * @param value The value to remove
     */
    void removeFromSet(String setKey, String value);
    
    /**
     * Get all members of a set.
     * @param setKey The set key
     * @return Set of members
     */
    Set<String> getSetMembers(String setKey);
    
    /**
     * Check if cache is available/connected.
     * @return true if available
     */
    boolean isAvailable();
    
    /**
     * Get the cache provider name.
     * @return Provider name (e.g., "Redis", "Memcached", "Hazelcast")
     */
    String getProviderName();
}
