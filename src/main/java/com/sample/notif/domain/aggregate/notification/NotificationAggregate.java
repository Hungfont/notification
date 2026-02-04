package com.sample.notif.domain.aggregate.notification;

import com.sample.notif.domain.shared.enums.NotificationChannel;
import com.sample.notif.domain.shared.enums.NotificationPriority;
import com.sample.notif.domain.shared.enums.NotificationStatus;
import com.sample.notif.domain.shared.event.DomainEvent;
import com.sample.notif.domain.aggregate.notification.event.*;

import java.time.Instant;
import java.util.*;

/**
 * Notification Aggregate Root.
 * Encapsulates all notification-related business logic and ensures invariants.
 */
public class NotificationAggregate {

    private NotificationId id;
    private NotificationChannel channel;
    private RecipientId recipient;
    private String recipientAddress;
    private NotificationContent content;
    private NotificationStatus status;
    private NotificationPriority priority;
    private Map<String, String> metadata;
    
    private String externalId;
    private int retryCount;
    private String lastError;
    private Instant scheduledAt;
    private Instant sentAt;
    private Instant deliveredAt;
    private Instant createdAt;
    private Instant updatedAt;

    private final List<DomainEvent> domainEvents = new ArrayList<>();

    protected NotificationAggregate() {
        this.metadata = new HashMap<>();
    }

    // Factory method for immediate notification
    public static NotificationAggregate create(
            NotificationChannel channel,
            RecipientId recipient,
            String recipientAddress,
            NotificationContent content,
            NotificationPriority priority
    ) {
        NotificationAggregate aggregate = new NotificationAggregate();
        aggregate.id = NotificationId.generate();
        aggregate.channel = Objects.requireNonNull(channel, "Channel is required");
        aggregate.recipient = Objects.requireNonNull(recipient, "Recipient is required");
        aggregate.recipientAddress = Objects.requireNonNull(recipientAddress, "Recipient address is required");
        aggregate.content = Objects.requireNonNull(content, "Content is required");
        aggregate.priority = priority != null ? priority : NotificationPriority.NORMAL;
        aggregate.status = NotificationStatus.PENDING;
        aggregate.retryCount = 0;
        aggregate.createdAt = Instant.now();
        aggregate.updatedAt = aggregate.createdAt;

        aggregate.registerEvent(new NotificationCreatedEvent(
                aggregate.id,
                aggregate.recipient,
                aggregate.channel,
                aggregate.createdAt
        ));

        return aggregate;
    }

    // Factory method for scheduled notification
    public static NotificationAggregate createScheduled(
            NotificationChannel channel,
            RecipientId recipient,
            String recipientAddress,
            NotificationContent content,
            NotificationPriority priority,
            Instant scheduledAt
    ) {
        if (scheduledAt == null || scheduledAt.isBefore(Instant.now())) {
            throw new IllegalArgumentException("Scheduled time must be in the future");
        }
        
        NotificationAggregate aggregate = create(channel, recipient, recipientAddress, content, priority);
        aggregate.scheduledAt = scheduledAt;
        return aggregate;
    }

    // Reconstitution from persistence (no events)
    public static NotificationAggregate reconstitute(
            NotificationId id,
            NotificationChannel channel,
            RecipientId recipient,
            String recipientAddress,
            NotificationContent content,
            NotificationStatus status,
            NotificationPriority priority,
            String externalId,
            int retryCount,
            String lastError,
            Instant scheduledAt,
            Instant sentAt,
            Instant deliveredAt,
            Instant createdAt,
            Instant updatedAt,
            NotificationMetadata metadata
    ) {
        NotificationAggregate aggregate = new NotificationAggregate();
        aggregate.id = id;
        aggregate.channel = channel;
        aggregate.recipient = recipient;
        aggregate.recipientAddress = recipientAddress;
        aggregate.content = content;
        aggregate.status = status;
        aggregate.priority = priority;
        aggregate.externalId = externalId;
        aggregate.retryCount = retryCount;
        aggregate.lastError = lastError;
        aggregate.scheduledAt = scheduledAt;
        aggregate.sentAt = sentAt;
        aggregate.deliveredAt = deliveredAt;
        aggregate.createdAt = createdAt;
        aggregate.updatedAt = updatedAt;
        aggregate.metadata = metadata != null ? metadata.asMap() : new HashMap<>();
        return aggregate;
    }

    // Domain operations

    public void startProcessing() {
        validateNotTerminal();
        this.status = NotificationStatus.PROCESSING;
        this.updatedAt = Instant.now();
        registerEvent(new NotificationProcessingStartedEvent(this.id, this.updatedAt));
    }

    public void markAsSent(String externalId) {
        validateNotTerminal();
        this.status = NotificationStatus.SENT;
        this.externalId = externalId;
        this.sentAt = Instant.now();
        this.updatedAt = this.sentAt;

        registerEvent(new NotificationSentEvent(
                this.id,
                this.recipient,
                this.channel,
                externalId,
                this.sentAt
        ));
    }

    public void markAsDelivered() {
        if (this.status != NotificationStatus.SENT) {
            throw new IllegalStateException("Can only mark as delivered from SENT status");
        }
        this.status = NotificationStatus.DELIVERED;
        this.deliveredAt = Instant.now();
        this.updatedAt = this.deliveredAt;
        registerEvent(new NotificationDeliveredEvent(this.id, this.deliveredAt));
    }

    public void markAsFailed(String reason) {
        this.status = NotificationStatus.FAILED;
        this.lastError = reason;
        this.updatedAt = Instant.now();

        registerEvent(new NotificationFailedEvent(
                this.id,
                this.recipient,
                this.channel,
                reason,
                this.retryCount,
                this.updatedAt
        ));
    }

    public void markAsRateLimited(String reason) {
        this.status = NotificationStatus.RATE_LIMITED;
        this.lastError = reason != null ? reason : "Rate limit exceeded";
        this.updatedAt = Instant.now();
        registerEvent(new NotificationRateLimitedEvent(this.id, this.lastError, this.updatedAt));
    }

    public void cancel(String reason) {
        if (this.status != NotificationStatus.PENDING) {
            throw new IllegalStateException("Can only cancel PENDING notifications");
        }
        this.status = NotificationStatus.CANCELLED;
        this.lastError = reason;
        this.updatedAt = Instant.now();
        registerEvent(new NotificationCancelledEvent(this.id, reason, this.updatedAt));
    }

    public void retry() {
        if (this.status != NotificationStatus.FAILED) {
            throw new IllegalStateException("Can only retry FAILED notifications");
        }
        this.retryCount++;
        this.status = NotificationStatus.PENDING;
        this.lastError = null;
        this.updatedAt = Instant.now();
    }

    public void addMetadata(String key, String value) {
        if (key != null && value != null) {
            this.metadata.put(key, value);
        }
    }

    // Query methods

    public boolean isScheduled() {
        return scheduledAt != null;
    }

    public boolean isDueForProcessing() {
        if (scheduledAt == null) return true;
        return !scheduledAt.isAfter(Instant.now());
    }

    public boolean isCancelled() {
        return status == NotificationStatus.CANCELLED;
    }

    private void validateNotTerminal() {
        if (status.isTerminal()) {
            throw new IllegalStateException(
                    "Cannot modify notification in terminal status: " + status
            );
        }
    }

    private void registerEvent(DomainEvent event) {
        this.domainEvents.add(event);
    }

    public List<DomainEvent> getDomainEvents() {
        return Collections.unmodifiableList(domainEvents);
    }

    public void clearDomainEvents() {
        this.domainEvents.clear();
    }

    // Getters
    public NotificationId getId() { return id; }
    public NotificationChannel getChannel() { return channel; }
    public RecipientId getRecipient() { return recipient; }
    public String getRecipientAddress() { return recipientAddress; }
    public NotificationContent getContent() { return content; }
    public NotificationStatus getStatus() { return status; }
    public NotificationPriority getPriority() { return priority; }
    public Map<String, String> getMetadata() { return Collections.unmodifiableMap(metadata); }
    public String getExternalId() { return externalId; }
    public int getRetryCount() { return retryCount; }
    public String getLastError() { return lastError; }
    public Instant getScheduledAt() { return scheduledAt; }
    public Instant getSentAt() { return sentAt; }
    public Instant getDeliveredAt() { return deliveredAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
