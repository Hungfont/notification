package com.sample.notif.infrastructure.adapter.outbound.cache;

import com.sample.notif.domain.port.outbound.CachePort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;

import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Redis adapter implementing CachePort.
 * Infrastructure layer implementation of the cache port.
 * Can be replaced with Memcached, Hazelcast, etc. without changing domain code.
 */
public class RedisCacheAdapter implements CachePort {
    
    private static final Logger log = LoggerFactory.getLogger(RedisCacheAdapter.class);
    
    private final RedisTemplate<String, Object> redisTemplate;
    private final long defaultTtlSeconds;
    
    public RedisCacheAdapter(RedisTemplate<String, Object> redisTemplate) {
        this(redisTemplate, 3600); // 1 hour default
    }
    
    public RedisCacheAdapter(RedisTemplate<String, Object> redisTemplate, long defaultTtlSeconds) {
        this.redisTemplate = redisTemplate;
        this.defaultTtlSeconds = defaultTtlSeconds;
        log.info("Redis cache adapter initialized with default TTL: {}s", defaultTtlSeconds);
    }
    
    @Override
    public Optional<String> get(String key) {
        try {
            Object value = redisTemplate.opsForValue().get(key);
            return Optional.ofNullable(value).map(String::valueOf);
        } catch (Exception e) {
            log.warn("Error getting key '{}' from Redis: {}", key, e.getMessage());
            return Optional.empty();
        }
    }
    
    @Override
    public void set(String key, String value) {
        set(key, value, defaultTtlSeconds, TimeUnit.SECONDS);
    }
    
    @Override
    public void set(String key, String value, long ttl, TimeUnit unit) {
        try {
            redisTemplate.opsForValue().set(key, value, ttl, unit);
            log.trace("Set key '{}' with TTL {} {}", key, ttl, unit);
        } catch (Exception e) {
            log.error("Error setting key '{}' in Redis: {}", key, e.getMessage());
        }
    }
    
    @Override
    public void delete(String key) {
        try {
            redisTemplate.delete(key);
            log.trace("Deleted key '{}'", key);
        } catch (Exception e) {
            log.error("Error deleting key '{}' from Redis: {}", key, e.getMessage());
        }
    }
    
    @Override
    public boolean exists(String key) {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(key));
        } catch (Exception e) {
            log.warn("Error checking key '{}' existence: {}", key, e.getMessage());
            return false;
        }
    }
    
    @Override
    public Set<String> keys(String pattern) {
        try {
            Set<String> keys = redisTemplate.keys(pattern);
            return keys != null ? keys : Set.of();
        } catch (Exception e) {
            log.warn("Error getting keys with pattern '{}': {}", pattern, e.getMessage());
            return Set.of();
        }
    }
    
    @Override
    public Map<String, String> getAll(Set<String> keys) {
        Map<String, String> result = new HashMap<>();
        for (String key : keys) {
            get(key).ifPresent(value -> result.put(key, value));
        }
        return result;
    }
    
    @Override
    public void setAll(Map<String, String> entries) {
        entries.forEach(this::set);
    }
    
    @Override
    public void addToSet(String setKey, String value) {
        try {
            redisTemplate.opsForSet().add(setKey, value);
        } catch (Exception e) {
            log.error("Error adding to set '{}': {}", setKey, e.getMessage());
        }
    }
    
    @Override
    public void removeFromSet(String setKey, String value) {
        try {
            redisTemplate.opsForSet().remove(setKey, value);
        } catch (Exception e) {
            log.error("Error removing from set '{}': {}", setKey, e.getMessage());
        }
    }
    
    @Override
    public Set<String> getSetMembers(String setKey) {
        try {
            Set<Object> members = redisTemplate.opsForSet().members(setKey);
            if (members != null) {
                Set<String> result = new HashSet<>();
                members.forEach(m -> result.add(String.valueOf(m)));
                return result;
            }
            return Set.of();
        } catch (Exception e) {
            log.warn("Error getting set members '{}': {}", setKey, e.getMessage());
            return Set.of();
        }
    }
    
    @Override
    public boolean isAvailable() {
        try {
            redisTemplate.getConnectionFactory().getConnection().ping();
            return true;
        } catch (Exception e) {
            log.debug("Redis not available: {}", e.getMessage());
            return false;
        }
    }
    
    @Override
    public String getProviderName() {
        return "Redis";
    }
}
