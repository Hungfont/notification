package com.sample.notif.infrastructure.config.autoconfig;

import com.sample.notif.domain.port.outbound.CachePort;
import com.sample.notif.domain.port.outbound.ConfigRepository;
import com.sample.notif.infrastructure.adapter.outbound.config.CacheConfigRepository;
import com.sample.notif.infrastructure.adapter.outbound.config.CompositeConfigRepository;
import com.sample.notif.infrastructure.adapter.outbound.config.DatabaseConfigRepository;
import com.sample.notif.infrastructure.adapter.outbound.config.PropertiesConfigRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

/**
 * Auto-configuration for ConfigRepository adapters.
 * 
 * Hexagonal Architecture:
 * - ConfigRepository is the PORT (outbound) defined in domain layer
 * - Each *ConfigRepository implementation is an ADAPTER in infrastructure layer
 * - CompositeConfigRepository implements COMPOSITE pattern
 * - Spring DI auto-discovers all adapters via List<ConfigRepository> injection
 * 
 * Priority order (higher = checked first):
 * - Cache: 400 (runtime overrides via Redis/Memcached/etc.)
 * - Database: 200 (persistent runtime config from DB table)
 * - Properties: 100 (application.properties + .env + system props + env vars)
 */
@Configuration
public class ConfigRepositoryAutoConfiguration {
    
    private static final Logger log = LoggerFactory.getLogger(ConfigRepositoryAutoConfiguration.class);
    
    // ==================== ADAPTER BEANS (Strategy Pattern) ====================
    
    /**
     * Properties adapter - reads from Spring Environment.
     * Lowest priority (100) - serves as default/base values.
     * 
     * Spring Environment includes (in order of precedence):
     * 1. Command line args (--key=value)
     * 2. System properties (-Dkey=value)
     * 3. OS environment variables
     * 4. .env file (via spring-dotenv)
     * 5. application.properties
     */
    @Bean
    @Order(100)
    public ConfigRepository propertiesConfigRepository(Environment environment) {
        log.info("Initializing Properties config adapter (priority: 100)");
        return new PropertiesConfigRepository(environment, 100);
    }
    
    /**
     * Database adapter - reads from notification_config table.
     * Priority 200 - persistent runtime configuration.
     * Conditionally loaded when datasource is configured.
     */
    @Bean
    @Order(200)
    @ConditionalOnBean(JdbcTemplate.class)
    @ConditionalOnProperty(
        prefix = "notification.config.database",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true  // Enabled by default when DB is available
    )
    public ConfigRepository databaseConfigRepository(JdbcTemplate jdbcTemplate) {
        log.info("Initializing Database config adapter (priority: 200)");
        DatabaseConfigRepository repo = new DatabaseConfigRepository(
            jdbcTemplate,
            "notification_config",
            200,
            60000  // 1 minute cache
        );
        
        if (!repo.isAvailable()) {
            log.warn("Database config adapter initialized but not available");
        }
        
        return repo;
    }
    
    /**
     * Cache adapter - reads from cache (Redis, Memcached, Hazelcast, etc.)
     * Highest priority (400) - for real-time config updates across instances.
     * Conditionally loaded when cache (CachePort) is available.
     * 
     * Hexagonal Architecture:
     * - Depends on CachePort (domain port), not RedisTemplate (infrastructure)
     * - Can work with any cache implementation
     */
    @Bean
    @Order(400)
    @ConditionalOnBean(CachePort.class)
    @ConditionalOnProperty(
        prefix = "notification.cache.redis",
        name = "enabled",
        havingValue = "true"
    )
    public ConfigRepository cacheConfigRepository(CachePort cachePort) {
        log.info("Initializing Cache config adapter with {} (priority: 400)", cachePort.getProviderName());
        CacheConfigRepository repo = new CacheConfigRepository(cachePort, 400);
        
        if (!repo.isAvailable()) {
            log.warn("Cache config adapter initialized but not available");
        }
        
        return repo;
    }
    
    // ==================== COMPOSITE (Primary Bean) ====================
    
    /**
     * Composite ConfigRepository - combines all adapters using Composite pattern.
     * This is the PRIMARY bean injected throughout the application.
     * 
     * Uses Spring DI to auto-discover all ConfigRepository beans and combines them.
     * Repositories are sorted by priority (highest first) for lookup.
     * 
     * @param repositories All ConfigRepository adapters (auto-injected by Spring)
     * @return CompositeConfigRepository as the primary ConfigRepository
     */
    @Bean
    @Primary
    public ConfigRepository compositeConfigRepository(List<ConfigRepository> repositories) {
        log.info("Building composite config repository from {} adapters", repositories.size());
        
        // Filter out the composite itself to avoid circular reference
        List<ConfigRepository> adapters = repositories.stream()
            .filter(repo -> !(repo instanceof CompositeConfigRepository))
            .toList();
        
        CompositeConfigRepository composite = new CompositeConfigRepository(adapters);
        
        log.info("Composite config repository initialized with sources: {}", 
            composite.getActiveSources());
        
        return composite;
    }
}
