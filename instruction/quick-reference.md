# Notification System - Quick Reference Card

## Project Structure Quick Reference

```
Domain Layer (Pure Business Logic - No Dependencies)
├── aggregate/{context}/     → Aggregate Roots + Value Objects + Events
├── service/                 → Domain Services (cross-aggregate logic)
├── port/outbound/           → Repository & External Service Interfaces
└── shared/                  → Shared enums, events, exceptions

Application Layer (Use Cases - Orchestration)
├── port/inbound/            → Use Case Interfaces (Commands/Queries)
└── service/                 → Use Case Implementations

Infrastructure Layer (Technical Adapters)
├── persistence/             → JPA Entities + Repositories + Mappers
├── sender/                  → Channel Adapters (Email, SMS, Push, Zalo)
├── event/                   → Event Publishers + Listeners
├── api/                     → REST Controllers + DTOs
├── config/                  → Spring Configuration
└── scheduler/               → Background Tasks
```

## Common Code Patterns

### Value Object (Record)
```java
public record EntityId(String value) {
    public EntityId {
        Objects.requireNonNull(value, "ID required");
        if (value.isBlank()) throw new IllegalArgumentException("ID invalid");
    }
    public static EntityId generate() { return new EntityId(UUID.randomUUID().toString()); }
    public static EntityId of(String value) { return new EntityId(value); }
}
```

### Aggregate Root
```java
public class MyAggregate {
    private final MyId id;
    private MyStatus status;
    private final List<DomainEvent> events = new ArrayList<>();
    
    public static MyAggregate create(...) {
        var agg = new MyAggregate(...);
        agg.registerEvent(new MyCreatedEvent(agg.id));
        return agg;
    }
    
    public void doAction() {
        validateState();
        this.status = MyStatus.NEW_STATE;
        registerEvent(new ActionPerformedEvent(this.id));
    }
    
    private void registerEvent(DomainEvent e) { events.add(e); }
    public List<DomainEvent> getDomainEvents() { return List.copyOf(events); }
    public void clearDomainEvents() { events.clear(); }
}
```

### Domain Event
```java
public record MyCreatedEvent(MyId id, Instant createdAt) implements DomainEvent {
    public MyCreatedEvent(MyId id) { this(id, Instant.now()); }
    @Override public Instant occurredAt() { return createdAt; }
    @Override public String aggregateId() { return id.value(); }
}
```

### Repository Port
```java
public interface MyRepository {
    MyAggregate save(MyAggregate agg);
    Optional<MyAggregate> findById(MyId id);
    List<MyAggregate> findByStatus(MyStatus status);
}
```

### Use Case Interface
```java
public interface DoSomethingUseCase {
    Result execute(Command command);
    record Command(String param1, String param2) {}
    record Result(boolean success, String id, String message) {}
}
```

### Application Service
```java
@Service @Transactional
public class MyApplicationService implements DoSomethingUseCase {
    private final MyRepository repo;
    private final DomainEventPublisher publisher;
    
    @Override
    public Result execute(Command cmd) {
        var agg = MyAggregate.create(cmd.param1(), cmd.param2());
        repo.save(agg);
        publisher.publishAll(agg.getDomainEvents());
        agg.clearDomainEvents();
        return new Result(true, agg.getId().value(), "Created");
    }
}
```

### REST Controller
```java
@RestController @RequestMapping("/api/v1/my")
@Tag(name = "My", description = "My endpoints")
public class MyController {
    private final DoSomethingUseCase useCase;
    
    @PostMapping
    public ResponseEntity<Response> create(@Valid @RequestBody Request req) {
        var result = useCase.execute(new DoSomethingUseCase.Command(req.p1, req.p2));
        return result.success() ? ResponseEntity.ok(toResponse(result)) 
                                : ResponseEntity.badRequest().body(toResponse(result));
    }
}
```

## Channel Implementation

### Add New Channel Checklist
- [ ] Add to `NotificationChannel` enum
- [ ] Create `{Channel}SenderAdapter implements NotificationSenderPort`
- [ ] Add configuration properties
- [ ] Add to `application.properties`
- [ ] Test with mock/stub

### Sender Adapter Template
```java
@Component
public class NewSenderAdapter implements NotificationSenderPort {
    private final boolean initialized;
    
    public NewSenderAdapter(@Value("${notification.new.token:}") String token) {
        this.initialized = token != null && !token.isBlank();
    }
    
    @Override public SendResult send(NotificationAggregate n) {
        if (!initialized) return SendResult.failure("NOT_CONFIGURED", "Not configured", 0);
        long start = System.currentTimeMillis();
        try {
            // Send logic here
            return SendResult.success(messageId, System.currentTimeMillis() - start);
        } catch (Exception e) {
            return SendResult.failure("ERROR", e.getMessage(), System.currentTimeMillis() - start);
        }
    }
    
    @Override public boolean supports(NotificationChannel c) { return c == NotificationChannel.NEW; }
    @Override public NotificationChannel getChannel() { return NotificationChannel.NEW; }
    @Override public boolean isAvailable() { return initialized; }
}
```

## Testing Patterns

### Aggregate Test
```java
@Test void shouldCreateWithEvent() {
    var agg = MyAggregate.create("value");
    assertThat(agg.getStatus()).isEqualTo(MyStatus.CREATED);
    assertThat(agg.getDomainEvents()).hasSize(1);
    assertThat(agg.getDomainEvents().get(0)).isInstanceOf(MyCreatedEvent.class);
}
```

### Application Service Test
```java
@ExtendWith(MockitoExtension.class)
class MyServiceTest {
    @Mock MyRepository repo;
    @Mock DomainEventPublisher publisher;
    @InjectMocks MyApplicationService service;
    
    @Test void shouldExecuteCommand() {
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
        var result = service.execute(new Command("p1", "p2"));
        assertThat(result.success()).isTrue();
        verify(publisher).publishAll(anyList());
    }
}
```

## Configuration Reference

```properties
# Scheduler
notification.scheduler.batch-size=50
notification.scheduler.pending-delay=5000
notification.scheduler.scheduled-delay=60000

# Rate Limiting
notification.rate-limit.max-requests=100
notification.rate-limit.window-seconds=60

# Retry
notification.retry.max-attempts=3
notification.retry.backoff-multiplier=2
```

## Key Dependencies
- Spring Boot 3.2.2
- Java 21 (records, pattern matching)
- Twilio SDK 10.1.0 (SMS)
- Firebase Admin 9.2.0 (Push)
- Guava 33.0.0 (Rate limiting)
- SpringDoc OpenAPI 2.3.0 (API docs)
