# Notification System

Enterprise-grade multi-channel notification system built with Spring Boot 3 and JDK 21.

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

## Design Patterns Used

| Pattern | Implementation | Purpose |
|---------|---------------|---------|
| **Facade** | `NotificationFacade` | Simplified interface for external clients |
| **Abstract Factory** | `SenderFactory`, `DefaultSenderFactory` | Create notification senders without specifying concrete classes |
| **Strategy** | `ConfigSource`, `NotificationSender` | Interchangeable algorithms for config sources and senders |
| **Chain of Responsibility** | `ValidatorChain`, `NotificationValidator` | Sequential validation with each validator handling specific rules |
| **Composite** | `ConfigRepository` | Treat multiple config sources as one |
| **Adapter** | All Sender implementations | Adapt external SDKs to common interface |
| **Observer** | `NotificationEventBus`, `NotificationEventListener` | Event-driven architecture |
| **Builder** | `NotificationFacade.NotificationBuilder` | Fluent API for building notifications |

## SOLID Principles

- **Single Responsibility**: Each class has one reason to change
- **Open/Closed**: New senders/validators can be added without modifying existing code
- **Liskov Substitution**: All senders implement `NotificationSender` interface
- **Interface Segregation**: Small, focused interfaces
- **Dependency Inversion**: High-level modules depend on abstractions (interfaces)

## Features

- Multi-channel support: Email, SMS, Push, Zalo
- Multiple providers per channel with automatic failover
- Template-based content with Thymeleaf
- Rate limiting per recipient/channel
- Async and batch processing
- Scheduled notifications
- Event-driven architecture with audit logging
- Configurable from Properties, Database, or Vault

## Quick Start

### Prerequisites
- JDK 21+
- Maven 3.9+

### Run Application

```bash
# Development mode with H2 database
mvn spring-boot:run

# Production mode with PostgreSQL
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
    "content": "<h1>Welcome!</h1><p>This is a test email.</p>",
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
      "userName": "John Doe",
      "appName": "MyApp"
    }
  }'
```

### Check Rate Limit

```bash
curl http://localhost:8080/api/v1/notifications/ratelimit/user@example.com/EMAIL
```

### Bulk Send

```bash
curl -X POST http://localhost:8080/api/v1/notifications/bulk \
  -H "Content-Type: application/json" \
  -d '{
    "recipients": ["user1@example.com", "user2@example.com"],
    "channel": "EMAIL",
    "subject": "Announcement",
    "content": "Hello everyone!"
  }'
```

## Project Structure

```
src/main/java/com/sample/notif/
├── api/
│   ├── controller/          # REST Controllers
│   └── dto/                 # Request/Response DTOs
├── config/
│   └── repository/          # Config sources (Strategy pattern)
├── domain/
│   ├── enums/              # Notification enums
│   └── model/              # Domain entities
├── event/
│   └── listeners/          # Event listeners
├── facade/                 # Facade pattern implementation
├── ratelimit/              # Rate limiting service
├── repository/             # JPA repositories
├── scheduler/              # Scheduled tasks
├── sender/
│   ├── email/              # Email senders (SMTP, SES)
│   ├── sms/                # SMS senders (Twilio)
│   ├── push/               # Push senders (Firebase)
│   └── zalo/               # Zalo sender
├── service/                # Core notification service
├── template/               # Template engine
└── validation/             # Validator chain
    └── validators/         # Individual validators
```

## Configuration

### Email (SMTP)

```properties
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=${MAIL_USERNAME}
spring.mail.password=${MAIL_PASSWORD}
```

### AWS SES

```properties
notification.sender.aws-ses.enabled=true
notification.sender.aws-ses.access-key=${AWS_ACCESS_KEY}
notification.sender.aws-ses.secret-key=${AWS_SECRET_KEY}
notification.sender.aws-ses.region=us-east-1
```

### Twilio SMS

```properties
notification.sender.twilio.enabled=true
notification.sender.twilio.account-sid=${TWILIO_ACCOUNT_SID}
notification.sender.twilio.auth-token=${TWILIO_AUTH_TOKEN}
notification.sender.twilio.from-number=${TWILIO_FROM_NUMBER}
```

### Firebase Push

```properties
notification.sender.firebase.enabled=true
notification.sender.firebase.credentials-path=/path/to/firebase-credentials.json
```

## Adding New Channel

1. Create sender implementing `NotificationSender`
2. Add to enum `NotificationChannel`
3. Create validator if needed
4. Register in Spring context with `@Component`

Example:

```java
@Component
@ConditionalOnProperty(name = "notification.sender.newchannel.enabled", havingValue = "true")
public class NewChannelSender implements NotificationSender {
    
    @Override
    public String getChannel() { return "newchannel"; }
    
    @Override
    public String getProviderName() { return "new-provider"; }
    
    @Override
    public SendResult send(Notification notification) {
        // Implementation
    }
    
    @Override
    public boolean isAvailable() { return true; }
}
```

## License

Apache 2.0
