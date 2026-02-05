# Notification System

Enterprise-grade multi-channel notification system built with Spring Boot 3 and JDK 21.
Follows **Domain-Driven Design (DDD)** and **Hexagonal Architecture** principles.

## Architecture

```
┌─────────────────────────────────────────────────────────────────────────────────────┐
│                              NOTIFICATION SYSTEM                                     │
├─────────────────────────────────────────────────────────────────────────────────────┤
│                                                                                      │
│  ┌──────────────┐    ┌──────────────┐    ┌──────────────┐    ┌──────────────┐       │
│  │   REST API   │    │  Event Bus   │    │   Scheduler  │    │   Admin UI   │       │
│  └──────┬───────┘    └──────┬───────┘    └──────┬───────┘    └──────┬───────┘       │
│         │                   │                   │                   │               │
│         └───────────────────┴───────────────────┴───────────────────┘               │
│                                      │                                               │
│                          ┌───────────▼───────────┐                                  │
│                          │  NotificationFacade   │  ◄── Facade Pattern              │
│                          └───────────┬───────────┘                                  │
│                                      │                                               │
│                          ┌───────────▼───────────┐                                  │
│                          │  NotificationService  │  ◄── Orchestrator                │
│                          └───────────┬───────────┘                                  │
│                                      │                                               │
│                          ┌───────────▼───────────┐                                  │
│                          │   SenderFactory       │  ◄── Abstract Factory            │
│                          └───────────┬───────────┘                                  │
│                                      │                                               │
│    ┌─────────────┬───────────────────┼───────────────────┬─────────────┐            │
│    ▼             ▼                   ▼                   ▼             ▼            │
│ ┌──────┐    ┌────────┐         ┌──────────┐        ┌────────┐    ┌────────┐         │
│ │ SMTP │    │ Twilio │         │ AWS SES  │        │Firebase│    │ Zalo   │         │
│ │Sender│    │ Sender │         │  Sender  │        │ Sender │    │ Sender │         │
│ └──────┘    └────────┘         └──────────┘        └────────┘    └────────┘         │
└─────────────────────────────────────────────────────────────────────────────────────┘
```

## Hexagonal Architecture (Ports & Adapters)

```
                    ┌─────────────────────────────────────────────┐
                    │              INFRASTRUCTURE                  │
                    │  ┌───────────────────────────────────────┐  │
   Inbound          │  │           APPLICATION                 │  │          Outbound
   Adapters         │  │  ┌─────────────────────────────────┐  │  │          Adapters
                    │  │  │           DOMAIN                │  │  │
 ┌────────────┐     │  │  │                                 │  │  │     ┌────────────┐
 │ REST API   │────►│  │  │  ┌───────────┐  ┌───────────┐  │  │  │────►│ SMTP/SES   │
 └────────────┘     │  │  │  │ Aggregate │  │  Domain   │  │  │  │     └────────────┘
                    │  │  │  │           │  │  Service  │  │  │  │
 ┌────────────┐     │  │  │  └───────────┘  └───────────┘  │  │  │     ┌────────────┐
 │ Scheduler  │────►│  │  │                                 │  │  │────►│ Twilio SMS │
 └────────────┘     │  │  │  ┌───────────┐  ┌───────────┐  │  │  │     └────────────┘
                    │  │  │  │ Validator │  │   Event   │  │  │  │
 ┌────────────┐     │  │  │  │   Chain   │  │ Publisher │  │  │  │     ┌────────────┐
 │ Event Bus  │────►│  │  │  └───────────┘  └───────────┘  │  │  │────►│ Firebase   │
 └────────────┘     │  │  │                                 │  │  │     └────────────┘
                    │  │  └─────────────────────────────────┘  │  │
                    │  └───────────────────────────────────────┘  │     ┌────────────┐
                    │                                              │────►│ PostgreSQL │
                    └─────────────────────────────────────────────┘     └────────────┘
```

## Project Structure (DDD + Hexagonal)

```
src/main/java/com/sample/notif/
├── application/                              # APPLICATION LAYER
│   ├── facade/                               # Facade pattern (simplified API)
│   │   └── NotificationFacade.java
│   ├── port/
│   │   └── inbound/                          # Input ports (use cases)
│   │       ├── SendNotificationUseCase.java
│   │       ├── QueryNotificationUseCase.java
│   │       ├── ManageNotificationUseCase.java
│   │       └── ManageTemplateUseCase.java
│   └── service/                              # Application services
│       ├── NotificationApplicationService.java
│       ├── NotificationOrchestrator.java
│       ├── NotificationQueryService.java
│       └── TemplateApplicationService.java
│
├── domain/                                   # DOMAIN LAYER (Core Business Logic)
│   ├── aggregate/
│   │   ├── notification/                     # Notification Aggregate Root
│   │   │   ├── NotificationAggregate.java
│   │   │   ├── NotificationContent.java
│   │   │   ├── NotificationId.java
│   │   │   ├── NotificationMetadata.java
│   │   │   ├── RecipientId.java
│   │   │   └── event/                        # Domain Events
│   │   │       ├── NotificationCreatedEvent.java
│   │   │       ├── NotificationSentEvent.java
│   │   │       └── NotificationFailedEvent.java
│   │   └── template/                         # Template Aggregate Root
│   │       ├── TemplateAggregate.java
│   │       ├── TemplateContent.java
│   │       └── TemplateId.java
│   ├── port/
│   │   └── outbound/                         # Output ports (domain interfaces)
│   │       ├── NotificationRepository.java
│   │       ├── TemplateRepository.java
│   │       ├── NotificationSenderPort.java
│   │       ├── NotificationSenderFactory.java
│   │       ├── RateLimiterPort.java
│   │       ├── TemplateRendererPort.java
│   │       ├── ConfigRepository.java
│   │       └── DomainEventPublisher.java
│   ├── service/                              # Domain services
│   │   └── NotificationDomainService.java
│   ├── shared/
│   │   ├── enums/                            # Domain enums
│   │   └── event/                            # Base event classes
│   └── validation/                           # Validators (Chain of Responsibility)
│       ├── ValidatorChain.java
│       ├── NotificationValidator.java
│       ├── RequiredFieldsValidator.java
│       ├── RecipientFormatValidator.java
│       ├── ContentLengthValidator.java
│       └── ScheduleValidator.java
│
├── infrastructure/                           # INFRASTRUCTURE LAYER
│   ├── adapter/
│   │   ├── inbound/                          # Driving adapters (input)
│   │   │   ├── rest/                         # REST controllers
│   │   │   │   ├── NotificationController.java
│   │   │   │   ├── TemplateController.java
│   │   │   │   └── GlobalExceptionHandler.java
│   │   │   └── scheduler/                    # Scheduled tasks
│   │   │       └── NotificationScheduler.java
│   │   └── outbound/                         # Driven adapters (output)
│   │       ├── config/                       # Configuration adapters
│   │       │   ├── CompositeConfigRepository.java
│   │       │   ├── DatabaseConfigRepository.java
│   │       │   ├── PropertiesConfigRepository.java
│   │       │   └── VaultConfigRepository.java
│   │       ├── messaging/                    # Messaging adapters
│   │       │   ├── EmailSenderAdapter.java
│   │       │   ├── AwsSesSenderAdapter.java
│   │       │   ├── SmsSenderAdapter.java
│   │       │   ├── PushSenderAdapter.java
│   │       │   ├── ZaloSenderAdapter.java
│   │       │   ├── DefaultSenderFactory.java
│   │       │   ├── ThymeleafTemplateRenderer.java
│   │       │   ├── InMemoryRateLimiter.java
│   │       │   ├── SpringDomainEventPublisher.java
│   │       │   └── NotificationDomainEventListener.java
│   │       └── persistence/                  # Persistence adapters
│   │           ├── JpaNotificationRepository.java
│   │           ├── JpaTemplateRepository.java
│   │           ├── NotificationEntity.java
│   │           ├── TemplateEntity.java
│   │           └── NotificationMapper.java
│   └── config/                               # Spring configuration
│       ├── ApplicationConfig.java
│       ├── SenderAutoConfiguration.java
│       ├── FeatureAutoConfiguration.java
│       ├── RestApiAutoConfiguration.java
│       ├── NotificationSenderProperties.java
│       └── NotificationFeatureProperties.java
│
└── NotificationApplication.java              # Spring Boot main class
```

## Design Patterns Used

| Pattern | Implementation | Purpose |
|---------|---------------|---------|
| **Facade** | `NotificationFacade` | Simplified interface for external clients |
| **Abstract Factory** | `SenderFactory`, `DefaultSenderFactory` | Create notification senders without specifying concrete classes |
| **Strategy** | `ConfigRepository`, `NotificationSenderPort` | Interchangeable algorithms for config sources and senders |
| **Chain of Responsibility** | `ValidatorChain`, `NotificationValidator` | Sequential validation with each validator handling specific rules |
| **Composite** | `CompositeConfigRepository` | Treat multiple config sources as one |
| **Adapter** | All Sender implementations | Adapt external SDKs to common interface |
| **Observer** | `DomainEventPublisher`, `NotificationDomainEventListener` | Event-driven architecture |
| **Builder** | `NotificationFacade.NotificationBuilder` | Fluent API for building notifications |

## SOLID Principles

- **Single Responsibility**: Each class has one reason to change
- **Open/Closed**: New senders/validators can be added without modifying existing code
- **Liskov Substitution**: All senders implement `NotificationSenderPort` interface
- **Interface Segregation**: Small, focused interfaces (ports)
- **Dependency Inversion**: Domain depends on abstractions (ports), not implementations

## Features

- ✅ Multi-channel support: Email, SMS, Push, Zalo
- ✅ Multiple providers per channel with automatic failover
- ✅ Template-based content with Thymeleaf
- ✅ Rate limiting per recipient/channel
- ✅ Async and batch processing
- ✅ Scheduled notifications
- ✅ Event-driven architecture with audit logging
- ✅ Configurable from Properties, Database, or Vault
- ✅ Feature toggles for REST API, Event Bus, Scheduler

## Feature Toggles

Enable/disable features via configuration:

```properties
# REST API endpoints
notification.feature.rest-api.enabled=true

# Event Bus (domain event listeners)
notification.feature.event-bus.enabled=true
notification.feature.event-bus.async=true

# Scheduler (background tasks)
notification.feature.scheduler.enabled=true
notification.feature.scheduler.batch-size=50
```

## Sender Configuration

All senders use `@ConfigurationProperties` and `@ConditionalOnProperty`:

```properties
# SMTP Email
notification.sender.smtp.enabled=true
notification.sender.smtp.from=noreply@example.com
notification.sender.smtp.from-name=Notification Service

# AWS SES
notification.sender.aws-ses.enabled=false
notification.sender.aws-ses.region=us-east-1
notification.sender.aws-ses.access-key=${AWS_ACCESS_KEY}
notification.sender.aws-ses.secret-key=${AWS_SECRET_KEY}

# Twilio SMS
notification.sender.twilio.enabled=false
notification.sender.twilio.account-sid=${TWILIO_ACCOUNT_SID}
notification.sender.twilio.auth-token=${TWILIO_AUTH_TOKEN}
notification.sender.twilio.from-number=${TWILIO_FROM_NUMBER}

# Firebase Push
notification.sender.firebase.enabled=false
notification.sender.firebase.credentials-path=${FIREBASE_CREDENTIALS_PATH}

# Zalo
notification.sender.zalo.enabled=false
notification.sender.zalo.access-token=${ZALO_ACCESS_TOKEN}
```

## Dynamic Configuration Loading

The project loads configuration dynamically through a **ConfigRepository** port with multiple strategy implementations combined by a **CompositeConfigRepository**.

### Sources and Priority

Active sources are combined with the following priority (highest first):

| Priority | Source                     | Description                                                    |
|----------|----------------------------|----------------------------------------------------------------|
| **400**  | `RedisConfigRepository`    | Real-time config updates, instant propagation across instances |
| **300**  | `EnvironmentConfigRepository` | System Properties (`-D`) and Environment Variables          |
| **200**  | `DatabaseConfigRepository` | Runtime configuration stored in `notification_config` table   |
| **100**  | `PropertiesConfigRepository` | Spring Environment (`application.properties`, `.env` files) |

```
Config Lookup: Redis → Environment → Database → Properties
                ▲          ▲            ▲           ▲
              (400)      (300)        (200)       (100)
            Runtime    -D flags    DB Table     Defaults
            Override   Env Vars    Runtime      app.props
```

All lookups go through CompositeConfigRepository:

- `get(key)` → iterates repositories in priority order and returns the first non-empty value
- `getByPrefix(prefix)` → merges values from all sources, where higher priority overwrites lower ones
- `getKeys()` → union of keys across all sources

### Wiring in ApplicationConfig

The composite repository is created in [src/main/java/com/sample/notif/infrastructure/config/ApplicationConfig.java](src/main/java/com/sample/notif/infrastructure/config/ApplicationConfig.java):

```java
@Bean
public ConfigRepository configRepository(
        Environment environment,
        JdbcTemplate jdbcTemplate,
        @Autowired(required = false) RedisTemplate<String, Object> redisTemplate,
        RedisCacheProperties redisCacheProperties) {
    
    CompositeConfigRepository.Builder builder = CompositeConfigRepository.builder();
    
    // Priority 100: Properties (defaults from application.properties)
    builder.addRepository(new PropertiesConfigRepository(environment, 100));
    
    // Priority 200: Database (persistent runtime config)
    builder.addRepository(new DatabaseConfigRepository(jdbcTemplate, "notification_config", 200, 60000));
    
    // Priority 300: Environment variables and System properties
    builder.addRepository(new EnvironmentConfigRepository(300));
    
    // Priority 400: Redis (highest - for runtime config changes)
    if (redisCacheProperties.enabled() && redisTemplate != null) {
        builder.addRepository(new RedisConfigRepository(redisTemplate, 400));
    }
    
    return builder.build();
}
```

### Using Redis for Runtime Config Updates

When Redis is enabled, you can update configuration at runtime without restarting:

```java
@Autowired
private RedisConfigRepository redisConfigRepository;

// Set a runtime config (1 hour TTL by default)
redisConfigRepository.set("notification.sender.email.enabled", "false");

// Set with custom TTL (5 minutes)
redisConfigRepository.set("notification.rate-limit.max-per-minute", "50", 300);

// Delete a runtime override (falls back to lower priority sources)
redisConfigRepository.delete("notification.sender.email.enabled");
```

### Environment Variable Mapping

Environment variables are automatically mapped from property format:

| Property Key                              | Environment Variable                      |
|-------------------------------------------|-------------------------------------------|
| `notification.sender.smtp.enabled`        | `NOTIFICATION_SENDER_SMTP_ENABLED`        |
| `notification.cache.redis.host`           | `NOTIFICATION_CACHE_REDIS_HOST`           |
| `spring.datasource.url`                   | `SPRING_DATASOURCE_URL`                   |

### Database-backed Configuration

DatabaseConfigRepository reads configuration from a table (default `notification_config`) and caches it in memory:

- Query: `SELECT config_key, config_value FROM notification_config WHERE active = true`
- Values are loaded into a `ConcurrentHashMap` cache
- Cache is refreshed lazily every `cacheTimeMs` (default 60 seconds)

Example table definition:

```sql
CREATE TABLE notification_config (
  config_key   VARCHAR(255) PRIMARY KEY,
  config_value TEXT         NOT NULL,
  active       BOOLEAN      NOT NULL DEFAULT TRUE,
  description  VARCHAR(500),
  created_at   TIMESTAMP,
  updated_at   TIMESTAMP
);
```

Storing a key in this table allows overriding the same key from application.properties without restarting the application (after cache refresh).

### Vault / Secret Store

VaultConfigRepository is a placeholder adapter for secret managers (e.g., HashiCorp Vault, AWS Secrets Manager):

- Marked available only when `vaultUrl` and `vaultToken` are configured
- Uses an in-memory cache (`secretsCache`) for fetched secrets
- Intended for sensitive values (passwords, API keys) that should not live in properties or database

You can plug in a real vault client in this class without touching the domain.

### Why This Design

- **Hexagonal Architecture** – domain depends only on ConfigRepository port
- **Open/Closed Principle** – add/replace sources (Redis, Consul, etc.) by implementing ConfigRepository
- **Dynamic overrides** – database (or vault) can override properties at runtime
- **Centralized resolution** – a single composite entry point defines precedence and merge rules

## Quick Start

### Prerequisites
- JDK 21+
- Maven 3.9+

### Run Application

```bash
# Development mode with H2 database
mvn spring-boot:run

# Production mode
mvn spring-boot:run -Dspring.profiles.active=prod
```

### API Documentation

Access Swagger UI at: http://localhost:8080/swagger-ui.html

## API Examples

### Send Email

```bash
curl -X POST http://localhost:8080/api/v1/notifications \
  -H "Content-Type: application/json" \
  -d '{
    "recipient": "user@example.com",
    "channel": "EMAIL",
    "subject": "Hello",
    "content": "<h1>Welcome!</h1>",
    "priority": "NORMAL"
  }'
```

### Send SMS

```bash
curl -X POST http://localhost:8080/api/v1/notifications \
  -H "Content-Type: application/json" \
  -d '{
    "recipient": "+84912345678",
    "channel": "SMS",
    "content": "Your OTP is 123456"
  }'
```

### Send with Template

```bash
curl -X POST http://localhost:8080/api/v1/notifications \
  -H "Content-Type: application/json" \
  -d '{
    "recipient": "user@example.com",
    "channel": "EMAIL",
    "templateCode": "welcome-email",
    "templateParams": {
      "userName": "John Doe"
    }
  }'
```

## Adding New Channel

1. Create sender implementing `NotificationSenderPort`
2. Add properties to `NotificationSenderProperties`
3. Add bean configuration in `SenderAutoConfiguration`
4. Add validator if needed

See [instruction/copilot-instruction.md](instruction/copilot-instruction.md) for detailed AI prompts.

## License

Apache 2.0
