package com.sample.notif.infrastructure.adapter.outbound.config;

import com.sample.notif.domain.port.outbound.ConfigRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Composite configuration repository.
 * Implements Composite Pattern - combines multiple config sources.
 * Uses Strategy Pattern - delegates to appropriate source based on priority.
 * 
 * Configuration lookup order:
 * 1. Vault (highest priority - secrets)
 * 2. Database (runtime config)
 * 3. Properties (default values)
 */
public class CompositeConfigRepository implements ConfigRepository {
    
    private static final Logger log = LoggerFactory.getLogger(CompositeConfigRepository.class);
    
    private final List<ConfigRepository> repositories;
    
    public CompositeConfigRepository(List<ConfigRepository> repositories) {
        // Sort by priority descending (highest priority first)
        this.repositories = repositories.stream()
            .filter(ConfigRepository::isAvailable)
            .sorted(Comparator.comparingInt(ConfigRepository::getPriority).reversed())
            .collect(Collectors.toList());
        
        log.info("Composite config repository initialized with sources: {}",
            this.repositories.stream()
                .map(r -> r.getSourceName() + "(priority=" + r.getPriority() + ")")
                .toList());
    }
    
    @Override
    public Optional<String> get(String key) {
        // Try each repository in priority order
        for (ConfigRepository repo : repositories) {
            Optional<String> value = repo.get(key);
            if (value.isPresent()) {
                log.trace("Config '{}' found in {}", key, repo.getSourceName());
                return value;
            }
        }
        
        log.trace("Config '{}' not found in any source", key);
        return Optional.empty();
    }
    
    @Override
    public Map<String, String> getByPrefix(String prefix) {
        // Merge from all sources, higher priority overwrites lower
        Map<String, String> result = new HashMap<>();
        
        // Iterate in reverse order (lowest priority first) so higher priorities overwrite
        for (int i = repositories.size() - 1; i >= 0; i--) {
            result.putAll(repositories.get(i).getByPrefix(prefix));
        }
        
        return result;
    }
    
    @Override
    public Set<String> getKeys() {
        return repositories.stream()
            .flatMap(r -> r.getKeys().stream())
            .collect(Collectors.toSet());
    }
    
    @Override
    public int getPriority() {
        return Integer.MAX_VALUE; // Composite is the entry point
    }
    
    @Override
    public String getSourceName() {
        return "Composite";
    }
    
    @Override
    public boolean isAvailable() {
        return !repositories.isEmpty();
    }
    
    @Override
    public void refresh() {
        log.info("Refreshing all config repositories");
        repositories.forEach(repo -> {
            try {
                repo.refresh();
            } catch (Exception e) {
                log.error("Failed to refresh {}: {}", repo.getSourceName(), e.getMessage());
            }
        });
    }
    
    /**
     * Get list of active configuration sources.
     */
    public List<String> getActiveSources() {
        return repositories.stream()
            .map(ConfigRepository::getSourceName)
            .toList();
    }
    
    /**
     * Get configuration with source information.
     */
    public ConfigWithSource getWithSource(String key) {
        for (ConfigRepository repo : repositories) {
            Optional<String> value = repo.get(key);
            if (value.isPresent()) {
                return new ConfigWithSource(key, value.get(), repo.getSourceName());
            }
        }
        return null;
    }
    
    /**
     * Configuration value with its source.
     */
    public record ConfigWithSource(String key, String value, String source) {}
    
    /**
     * Builder for creating CompositeConfigRepository.
     */
    public static Builder builder() {
        return new Builder();
    }
    
    public static class Builder {
        private final List<ConfigRepository> repositories = new ArrayList<>();
        
        public Builder addRepository(ConfigRepository repository) {
            if (repository != null) {
                repositories.add(repository);
            }
            return this;
        }
        
        public CompositeConfigRepository build() {
            return new CompositeConfigRepository(repositories);
        }
    }
}
