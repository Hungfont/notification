# Copilot Instructions for Notification System

This document contains AI prompts to help implement similar patterns in other projects **without replacing or changing existing code**.

---

## Table of Contents

1. [Architecture Setup](#1-architecture-setup)
2. [Configuration Properties Pattern](#2-configuration-properties-pattern)
3. [Feature Toggle Pattern](#3-feature-toggle-pattern)
4. [Adding New Sender/Adapter](#4-adding-new-senderadapter)
5. [Validation Chain Pattern](#5-validation-chain-pattern)
6. [Strategy Pattern with IoC/DI](#51-strategy-pattern-with-iocdi-replacing-switchcase)
7. [Composite Pattern for Config Loading](#52-composite-pattern-with-di-for-configuration-loading)
8. [Domain Events Pattern](#6-domain-events-pattern)
9. [Repository Pattern](#7-repository-pattern)

---

## 1. Architecture Setup

### Prompt: Create DDD + Hexagonal Architecture folder structure

```
Create a DDD and Hexagonal Architecture folder structure for a Spring Boot project.
The structure should have:
- application layer: facade, port/inbound (use cases), service
- domain layer: aggregate, port/outbound, service, shared/enums, validation
- infrastructure layer: adapter/inbound (rest, scheduler), adapter/outbound (messaging, persistence, config), config

Do NOT modify existing code. Only create new folders and placeholder files.
Follow the package naming convention: com.{company}.{module}
```

---

## 2. Configuration Properties Pattern

### Prompt: Create type-safe configuration properties

```
Create a @ConfigurationProperties class for managing configuration in a Spring Boot project.

Requirements:
1. Use Java record for immutable properties
2. Use @ConfigurationProperties(prefix = "your.prefix")
3. Use @DefaultValue for default values
4. Create nested records for grouped properties
5. Do NOT use @Value annotations

Example structure:
@ConfigurationProperties(prefix = "notification.sender")
public record SenderProperties(
    SmtpProperties smtp,
    AwsSesProperties awsSes
) {
    public record SmtpProperties(
        @DefaultValue("false") boolean enabled,
        @DefaultValue("noreply@example.com") String from
    ) {}
}

Create separate auto-configuration class with @EnableConfigurationProperties.
Do NOT modify existing classes.
```

### Prompt: Create conditional bean configuration

```
Create a Spring @Configuration class that uses @ConditionalOnProperty to conditionally create beans.

Requirements:
1. Use this format for @ConditionalOnProperty:
   @ConditionalOnProperty(
       prefix = "your.prefix",
       name = "enabled",
       havingValue = "true"
   )
2. Inject the properties class created earlier
3. Create beans only when enabled=true in configuration
4. Add logging to indicate which beans are created
5. Do NOT modify existing @Component classes, only create new configuration

Example:
@Configuration
@EnableConfigurationProperties(YourProperties.class)
public class YourAutoConfiguration {
    
    @Bean
    @ConditionalOnProperty(
        prefix = "your.feature",
        name = "enabled",
        havingValue = "true"
    )
    public YourService yourService(YourProperties properties) {
        return new YourService(properties.yourProperty());
    }
}
```

---

## 3. Feature Toggle Pattern

### Prompt: Add feature toggle for existing component

```
Add a feature toggle to enable/disable an existing Spring component without modifying it.

Steps:
1. Create a properties record with enabled flag
2. Create auto-configuration that creates the bean conditionally
3. Remove @Component from the target class (or keep it if you want default behavior)
4. Use matchIfMissing = true if you want enabled by default

Properties class:
@ConfigurationProperties(prefix = "your.feature")
public record FeatureProperties(
    @DefaultValue("true") boolean enabled
) {}

Auto-configuration:
@Bean
@ConditionalOnProperty(
    prefix = "your.feature",
    name = "enabled",
    havingValue = "true",
    matchIfMissing = true  // enabled by default
)
public YourComponent yourComponent() {
    return new YourComponent();
}

application.properties:
your.feature.enabled=true
```

---

## 4. Adding New Sender/Adapter

### Prompt: Add a new notification sender

```
Add a new notification sender to the existing notification system.

I need to add a [CHANNEL_NAME] sender (e.g., Telegram, Slack, WhatsApp).

Steps (do NOT modify existing senders):

1. Create properties in NotificationSenderProperties:
   public record [Channel]Properties(
       @DefaultValue("false") boolean enabled,
       String apiKey,
       String webhookUrl
   ) {}

2. Add to main properties record:
   [Channel]Properties [channel]

3. Create adapter implementing NotificationSenderPort:
   public class [Channel]SenderAdapter implements NotificationSenderPort {
       // Implementation
   }

4. Add bean in SenderAutoConfiguration:
   @Bean
   @ConditionalOnProperty(
       prefix = "notification.sender.[channel]",
       name = "enabled",
       havingValue = "true"
   )
   public [Channel]SenderAdapter [channel]SenderAdapter(NotificationSenderProperties props) {
       return new [Channel]SenderAdapter(props.[channel]());
   }

5. Add to application.properties:
   notification.sender.[channel].enabled=false
   notification.sender.[channel].api-key=${[CHANNEL]_API_KEY:}
```

### Prompt: Add outbound adapter for external service

```
Create an outbound adapter for an external service following Hexagonal Architecture.

Requirements:
1. Create interface (port) in domain/port/outbound/
2. Create adapter implementation in infrastructure/adapter/outbound/
3. Use @ConfigurationProperties for configuration
4. Use @ConditionalOnProperty for conditional loading
5. Adapter should implement the domain port interface
6. Do NOT modify existing domain code

Domain Port (interface):
public interface ExternalServicePort {
    Result doSomething(Request request);
}

Infrastructure Adapter:
public class ExternalServiceAdapter implements ExternalServicePort {
    private final String apiKey;
    
    public ExternalServiceAdapter(String apiKey) {
        this.apiKey = apiKey;
    }
    
    @Override
    public Result doSomething(Request request) {
        // Call external API
    }
}

Configuration:
@Bean
@ConditionalOnProperty(
    prefix = "external.service",
    name = "enabled",
    havingValue = "true"
)
public ExternalServicePort externalServiceAdapter(ExternalServiceProperties props) {
    return new ExternalServiceAdapter(props.apiKey());
}
```

---

## 5. Validation Chain Pattern

### Prompt: Create validation chain with Chain of Responsibility

```
Implement Chain of Responsibility pattern for validation.

Requirements:
1. Create abstract validator with next handler
2. Create concrete validators for each rule
3. Create ValidatorChain builder
4. Each validator can pass to next or return errors
5. Validators are sorted by order and auto-chained
6. Do NOT modify existing validation code

AbstractValidator:
public abstract class AbstractNotificationValidator implements NotificationValidator {
    protected NotificationValidator nextValidator;
    
    @Override
    public NotificationValidator setNext(NotificationValidator next) {
        this.nextValidator = next;
        return next;
    }
    
    @Override
    public ValidationResult validate(NotificationAggregate notification) {
        // Perform this validator's validation
        ValidationResult result = doValidate(notification);
        
        // If validation failed and should stop chain, return immediately
        if (!result.isValid() && stopOnFailure()) {
            return result;
        }
        
        // Continue to next validator in chain
        if (nextValidator != null) {
            ValidationResult nextResult = nextValidator.validate(notification);
            return result.merge(nextResult);
        }
        
        return result;
    }
    
    protected abstract ValidationResult doValidate(NotificationAggregate notification);
    
    protected boolean stopOnFailure() {
        return false; // Collect all errors by default
    }
}

ValidatorChain with Builder:
public class ValidatorChain {
    private final NotificationValidator firstValidator;
    private final List<NotificationValidator> validators;
    
    private ValidatorChain(List<NotificationValidator> validators) {
        this.validators = List.copyOf(validators);
        this.firstValidator = buildChain(validators);
    }
    
    public ValidationResult validate(NotificationAggregate notification) {
        if (firstValidator == null) {
            return ValidationResult.success();
        }
        return firstValidator.validate(notification);
    }
    
    private NotificationValidator buildChain(List<NotificationValidator> validators) {
        if (validators.isEmpty()) return null;
        
        // Sort by order
        List<NotificationValidator> sorted = new ArrayList<>(validators);
        sorted.sort(Comparator.comparingInt(NotificationValidator::getOrder));
        
        // Build chain
        NotificationValidator first = sorted.get(0);
        NotificationValidator current = first;
        
        for (int i = 1; i < sorted.size(); i++) {
            current = current.setNext(sorted.get(i));
        }
        
        return first;
    }
    
    public static Builder builder() {
        return new Builder();
    }
    
    public static class Builder {
        private final List<NotificationValidator> validators = new ArrayList<>();
        
        public Builder addValidator(NotificationValidator validator) {
            if (validator != null) {
                validators.add(validator);
            }
            return this;
        }
        
        public ValidatorChain build() {
            return new ValidatorChain(validators);
        }
    }
}

Spring Configuration with IoC/DI:
@Configuration
public class ValidationStrategyConfiguration {
    
    @Bean
    public RequiredFieldsValidator requiredFieldsValidator() {
        return new RequiredFieldsValidator();
    }
    
    @Bean
    public RecipientFormatValidator recipientFormatValidator(
            ChannelValidationRegistry registry) {
        return new RecipientFormatValidator(registry);
    }
    
    @Bean
    public ContentLengthValidator contentLengthValidator(
            ChannelValidationRegistry registry) {
        return new ContentLengthValidator(registry);
    }
    
    @Bean
    public ScheduleValidator scheduleValidator() {
        return new ScheduleValidator();
    }
    
    @Bean
    public ValidatorChain validatorChain(
            RequiredFieldsValidator requiredFieldsValidator,
            RecipientFormatValidator recipientFormatValidator,
            ContentLengthValidator contentLengthValidator,
            ScheduleValidator scheduleValidator) {
        return ValidatorChain.builder()
            .addValidator(requiredFieldsValidator)
            .addValidator(recipientFormatValidator)
            .addValidator(contentLengthValidator)
            .addValidator(scheduleValidator)
            .build();
    }
}
```

---

## 5.1. Strategy Pattern with IoC/DI (Replacing Switch/Case)

### Prompt: Use Strategy Pattern to eliminate switch/case logic

```
Refactor switch/case or if/else logic to use Strategy Pattern with IoC/DI.

This pattern is ideal when:
- You have logic that branches based on a type/enum (switch/case on channel, type, etc.)
- Each branch has different validation, processing, or business rules
- You want to add new types without modifying existing code (Open/Closed Principle)

Steps to implement:

1. CREATE STRATEGY INTERFACE in domain layer:
   public interface ChannelValidationStrategy {
       NotificationChannel getChannel();
       ValidationResult validateRecipient(String recipientAddress);
       ValidationResult validateContent(NotificationAggregate notification);
   }

2. CREATE REGISTRY INTERFACE:
   public interface ChannelValidationRegistry {
       Optional<ChannelValidationStrategy> getStrategy(NotificationChannel channel);
       
       default ChannelValidationStrategy getStrategyOrThrow(NotificationChannel channel) {
           return getStrategy(channel)
               .orElseThrow(() -> new IllegalArgumentException(
                   "No strategy registered for channel: " + channel));
       }
   }

3. CREATE STRATEGY IMPLEMENTATIONS (one per channel):
   public class EmailValidationStrategy implements ChannelValidationStrategy {
       private static final Pattern EMAIL_PATTERN = Pattern.compile("...");
       private static final int SUBJECT_MAX = 200;
       private static final int BODY_MAX = 1_000_000;
       
       @Override
       public NotificationChannel getChannel() {
           return NotificationChannel.EMAIL;
       }
       
       @Override
       public ValidationResult validateRecipient(String recipientAddress) {
           if (!EMAIL_PATTERN.matcher(recipientAddress).matches()) {
               return ValidationResult.invalid("INVALID_EMAIL_FORMAT", "...");
           }
           return ValidationResult.success();
       }
       
       @Override
       public ValidationResult validateContent(NotificationAggregate notification) {
           // Email-specific content validation
       }
   }
   
   // Create similar classes for SMS, PUSH, ZALO, IN_APP

4. CREATE REGISTRY IMPLEMENTATION with auto-discovery:
   public class DefaultChannelValidationRegistry implements ChannelValidationRegistry {
       private final Map<NotificationChannel, ChannelValidationStrategy> strategies;
       
       // Constructor injection - Spring will inject all ChannelValidationStrategy beans
       public DefaultChannelValidationRegistry(List<ChannelValidationStrategy> strategyList) {
           this.strategies = new EnumMap<>(NotificationChannel.class);
           
           for (ChannelValidationStrategy strategy : strategyList) {
               NotificationChannel channel = strategy.getChannel();
               if (strategies.containsKey(channel)) {
                   throw new IllegalStateException(
                       "Duplicate strategy for channel: " + channel);
               }
               strategies.put(channel, strategy);
           }
       }
       
       @Override
       public Optional<ChannelValidationStrategy> getStrategy(NotificationChannel channel) {
           return Optional.ofNullable(strategies.get(channel));
       }
   }

5. CREATE SPRING CONFIGURATION for auto-discovery:
   @Configuration
   public class ValidationStrategyConfiguration {
       
       // Register all strategies as beans
       @Bean
       public ChannelValidationStrategy emailValidationStrategy() {
           return new EmailValidationStrategy();
       }
       
       @Bean
       public ChannelValidationStrategy smsValidationStrategy() {
           return new SmsValidationStrategy();
       }
       
       @Bean
       public ChannelValidationStrategy pushValidationStrategy() {
           return new PushValidationStrategy();
       }
       
       @Bean
       public ChannelValidationStrategy zaloValidationStrategy() {
           return new ZaloValidationStrategy();
       }
       
       @Bean
       public ChannelValidationStrategy inAppValidationStrategy() {
           return new InAppValidationStrategy();
       }
       
       // Registry auto-discovers all ChannelValidationStrategy beans
       @Bean
       public ChannelValidationRegistry channelValidationRegistry(
               List<ChannelValidationStrategy> strategies) {
           return new DefaultChannelValidationRegistry(strategies);
       }
   }

6. REFACTOR VALIDATORS to use registry instead of switch:
   
   BEFORE (with switch):
   public class RecipientFormatValidator extends AbstractNotificationValidator {
       @Override
       protected ValidationResult doValidate(NotificationAggregate notification) {
           String address = notification.getRecipientAddress();
           NotificationChannel channel = notification.getChannel();
           
           return switch (channel) {
               case EMAIL -> validateEmail(address);
               case SMS -> validatePhone(address);
               case PUSH -> validateDeviceToken(address);
               case ZALO -> validateZaloId(address);
               case IN_APP -> validateUserId(address);
           };
       }
       
       private ValidationResult validateEmail(String email) { /* ... */ }
       private ValidationResult validatePhone(String phone) { /* ... */ }
       // ... more private methods
   }
   
   AFTER (with Strategy + IoC/DI):
   public class RecipientFormatValidator extends AbstractNotificationValidator {
       private final ChannelValidationRegistry validationRegistry;
       
       public RecipientFormatValidator(ChannelValidationRegistry validationRegistry) {
           this.validationRegistry = validationRegistry;
       }
       
       @Override
       protected ValidationResult doValidate(NotificationAggregate notification) {
           return validationRegistry
               .getStrategyOrThrow(notification.getChannel())
               .validateRecipient(notification.getRecipientAddress());
       }
   }

Benefits:
- ✅ NO switch/case statements - strategy resolved at runtime
- ✅ Open/Closed Principle - add new channels without modifying existing code
- ✅ Single Responsibility - each strategy handles ONE channel
- ✅ Auto-discovery via Spring DI - just create a new @Bean
- ✅ Easy testing - test each strategy independently
- ✅ Type-safe - compiler ensures all channels have strategies

To add a new channel:
1. Create new strategy class implementing ChannelValidationStrategy
2. Add @Bean method in ValidationStrategyConfiguration
3. Done! No other code changes needed.
```

---

## 5.2. Composite Pattern with DI for Configuration Loading

### Prompt: Implement hierarchical configuration loading with Composite Pattern

```
Implement a hierarchical configuration loading system using Composite Pattern with Spring DI.

This pattern is ideal when:
- Configuration comes from multiple sources (properties, database, Redis, env vars)
- Each source has a priority (higher overrides lower)
- Sources should be conditionally enabled/disabled
- New sources can be added without modifying existing code

Architecture (Hexagonal):
- PORT: ConfigRepository interface in domain layer
- ADAPTERS: RedisConfigRepository, DatabaseConfigRepository, etc. in infrastructure
- COMPOSITE: CompositeConfigRepository combines all adapters

Priority Order (example):
- Redis (400) - runtime overrides, instant propagation
- Environment (300) - system properties (-D), env vars
- Database (200) - persistent runtime config
- Properties (100) - defaults from application.properties

Steps to implement:

1. CREATE PORT INTERFACE in domain layer:
   public interface ConfigRepository {
       Optional<String> get(String key);
       Map<String, String> getByPrefix(String prefix);
       Set<String> getKeys();
       int getPriority();          // For ordering
       String getSourceName();     // For logging
       boolean isAvailable();      // Health check
       default void refresh() {}   // Reload cache
   }

2. CREATE ADAPTER IMPLEMENTATIONS in infrastructure layer:
   
   // Properties Adapter (lowest priority)
   public class PropertiesConfigRepository implements ConfigRepository {
       private final Environment environment;
       private final int priority;
       
       @Override
       public int getPriority() { return priority; }  // 100
       
       @Override
       public Optional<String> get(String key) {
           return Optional.ofNullable(environment.getProperty(key));
       }
   }
   
   // Database Adapter (persistent runtime)
   public class DatabaseConfigRepository implements ConfigRepository {
       private final JdbcTemplate jdbcTemplate;
       
       @Override
       public int getPriority() { return 200; }
       // SQL queries to notification_config table
   }
   
   // Environment Adapter (env vars, system props)
   public class EnvironmentConfigRepository implements ConfigRepository {
       @Override
       public int getPriority() { return 300; }
       
       @Override
       public Optional<String> get(String key) {
           // Try System.getProperty first, then System.getenv
           String value = System.getProperty(key);
           if (value == null) {
               value = System.getenv(toEnvKey(key));
           }
           return Optional.ofNullable(value);
       }
       
       // notification.sender.smtp.enabled → NOTIFICATION_SENDER_SMTP_ENABLED
       private String toEnvKey(String propertyKey) {
           return propertyKey.toUpperCase().replace('.', '_');
       }
   }
   
   // Redis Adapter (highest priority - runtime overrides)
   public class RedisConfigRepository implements ConfigRepository {
       private final RedisTemplate<String, Object> redisTemplate;
       private static final String CONFIG_PREFIX = "config:";
       
       @Override
       public int getPriority() { return 400; }
       
       @Override
       public Optional<String> get(String key) {
           Object value = redisTemplate.opsForValue().get(CONFIG_PREFIX + key);
           return Optional.ofNullable(value).map(String::valueOf);
       }
       
       // Write operations for runtime updates
       public void set(String key, String value, long ttlSeconds) {
           redisTemplate.opsForValue().set(
               CONFIG_PREFIX + key, value, ttlSeconds, TimeUnit.SECONDS);
       }
   }

3. CREATE COMPOSITE in infrastructure layer:
   public class CompositeConfigRepository implements ConfigRepository {
       private final List<ConfigRepository> repositories;
       
       public CompositeConfigRepository(List<ConfigRepository> repositories) {
           // Sort by priority descending (highest first)
           this.repositories = repositories.stream()
               .filter(ConfigRepository::isAvailable)
               .sorted(Comparator.comparingInt(ConfigRepository::getPriority).reversed())
               .toList();
       }
       
       @Override
       public Optional<String> get(String key) {
           // Return first non-empty value (highest priority wins)
           for (ConfigRepository repo : repositories) {
               Optional<String> value = repo.get(key);
               if (value.isPresent()) {
                   return value;
               }
           }
           return Optional.empty();
       }
       
       public List<String> getActiveSources() {
           return repositories.stream()
               .map(ConfigRepository::getSourceName)
               .toList();
       }
   }

4. CREATE AUTO-CONFIGURATION with conditional beans:
   @Configuration
   public class ConfigRepositoryAutoConfiguration {
       
       // Adapter beans with @Order for priority
       @Bean
       @Order(100)
       public ConfigRepository propertiesConfigRepository(Environment env) {
           return new PropertiesConfigRepository(env, 100);
       }
       
       @Bean
       @Order(200)
       @ConditionalOnBean(JdbcTemplate.class)
       @ConditionalOnProperty(prefix = "notification.config.database", 
                              name = "enabled", havingValue = "true")
       public ConfigRepository databaseConfigRepository(JdbcTemplate jdbc) {
           return new DatabaseConfigRepository(jdbc, "notification_config", 200);
       }
       
       @Bean
       @Order(300)
       @ConditionalOnProperty(prefix = "notification.config.environment",
                              name = "enabled", havingValue = "true", 
                              matchIfMissing = true)
       public ConfigRepository environmentConfigRepository() {
           return new EnvironmentConfigRepository(300);
       }
       
       @Bean
       @Order(400)
       @ConditionalOnBean(RedisTemplate.class)
       @ConditionalOnProperty(prefix = "notification.cache.redis",
                              name = "enabled", havingValue = "true")
       public ConfigRepository redisConfigRepository(RedisTemplate<String, Object> redis) {
           return new RedisConfigRepository(redis, 400);
       }
       
       // PRIMARY composite bean - auto-discovers all ConfigRepository beans
       @Bean
       @Primary
       public ConfigRepository compositeConfigRepository(List<ConfigRepository> repos) {
           // Filter out composite itself to avoid circular reference
           List<ConfigRepository> adapters = repos.stream()
               .filter(r -> !(r instanceof CompositeConfigRepository))
               .toList();
           return new CompositeConfigRepository(adapters);
       }
   }

5. CONFIGURATION in application.properties:
   # Config Repository Sources
   # Priority: Redis (400) > Environment (300) > Database (200) > Properties (100)
   notification.config.environment.enabled=true
   notification.config.database.enabled=true
   notification.cache.redis.enabled=false  # Enable for Redis source

Benefits:
- ✅ Hexagonal Architecture - Port in domain, Adapters in infrastructure
- ✅ Composite Pattern - Multiple sources combined as one
- ✅ Strategy Pattern - Each source is interchangeable
- ✅ DI Auto-discovery - Spring injects List<ConfigRepository>
- ✅ Conditional Loading - @ConditionalOnProperty enables/disables sources
- ✅ Open/Closed - Add new sources without modifying existing code
- ✅ Runtime Updates - Redis allows instant config changes

To add a new config source:
1. Create adapter implementing ConfigRepository
2. Add @Bean method with @Order and @ConditionalOnProperty
3. Done! CompositeConfigRepository auto-discovers it.
```

---

## 6. Domain Events Pattern

### Prompt: Add domain event publishing

```
Add domain event publishing to the application following DDD principles.

Requirements:
1. Create domain event interface/base class
2. Create event publisher port in domain layer
3. Create Spring event publisher adapter in infrastructure
4. Create event listener with @ConditionalOnProperty
5. Do NOT modify existing domain entities

Domain Event:
public record YourDomainEvent(
    String aggregateId,
    Instant occurredAt,
    // event data
) {}

Publisher Port (domain layer):
public interface DomainEventPublisher {
    void publish(Object event);
}

Publisher Adapter (infrastructure):
public class SpringDomainEventPublisher implements DomainEventPublisher {
    private final ApplicationEventPublisher publisher;
    
    @Override
    public void publish(Object event) {
        publisher.publishEvent(event);
    }
}

Event Listener (conditionally enabled):
@Bean
@ConditionalOnProperty(
    prefix = "your.feature.event-bus",
    name = "enabled",
    havingValue = "true"
)
public YourEventListener eventListener() {
    return new YourEventListener();
}
```

---

## 7. Repository Pattern

### Prompt: Add new repository following Hexagonal Architecture

```
Add a new repository following Hexagonal Architecture with DDD.

Requirements:
1. Create repository port (interface) in domain/port/outbound/
2. Create JPA entity in infrastructure/adapter/outbound/persistence/
3. Create Spring Data JPA repository interface
4. Create adapter implementing domain port
5. Do NOT modify existing repositories

Domain Port:
public interface YourRepository {
    Optional<YourAggregate> findById(YourId id);
    YourAggregate save(YourAggregate aggregate);
    void delete(YourId id);
}

JPA Entity:
@Entity
@Table(name = "your_table")
public class YourEntity {
    @Id
    private String id;
    // fields with JPA annotations
}

Spring Data Repository:
public interface YourJpaRepository extends JpaRepository<YourEntity, String> {
    // custom queries
}

Adapter:
@Component
public class JpaYourRepository implements YourRepository {
    private final YourJpaRepository jpaRepository;
    private final YourMapper mapper;
    
    @Override
    public Optional<YourAggregate> findById(YourId id) {
        return jpaRepository.findById(id.value())
            .map(mapper::toDomain);
    }
}
```

---

## Quick Reference: Standard Patterns

### Configuration Properties Template

```java
@ConfigurationProperties(prefix = "your.module")
public record YourModuleProperties(
    FeatureOneProperties featureOne,
    FeatureTwoProperties featureTwo
) {
    public record FeatureOneProperties(
        @DefaultValue("false") boolean enabled,
        @DefaultValue("default-value") String someProperty
    ) {}
    
    public record FeatureTwoProperties(
        @DefaultValue("true") boolean enabled,
        @DefaultValue("100") int limit
    ) {}
}
```

### Auto-Configuration Template

```java
@Configuration
@EnableConfigurationProperties(YourModuleProperties.class)
public class YourModuleAutoConfiguration {
    
    private static final Logger log = LoggerFactory.getLogger(YourModuleAutoConfiguration.class);
    
    @Bean
    @ConditionalOnProperty(
        prefix = "your.module.feature-one",
        name = "enabled",
        havingValue = "true"
    )
    public FeatureOneService featureOneService(YourModuleProperties properties) {
        log.info("Configuring Feature One with: {}", properties.featureOne());
        return new FeatureOneService(properties.featureOne().someProperty());
    }
    
    @Bean
    @ConditionalOnProperty(
        prefix = "your.module.feature-two",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true  // enabled by default
    )
    public FeatureTwoService featureTwoService(YourModuleProperties properties) {
        log.info("Configuring Feature Two");
        return new FeatureTwoService(properties.featureTwo().limit());
    }
}
```

### application.properties Template

```properties
# Feature One - disabled by default
your.module.feature-one.enabled=false
your.module.feature-one.some-property=custom-value

# Feature Two - enabled by default (matchIfMissing=true)
your.module.feature-two.enabled=true
your.module.feature-two.limit=200
```

---

## Best Practices

1. **Never modify existing code** - Create new classes that extend or implement existing interfaces
2. **Use composition over inheritance** - Wrap existing services instead of extending them
3. **Feature toggles** - Always add enabled flag for new features
4. **Configuration first** - Design configuration before implementation
5. **Ports and adapters** - Keep domain clean, put integration code in infrastructure
6. **Immutable configuration** - Use Java records for properties
7. **Explicit over implicit** - Use explicit `@ConditionalOnProperty` format with named parameters
8. **Strategy over switch/case** - Use Strategy Pattern with IoC/DI to eliminate branching logic
9. **Auto-discovery with DI** - Let Spring inject `List<YourInterface>` to auto-discover all implementations
10. **Open/Closed Principle** - Design for extension without modification

---

## Common Patterns Summary

### When to Use Each Pattern

| Pattern | Use When | Benefit |
|---------|----------|---------|
| **@ConfigurationProperties** | Managing configuration | Type-safe, IDE autocomplete, validation |
| **@ConditionalOnProperty** | Feature toggles | Runtime enable/disable without code changes |
| **Chain of Responsibility** | Sequential validation/processing | Flexible ordering, error accumulation |
| **Strategy Pattern** | Branching logic (switch/case) | Open/Closed, easy to extend |
| **Registry with Auto-discovery** | Managing multiple strategies | No manual registration needed |
| **Ports and Adapters** | External integrations | Clean domain, testable, swappable |
| **Domain Events** | Decoupled communication | Loose coupling, async processing |

---

## Troubleshooting

### Issue: Strategies not being discovered

**Problem:** Registry is empty or missing strategies

**Solution:** 
```java
// Check that strategies are @Bean methods
@Bean
public ChannelValidationStrategy emailValidationStrategy() {
    return new EmailValidationStrategy();
}

// Registry constructor should use List<Interface>
public DefaultRegistry(List<ChannelValidationStrategy> strategies) {
    // Spring will inject ALL beans of this type
}
```

### Issue: Circular dependency with validators

**Problem:** ValidatorA depends on ValidatorB which depends on ValidatorA

**Solution:**
```java
// Use registry pattern to break circular dependency
// Instead of injecting validators directly, inject registry

@Bean
public ValidatorChain validatorChain(
        ChannelValidationRegistry registry,  // Inject registry, not individual validators
        RequiredFieldsValidator required) {
    return ValidatorChain.builder()
        .addValidator(required)
        .addValidator(new RecipientFormatValidator(registry))
        .addValidator(new ContentLengthValidator(registry))
        .build();
}
```

### Issue: Switch statement not covering all cases

**Problem:** `the switch expression does not cover all possible input values`

**Solution:**
```java
// Option 1: Add missing cases
return switch (channel) {
    case EMAIL -> handleEmail();
    case SMS -> handleSms();
    case IN_APP -> handleInApp();  // Don't forget new enum values!
};

// Option 2: Use Strategy Pattern instead (RECOMMENDED)
// Eliminates the switch entirely - see section 5.1
return registry.getStrategyOrThrow(channel).handle();
```
