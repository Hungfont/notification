package com.sample.notif.infrastructure.adapter.outbound.config;

import com.sample.notif.domain.port.outbound.ConfigRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Vault/Secret Manager based configuration repository.
 * Strategy implementation for sensitive configuration (API keys, credentials).
 * This is a placeholder that can be extended for AWS Secrets Manager, HashiCorp Vault, etc.
 */
public class VaultConfigRepository implements ConfigRepository {
    
    private static final Logger log = LoggerFactory.getLogger(VaultConfigRepository.class);
    
    private final String vaultUrl;
    private final String vaultToken;
    private final int priority;
    private final Map<String, String> secretsCache = new ConcurrentHashMap<>();
    private volatile boolean available = false;
    
    public VaultConfigRepository(String vaultUrl, String vaultToken) {
        this(vaultUrl, vaultToken, 300); // Highest priority for secrets
    }
    
    public VaultConfigRepository(String vaultUrl, String vaultToken, int priority) {
        this.vaultUrl = vaultUrl;
        this.vaultToken = vaultToken;
        this.priority = priority;
        initialize();
    }
    
    private void initialize() {
        try {
            // In production, this would connect to actual vault
            // For now, marking as available if configured
            if (vaultUrl != null && !vaultUrl.isBlank() && 
                vaultToken != null && !vaultToken.isBlank()) {
                available = true;
                log.info("Vault config repository initialized for: {}", vaultUrl);
            }
        } catch (Exception e) {
            log.warn("Failed to initialize vault connection: {}", e.getMessage());
            available = false;
        }
    }
    
    @Override
    public Optional<String> get(String key) {
        if (!available) {
            return Optional.empty();
        }
        
        // Check cache first
        String cached = secretsCache.get(key);
        if (cached != null) {
            return Optional.of(cached);
        }
        
        // In production, fetch from vault
        // This is a placeholder implementation
        return Optional.empty();
    }
    
    @Override
    public Map<String, String> getByPrefix(String prefix) {
        if (!available) {
            return Map.of();
        }
        
        return secretsCache.entrySet().stream()
            .filter(e -> e.getKey().startsWith(prefix))
            .collect(HashMap::new, (m, e) -> m.put(e.getKey(), e.getValue()), HashMap::putAll);
    }
    
    @Override
    public Set<String> getKeys() {
        return new HashSet<>(secretsCache.keySet());
    }
    
    @Override
    public int getPriority() {
        return priority;
    }
    
    @Override
    public String getSourceName() {
        return "Vault";
    }
    
    @Override
    public boolean isAvailable() {
        return available;
    }
    
    @Override
    public void refresh() {
        if (!available) {
            return;
        }
        
        try {
            // In production, this would refresh secrets from vault
            log.debug("Refreshed secrets from vault");
        } catch (Exception e) {
            log.error("Failed to refresh secrets from vault: {}", e.getMessage());
        }
    }
    
    /**
     * Add a secret to the cache (for testing or manual loading).
     */
    public void putSecret(String key, String value) {
        secretsCache.put(key, value);
    }
}
