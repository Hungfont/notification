package com.sample.notif.infrastructure.adapter.outbound.config;

import com.sample.notif.domain.port.outbound.ConfigRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * Properties-based configuration repository.
 * Strategy implementation using Spring Environment (application.properties/yaml).
 */
public class PropertiesConfigRepository implements ConfigRepository {
    
    private static final Logger log = LoggerFactory.getLogger(PropertiesConfigRepository.class);
    
    private final Environment environment;
    private final int priority;
    
    public PropertiesConfigRepository(Environment environment) {
        this(environment, 100); // Default priority
    }
    
    public PropertiesConfigRepository(Environment environment, int priority) {
        this.environment = environment;
        this.priority = priority;
    }
    
    @Override
    public Optional<String> get(String key) {
        try {
            String value = environment.getProperty(key);
            return Optional.ofNullable(value);
        } catch (Exception e) {
            log.warn("Error reading property '{}': {}", key, e.getMessage());
            return Optional.empty();
        }
    }
    
    @Override
    public Map<String, String> getByPrefix(String prefix) {
        // Spring Environment doesn't directly support prefix queries
        // This is a simplified implementation
        return Map.of();
    }
    
    @Override
    public Set<String> getKeys() {
        // Spring Environment doesn't expose all keys directly
        return Set.of();
    }
    
    @Override
    public int getPriority() {
        return priority;
    }
    
    @Override
    public String getSourceName() {
        return "Properties";
    }
    
    @Override
    public boolean isAvailable() {
        return environment != null;
    }
}
