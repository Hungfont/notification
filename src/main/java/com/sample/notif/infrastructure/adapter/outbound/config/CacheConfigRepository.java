package com.sample.notif.infrastructure.adapter.outbound.config;

import com.sample.notif.domain.port.outbound.CachePort;
import com.sample.notif.domain.port.outbound.ConfigRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Cache-based configuration repository.
 * Strategy implementation for reading config from cache (Redis, Memcached, etc.)
 * Highest priority - for real-time config updates without restart.
 * 
 * Priority: 400 (highest in the hierarchy)
 * Use case: Runtime configuration that needs instant propagation across instances
 * 
 * Hexagonal Architecture:
 * - Depends on CachePort (domain port), not RedisTemplate (infrastructure detail)
 * - Can work with any cache implementation (Redis, Memcached, Hazelcast)
 */
public class CacheConfigRepository implements ConfigRepository {
    
    private static final Logger log = LoggerFactory.getLogger(CacheConfigRepository.class);
    
    private static final String CONFIG_PREFIX = "config:";
    private static final String CONFIG_KEYS_SET = "config:__keys__";
    
    private final CachePort cachePort;
    private final int priority;
    private final long defaultTtlSeconds;
    
    public CacheConfigRepository(CachePort cachePort) {
        this(cachePort, 400, 3600); // 1 hour default TTL
    }
    
    public CacheConfigRepository(CachePort cachePort, int priority) {
        this(cachePort, priority, 3600);
    }
    
    public CacheConfigRepository(CachePort cachePort, int priority, long defaultTtlSeconds) {
        this.cachePort = cachePort;
        this.priority = priority;
        this.defaultTtlSeconds = defaultTtlSeconds;
        log.info("Cache config repository initialized with {} (priority: {}, TTL: {}s)", 
            cachePort.getProviderName(), priority, defaultTtlSeconds);
    }
    
    @Override
    public Optional<String> get(String key) {
        try {
            String cacheKey = CONFIG_PREFIX + key;
            Optional<String> value = cachePort.get(cacheKey);
            
            value.ifPresent(v -> log.trace("Config '{}' found in {}: {}", 
                key, cachePort.getProviderName(), v));
            
            return value;
        } catch (Exception e) {
            log.warn("Error reading config '{}' from {}: {}", 
                key, cachePort.getProviderName(), e.getMessage());
            return Optional.empty();
        }
    }
    
    @Override
    public Map<String, String> getByPrefix(String prefix) {
        Map<String, String> result = new HashMap<>();
        
        try {
            Set<String> keys = cachePort.keys(CONFIG_PREFIX + prefix + "*");
            for (String cacheKey : keys) {
                cachePort.get(cacheKey).ifPresent(value -> {
                    String originalKey = cacheKey.substring(CONFIG_PREFIX.length());
                    result.put(originalKey, value);
                });
            }
        } catch (Exception e) {
            log.warn("Error reading config by prefix '{}' from {}: {}", 
                prefix, cachePort.getProviderName(), e.getMessage());
        }
        
        return result;
    }
    
    @Override
    public Set<String> getKeys() {
        try {
            return cachePort.getSetMembers(CONFIG_KEYS_SET);
        } catch (Exception e) {
            log.warn("Error reading config keys from {}: {}", 
                cachePort.getProviderName(), e.getMessage());
            return Set.of();
        }
    }
    
    @Override
    public int getPriority() {
        return priority;
    }
    
    @Override
    public String getSourceName() {
        return cachePort.getProviderName();
    }
    
    @Override
    public boolean isAvailable() {
        return cachePort.isAvailable();
    }
    
    @Override
    public void refresh() {
        // Cache is always fresh - no local caching needed
        log.debug("Cache config repository refresh called (no-op)");
    }
    
    // ========== Write Operations (for runtime config updates) ==========
    
    /**
     * Set a configuration value in cache.
     * @param key The configuration key
     * @param value The configuration value
     */
    public void set(String key, String value) {
        set(key, value, defaultTtlSeconds);
    }
    
    /**
     * Set a configuration value in cache with custom TTL.
     * @param key The configuration key
     * @param value The configuration value
     * @param ttlSeconds Time-to-live in seconds
     */
    public void set(String key, String value, long ttlSeconds) {
        try {
            String cacheKey = CONFIG_PREFIX + key;
            cachePort.set(cacheKey, value, ttlSeconds, TimeUnit.SECONDS);
            cachePort.addToSet(CONFIG_KEYS_SET, key);
            log.debug("Set config '{}' = '{}' with TTL {}s", key, value, ttlSeconds);
        } catch (Exception e) {
            log.error("Error setting config '{}' in {}: {}", 
                key, cachePort.getProviderName(), e.getMessage());
        }
    }
    
    /**
     * Delete a configuration value from cache.
     * @param key The configuration key
     */
    public void delete(String key) {
        try {
            String cacheKey = CONFIG_PREFIX + key;
            cachePort.delete(cacheKey);
            cachePort.removeFromSet(CONFIG_KEYS_SET, key);
            log.debug("Deleted config '{}'", key);
        } catch (Exception e) {
            log.error("Error deleting config '{}' from {}: {}", 
                key, cachePort.getProviderName(), e.getMessage());
        }
    }
    
    /**
     * Set multiple configuration values.
     * @param configs Map of key-value pairs
     */
    public void setAll(Map<String, String> configs) {
        configs.forEach(this::set);
    }
}
