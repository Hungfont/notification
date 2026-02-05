package com.sample.notif.infrastructure.adapter.outbound.config;

import com.sample.notif.domain.port.outbound.ConfigRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Database-based configuration repository.
 * Strategy implementation reading config from database table.
 * Includes caching for performance.
 */
public class DatabaseConfigRepository implements ConfigRepository {
    
    private static final Logger log = LoggerFactory.getLogger(DatabaseConfigRepository.class);
    
    private final JdbcTemplate jdbcTemplate;
    private final String tableName;
    private final int priority;
    private final Map<String, String> cache = new ConcurrentHashMap<>();
    private volatile long lastRefresh = 0;
    private final long cacheTimeMs;
    
    public DatabaseConfigRepository(JdbcTemplate jdbcTemplate) {
        this(jdbcTemplate, "notification_config", 200, 60000); // 1 minute cache
    }
    
    public DatabaseConfigRepository(JdbcTemplate jdbcTemplate, String tableName, 
                                    int priority, long cacheTimeMs) {
        this.jdbcTemplate = jdbcTemplate;
        this.tableName = tableName;
        this.priority = priority;
        this.cacheTimeMs = cacheTimeMs;
    }
    
    @Override
    public Optional<String> get(String key) {
        refreshCacheIfNeeded();
        return Optional.ofNullable(cache.get(key));
    }
    
    @Override
    public Map<String, String> getByPrefix(String prefix) {
        refreshCacheIfNeeded();
        return cache.entrySet().stream()
            .filter(e -> e.getKey().startsWith(prefix))
            .collect(HashMap::new, (m, e) -> m.put(e.getKey(), e.getValue()), HashMap::putAll);
    }
    
    @Override
    public Set<String> getKeys() {
        refreshCacheIfNeeded();
        return new HashSet<>(cache.keySet());
    }
    
    @Override
    public int getPriority() {
        return priority;
    }
    
    @Override
    public String getSourceName() {
        return "Database";
    }
    
    @Override
    public boolean isAvailable() {
        try {
            jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            return true;
        } catch (Exception e) {
            log.warn("Database config repository unavailable: {}", e.getMessage());
            return false;
        }
    }
    
    @Override
    public void refresh() {
        loadFromDatabase();
    }
    
    private void refreshCacheIfNeeded() {
        long now = System.currentTimeMillis();
        if (now - lastRefresh > cacheTimeMs) {
            synchronized (this) {
                if (now - lastRefresh > cacheTimeMs) {
                    loadFromDatabase();
                }
            }
        }
    }
    
    private void loadFromDatabase() {
        try {
            String sql = "SELECT config_key, config_value FROM " + tableName + " WHERE active = true";
            
            Map<String, String> newCache = new ConcurrentHashMap<>();
            jdbcTemplate.query(sql, rs -> {
                newCache.put(rs.getString("config_key"), rs.getString("config_value"));
            });
            
            cache.clear();
            cache.putAll(newCache);
            lastRefresh = System.currentTimeMillis();
            
            log.debug("Loaded {} config values from database", cache.size());
        } catch (Exception e) {
            log.error("Failed to load config from database: {}", e.getMessage());
        }
    }
}
