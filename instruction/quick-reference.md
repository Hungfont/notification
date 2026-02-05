# Quick Reference

## Project Structure

```
src/main/java/com/{company}/{module}/
├── application/           # Use cases, facades, application services
│   ├── facade/
│   ├── port/inbound/
│   └── service/
├── domain/               # Core business logic (no framework dependencies)
│   ├── aggregate/
│   ├── port/outbound/
│   ├── service/
│   ├── shared/enums/
│   └── validation/
├── infrastructure/       # Framework & external integrations
│   ├── adapter/
│   │   ├── inbound/     # REST, Scheduler, Message listeners
│   │   └── outbound/    # DB, External APIs, Messaging
│   └── config/          # Spring configuration
└── {Module}Application.java
```

## Configuration Patterns

### 1. Properties Class
```java
@ConfigurationProperties(prefix = "module.feature")
public record FeatureProperties(
    @DefaultValue("false") boolean enabled,
    @DefaultValue("value") String property
) {}
```

### 2. Conditional Bean
```java
@Bean
@ConditionalOnProperty(
    prefix = "module.feature",
    name = "enabled",
    havingValue = "true"
)
public MyService myService(FeatureProperties props) {
    return new MyService(props.property());
}
```

### 3. Auto Configuration Class
```java
@Configuration
@EnableConfigurationProperties(FeatureProperties.class)
public class FeatureAutoConfiguration {
    // beans with @ConditionalOnProperty
}
```

## Adding New Feature

1. Create `XxxProperties.java` record
2. Create `XxxAutoConfiguration.java` with conditional beans
3. Add properties to `application.properties`
4. Create adapter implementing domain port

## Key Annotations

| Annotation | Purpose |
|------------|---------|
| `@ConfigurationProperties` | Type-safe config binding |
| `@EnableConfigurationProperties` | Enable properties class |
| `@ConditionalOnProperty` | Conditional bean creation |
| `@DefaultValue` | Default for record fields |

## Properties Naming

```properties
# Pattern: module.feature.property-name
notification.sender.smtp.enabled=true
notification.sender.smtp.from-address=noreply@example.com
notification.feature.scheduler.batch-size=50
```
