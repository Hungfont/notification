package com.sample.notif.domain.port.outbound;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Port for configuration repository.
 * Implements Strategy pattern - different implementations for different config sources.
 * Part of Composite pattern when combined with CompositeConfigRepository.
 */
public interface ConfigRepository {
    
    /**
     * Get a configuration value by key.
     * @param key The configuration key
     * @return Optional containing the value if found
     */
    Optional<String> get(String key);
    
    /**
     * Get a configuration value with default.
     * @param key The configuration key
     * @param defaultValue Default value if not found
     * @return The config value or default
     */
    default String get(String key, String defaultValue) {
        return get(key).orElse(defaultValue);
    }
    
    /**
     * Get configuration value as integer.
     */
    default Optional<Integer> getInt(String key) {
        return get(key).map(Integer::parseInt);
    }
    
    /**
     * Get configuration value as long.
     */
    default Optional<Long> getLong(String key) {
        return get(key).map(Long::parseLong);
    }
    
    /**
     * Get configuration value as boolean.
     */
    default Optional<Boolean> getBoolean(String key) {
        return get(key).map(Boolean::parseBoolean);
    }
    
    /**
     * Get all configuration values matching a prefix.
     * @param prefix The key prefix (e.g., "notification.email.")
     * @return Map of matching key-value pairs
     */
    Map<String, String> getByPrefix(String prefix);
    
    /**
     * Get all configuration keys.
     * @return Set of all keys
     */
    Set<String> getKeys();
    
    /**
     * Check if a configuration key exists.
     * @param key The configuration key
     * @return true if the key exists
     */
    default boolean exists(String key) {
        return get(key).isPresent();
    }
    
    /**
     * Get the priority of this config source.
     * Higher priority sources override lower ones in composite.
     * @return Priority value (higher = higher priority)
     */
    int getPriority();
    
    /**
     * Get the name of this config source for logging.
     * @return Source name
     */
    String getSourceName();
    
    /**
     * Check if this config source is available/healthy.
     * @return true if source is available
     */
    boolean isAvailable();
    
    /**
     * Refresh configuration from source.
     * Used for sources that cache values.
     */
    default void refresh() {
        // Default no-op for sources that don't need refresh
    }
}
