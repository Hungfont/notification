package com.sample.notif.infrastructure.config.autoconfig;

import com.sample.notif.domain.port.outbound.CachePort;
import com.sample.notif.infrastructure.adapter.outbound.cache.RedisCacheAdapter;
import com.sample.notif.infrastructure.config.properties.RedisCacheProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;

/**
 * Redis cache auto-configuration.
 * Conditionally creates Redis beans based on notification.cache.redis.enabled property.
 * 
 * Hexagonal Architecture:
 * - Creates CachePort (domain port) implementation using Redis adapter
 * - Infrastructure details (RedisTemplate) are encapsulated in RedisCacheAdapter
 */
@Configuration
@EnableConfigurationProperties(RedisCacheProperties.class)
@ConditionalOnProperty(
    prefix = "notification.cache.redis",
    name = "enabled",
    havingValue = "true"
)
@EnableCaching
public class RedisCacheAutoConfiguration {
    
    private static final Logger log = LoggerFactory.getLogger(RedisCacheAutoConfiguration.class);
    
    public RedisCacheAutoConfiguration(RedisCacheProperties properties) {
        log.info("Redis cache enabled with host: {}:{}", properties.host(), properties.port());
    }
    
    @Bean
    public LettuceConnectionFactory redisConnectionFactory(RedisCacheProperties properties) {
        RedisStandaloneConfiguration config = new RedisStandaloneConfiguration();
        config.setHostName(properties.host());
        config.setPort(properties.port());
        config.setDatabase(properties.database());
        
        if (properties.password() != null && !properties.password().isBlank()) {
            config.setPassword(properties.password());
        }
        
        LettuceConnectionFactory factory = new LettuceConnectionFactory(config);
        log.info("Configured Redis connection to {}:{} database {}", 
            properties.host(), properties.port(), properties.database());
        
        return factory;
    }
    
    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        
        // Use String serializer for keys
        StringRedisSerializer stringSerializer = new StringRedisSerializer();
        template.setKeySerializer(stringSerializer);
        template.setHashKeySerializer(stringSerializer);
        
        // Use JSON serializer for values
        GenericJackson2JsonRedisSerializer jsonSerializer = new GenericJackson2JsonRedisSerializer();
        template.setValueSerializer(jsonSerializer);
        template.setHashValueSerializer(jsonSerializer);
        
        template.afterPropertiesSet();
        
        log.info("Configured RedisTemplate with JSON serialization");
        return template;
    }
    
    @Bean
    public CacheManager cacheManager(
            RedisConnectionFactory connectionFactory,
            RedisCacheProperties properties) {
        
        RedisCacheConfiguration config = RedisCacheConfiguration.defaultCacheConfig()
            .entryTtl(Duration.ofMillis(properties.ttl()))
            .serializeKeysWith(
                RedisSerializationContext.SerializationPair.fromSerializer(
                    new StringRedisSerializer()))
            .serializeValuesWith(
                RedisSerializationContext.SerializationPair.fromSerializer(
                    new GenericJackson2JsonRedisSerializer()))
            .disableCachingNullValues();
        
        RedisCacheManager cacheManager = RedisCacheManager.builder(connectionFactory)
            .cacheDefaults(config)
            .transactionAware()
            .build();
        
        log.info("Configured RedisCacheManager with TTL: {}ms", properties.ttl());
        return cacheManager;
    }
    
    /**
     * CachePort adapter using Redis.
     * This is the domain port that other components should depend on.
     */
    @Bean
    public CachePort cachePort(RedisTemplate<String, Object> redisTemplate, RedisCacheProperties properties) {
        long defaultTtlSeconds = properties.ttl() / 1000; // Convert ms to seconds
        log.info("Creating CachePort with Redis adapter (TTL: {}s)", defaultTtlSeconds);
        return new RedisCacheAdapter(redisTemplate, defaultTtlSeconds);
    }
}
