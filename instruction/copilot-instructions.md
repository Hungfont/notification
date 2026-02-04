# Notification System - AI Copilot Instructions

## Project Overview

This is an enterprise-grade Notification System built with **Spring Boot 3.2.2** and **JDK 21**, following **Domain-Driven Design (DDD)** architecture with **Hexagonal/Ports & Adapters** pattern.

### Technology Stack
- **Framework**: Spring Boot 3.2.2
- **JDK**: 21 (with record types, pattern matching, sealed classes)
- **Build Tool**: Maven
- **Artifact**: `com.sample:notif:1.0.0-SNAPSHOT`
- **Database**: JPA with H2 (dev) / PostgreSQL (prod)
- **Template Engine**: Thymeleaf
- **API Documentation**: SpringDoc OpenAPI 2.3.0

---

## Architecture Overview

### DDD Layer Structure

```
src/main/java/com/sample/notif/
├── domain/                    # Domain Layer (Core Business Logic)
│   ├── aggregate/             # Aggregate Roots with Value Objects
│   │   ├── notification/      # Notification Bounded Context
│   │   │   ├── NotificationAggregate.java    # Aggregate Root
│   │   │   ├── NotificationId.java           # Value Object
│   │   │   ├── RecipientId.java              # Value Object
│   │   │   ├── NotificationContent.java      # Value Object
│   │   │   ├── NotificationMetadata.java     # Value Object
│   │   │   └── event/                        # Domain Events
│   │   │       ├── NotificationCreatedEvent.java
│   │   │       ├── NotificationSentEvent.java
│   │   │       └── ...
│   │   └── template/          # Template Bounded Context
│   │       ├── TemplateAggregate.java
│   │       ├── TemplateId.java
│   │       └── TemplateContent.java
│   ├── service/               # Domain Services
│   │   └── NotificationDomainService.java
│   ├── port/                  # Ports (Interfaces)
│   │   └── outbound/          # Secondary/Driven Ports
│   │       ├── NotificationRepository.java
│   │       ├── TemplateRepository.java
│   │       ├── NotificationSenderPort.java
│   │       ├── TemplateRendererPort.java
│   │       ├── RateLimiterPort.java
│   │       └── DomainEventPublisher.java
│   └── shared/                # Shared Kernel
│       ├── event/
│       │   └── DomainEvent.java
│       └── enums/
│           ├── NotificationChannel.java
│           ├── NotificationStatus.java
│           └── NotificationPriority.java
│
├── application/               # Application Layer (Use Cases)
│   ├── port/
│   │   └── inbound/           # Primary/Driving Ports
│   │       ├── SendNotificationUseCase.java
│   │       ├── QueryNotificationUseCase.java
│   │       ├── ManageNotificationUseCase.java
│   │       └── ManageTemplateUseCase.java
│   └── service/               # Application Services (Orchestrators)
│       ├── NotificationApplicationService.java
│       ├── NotificationQueryService.java
│       └── TemplateApplicationService.java
│
├── infrastructure/            # Infrastructure Layer (Adapters)
│   ├── persistence/           # Database Adapters
│   │   ├── JpaNotificationRepository.java
│   │   ├── NotificationEntity.java
│   │   ├── NotificationJpaRepository.java
│   │   └── NotificationMapper.java
│   ├── sender/                # Notification Channel Adapters
│   │   ├── EmailSenderAdapter.java
│   │   ├── SmsSenderAdapter.java
│   │   ├── PushSenderAdapter.java
│   │   └── ZaloSenderAdapter.java
│   ├── event/                 # Event Infrastructure
│   │   ├── SpringDomainEventPublisher.java
│   │   └── NotificationDomainEventListener.java
│   ├── ratelimit/             # Rate Limiting
│   │   └── InMemoryRateLimiter.java
│   ├── template/              # Template Rendering
│   │   └── ThymeleafTemplateRenderer.java
│   ├── api/                   # REST API Adapters
│   │   ├── NotificationController.java
│   │   ├── TemplateController.java
│   │   └── GlobalExceptionHandler.java
│   ├── config/                # Configuration
│   │   └── ApplicationConfig.java
│   └── scheduler/             # Background Tasks
│       └── NotificationScheduler.java
│
└── NotificationApplication.java  # Main Entry Point
```

---

## Design Patterns Applied

### 1. **Hexagonal Architecture (Ports & Adapters)**
- **Ports**: Interfaces in `domain/port/` defining contracts
- **Adapters**: Implementations in `infrastructure/` connecting to external systems
- **Inbound Ports**: Use cases in `application/port/inbound/`
- **Outbound Ports**: Repository and service ports in `domain/port/outbound/`

### 2. **Aggregate Pattern (DDD)**
```java
public class NotificationAggregate {
    private final NotificationId id;           // Identity
    private NotificationContent content;        // Value Object
    private NotificationStatus status;          // State
    private List<DomainEvent> domainEvents;    // Event Sourcing Ready
    
    // Factory method - encapsulates creation logic
    public static NotificationAggregate create(...) { }
    
    // Reconstitution - for loading from persistence
    public static NotificationAggregate reconstitute(...) { }
    
    // Domain operations - enforce invariants
    public void startProcessing() { }
    public void markAsSent(String externalId) { }
    public void markAsFailed(String reason) { }
}
```

### 3. **Value Objects (DDD)**
```java
// Immutable, equality by value, self-validating
public record NotificationId(String value) {
    public NotificationId {
        Objects.requireNonNull(value, "ID cannot be null");
        if (value.isBlank()) throw new IllegalArgumentException("ID cannot be blank");
    }
    
    public static NotificationId generate() {
        return new NotificationId(UUID.randomUUID().toString());
    }
}
```

### 4. **Domain Events**
```java
public record NotificationSentEvent(
    NotificationId notificationId,
    String externalId,
    Instant sentAt
) implements DomainEvent {
    @Override
    public Instant occurredAt() { return sentAt; }
    
    @Override
    public String aggregateId() { return notificationId.value(); }
}
```

### 5. **Strategy Pattern (Channel Senders)**
```java
public interface NotificationSenderPort {
    SendResult send(NotificationAggregate notification);
    boolean supports(NotificationChannel channel);
    NotificationChannel getChannel();
    boolean isAvailable();
}

// Implementations: EmailSenderAdapter, SmsSenderAdapter, PushSenderAdapter, ZaloSenderAdapter
```

### 6. **Factory Pattern (Aggregate Creation)**
```java
// Use factory methods for aggregate creation
NotificationAggregate.create(channel, recipientId, address, content, priority);
NotificationAggregate.createScheduled(channel, recipientId, address, content, priority, scheduledAt);
```

### 7. **Repository Pattern**
```java
public interface NotificationRepository {
    NotificationAggregate save(NotificationAggregate notification);
    Optional<NotificationAggregate> findById(NotificationId id);
    List<NotificationAggregate> findByStatus(NotificationStatus status);
    // ... domain-specific queries
}
```

### 8. **CQRS (Command Query Responsibility Segregation)**
- **Commands**: `SendNotificationUseCase`, `ManageNotificationUseCase`
- **Queries**: `QueryNotificationUseCase` with read-only service

---

## Key Implementation Guidelines

### Creating a New Bounded Context

1. **Define the Aggregate Root**:
```java
package com.sample.notif.domain.aggregate.{context};

public class {Name}Aggregate {
    private final {Name}Id id;  // Identity Value Object
    private List<DomainEvent> domainEvents = new ArrayList<>();
    
    // Factory method
    public static {Name}Aggregate create(...) {
        {Name}Aggregate aggregate = new {Name}Aggregate(...);
        aggregate.registerEvent(new {Name}CreatedEvent(...));
        return aggregate;
    }
    
    // Reconstitution
    public static {Name}Aggregate reconstitute(...) { }
    
    // Domain operations
    public void doSomething() {
        // Validate invariants
        // Change state
        // Register events
    }
    
    private void registerEvent(DomainEvent event) {
        this.domainEvents.add(event);
    }
}
```

2. **Define Value Objects**:
```java
public record {Name}Id(String value) {
    public {Name}Id {
        Objects.requireNonNull(value);
        if (value.isBlank()) throw new IllegalArgumentException("Invalid ID");
    }
    public static {Name}Id generate() { return new {Name}Id(UUID.randomUUID().toString()); }
}
```

3. **Define Domain Events**:
```java
public record {Name}CreatedEvent(...) implements DomainEvent {
    @Override public Instant occurredAt() { return Instant.now(); }
    @Override public String aggregateId() { return id.value(); }
}
```

4. **Define Repository Port**:
```java
public interface {Name}Repository {
    {Name}Aggregate save({Name}Aggregate aggregate);
    Optional<{Name}Aggregate> findById({Name}Id id);
}
```

5. **Create Use Case**:
```java
public interface {Action}{Name}UseCase {
    {Result} execute({Command} command);
    
    record {Command}(...) { }
    record {Result}(...) { }
}
```

6. **Implement Application Service**:
```java
@Service
@Transactional
public class {Name}ApplicationService implements {Action}{Name}UseCase {
    private final {Name}Repository repository;
    private final DomainEventPublisher eventPublisher;
    
    @Override
    public {Result} execute({Command} command) {
        // Create/load aggregate
        // Execute domain logic
        // Save aggregate
        // Publish events
    }
}
```

### Adding a New Notification Channel

1. **Add to enum**:
```java
// domain/shared/enums/NotificationChannel.java
public enum NotificationChannel {
    EMAIL, SMS, PUSH, ZALO, NEW_CHANNEL  // Add here
}
```

2. **Create Sender Adapter**:
```java
@Component
public class NewChannelSenderAdapter implements NotificationSenderPort {
    
    @Override
    public SendResult send(NotificationAggregate notification) {
        // Implement sending logic
    }
    
    @Override
    public boolean supports(NotificationChannel channel) {
        return channel == NotificationChannel.NEW_CHANNEL;
    }
    
    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.NEW_CHANNEL;
    }
    
    @Override
    public boolean isAvailable() {
        return /* check if configured */;
    }
}
```

---

## SOLID Principles Application

### Single Responsibility (S)
- Each class has one reason to change
- Aggregates handle domain logic only
- Application services orchestrate use cases
- Infrastructure adapters handle technical concerns

### Open/Closed (O)
- New channels added by implementing `NotificationSenderPort`
- New validators added by implementing validator interface
- New event listeners added with `@EventListener`

### Liskov Substitution (L)
- All `NotificationSenderPort` implementations are interchangeable
- Repository implementations can be swapped without affecting domain

### Interface Segregation (I)
- Small, focused interfaces (`NotificationSenderPort`, `TemplateRendererPort`)
- Separate use cases for different operations

### Dependency Inversion (D)
- Domain depends on abstractions (ports)
- Infrastructure provides implementations (adapters)
- Dependencies injected via constructor

---

## API Endpoints

### Notifications
```
POST   /api/v1/notifications           - Send notification
POST   /api/v1/notifications/schedule  - Schedule notification
POST   /api/v1/notifications/template  - Send with template
GET    /api/v1/notifications/{id}      - Get by ID
GET    /api/v1/notifications/recipient/{id} - Get by recipient
GET    /api/v1/notifications/status/{status} - Get by status
GET    /api/v1/notifications/statistics - Get statistics
POST   /api/v1/notifications/{id}/cancel - Cancel notification
POST   /api/v1/notifications/{id}/retry  - Retry failed notification
```

### Templates
```
POST   /api/v1/templates               - Create template
PUT    /api/v1/templates/{id}          - Update template
DELETE /api/v1/templates/{id}          - Delete template
GET    /api/v1/templates/{id}          - Get by ID
GET    /api/v1/templates               - Get all active
POST   /api/v1/templates/{id}/preview  - Preview with variables
```

---

## Configuration

### Required Environment Variables
```properties
# Email (SMTP)
MAIL_USERNAME=your-email@gmail.com
MAIL_PASSWORD=your-app-password
MAIL_FROM_ADDRESS=noreply@example.com
MAIL_FROM_NAME=Notification Service

# SMS (Twilio)
TWILIO_ACCOUNT_SID=your-account-sid
TWILIO_AUTH_TOKEN=your-auth-token
TWILIO_FROM_NUMBER=+1234567890

# Push (Firebase)
# Place firebase-service-account.json in resources/

# Zalo
ZALO_ACCESS_TOKEN=your-zalo-oa-token
```

---

## Testing Guidelines

### Unit Tests
- Test aggregates with domain events verification
- Test value objects for validation
- Test domain services in isolation

### Integration Tests
- Test repositories with in-memory database
- Test application services with mocked ports
- Test controllers with MockMvc

### Example Test
```java
@Test
void shouldCreateNotificationWithEvent() {
    var notification = NotificationAggregate.create(
        NotificationChannel.EMAIL,
        RecipientId.of("user-123"),
        "user@example.com",
        new NotificationContent("Subject", "Body", null),
        NotificationPriority.NORMAL
    );
    
    assertThat(notification.getStatus()).isEqualTo(NotificationStatus.PENDING);
    assertThat(notification.getDomainEvents()).hasSize(1);
    assertThat(notification.getDomainEvents().get(0))
        .isInstanceOf(NotificationCreatedEvent.class);
}
```

---

## Best Practices

1. **Always use factory methods** for aggregate creation
2. **Register domain events** for state changes
3. **Validate invariants** in domain operations
4. **Use Value Objects** for domain concepts
5. **Keep aggregates small** and focused
6. **Transaction per use case** in application services
7. **Publish events after save** to ensure consistency
8. **Use ports for all external dependencies**
9. **Map between layers** (Entity ↔ Aggregate ↔ DTO)
10. **Document public APIs** with OpenAPI annotations

---

## Common Tasks

### Add New Feature
1. Define domain model (aggregate/value objects)
2. Define domain events
3. Create repository port
4. Create use case interface
5. Implement application service
6. Implement infrastructure adapters
7. Create REST controller
8. Add tests

### Modify Existing Feature
1. Locate the aggregate
2. Add/modify domain operation
3. Add new event if state changes
4. Update application service if needed
5. Update controller if API changes
6. Update tests

### Debug Issues
1. Check logs for domain events
2. Verify aggregate state transitions
3. Check database for entity state
4. Verify event publishing
5. Check external service connectivity
