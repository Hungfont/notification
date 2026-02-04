package com.sample.notif.infrastructure.adapter.outbound.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * JPA Entity for Notification persistence.
 */
@Entity
@Table(name = "notifications")
public class NotificationEntity {
    
    @Id
    @Column(name = "id", length = 36)
    private String id;
    
    @Column(name = "channel", nullable = false, length = 20)
    private String channel;
    
    @Column(name = "recipient_id", nullable = false, length = 100)
    private String recipientId;
    
    @Column(name = "recipient_address", nullable = false, length = 255)
    private String recipientAddress;
    
    @Column(name = "subject", length = 500)
    private String subject;
    
    @Column(name = "body", nullable = false, columnDefinition = "TEXT")
    private String body;
    
    @Column(name = "template_name", length = 100)
    private String templateName;
    
    @Column(name = "status", nullable = false, length = 20)
    private String status;
    
    @Column(name = "priority", nullable = false, length = 20)
    private String priority;
    
    @Column(name = "external_id", length = 255)
    private String externalId;
    
    @Column(name = "retry_count")
    private int retryCount = 0;
    
    @Column(name = "last_error", length = 1000)
    private String lastError;
    
    @Column(name = "scheduled_at")
    private Instant scheduledAt;
    
    @Column(name = "sent_at")
    private Instant sentAt;
    
    @Column(name = "delivered_at")
    private Instant deliveredAt;
    
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    
    @Column(name = "updated_at")
    private Instant updatedAt;
    
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "notification_metadata", 
                     joinColumns = @JoinColumn(name = "notification_id"))
    @MapKeyColumn(name = "meta_key")
    @Column(name = "meta_value")
    private Map<String, String> metadata = new HashMap<>();
    
    @Version
    private Long version;
    
    // Default constructor for JPA
    protected NotificationEntity() {}
    
    // Builder pattern
    public static Builder builder() {
        return new Builder();
    }
    
    public static class Builder {
        private final NotificationEntity entity = new NotificationEntity();
        
        public Builder id(String id) {
            entity.id = id;
            return this;
        }
        
        public Builder channel(String channel) {
            entity.channel = channel;
            return this;
        }
        
        public Builder recipientId(String recipientId) {
            entity.recipientId = recipientId;
            return this;
        }
        
        public Builder recipientAddress(String recipientAddress) {
            entity.recipientAddress = recipientAddress;
            return this;
        }
        
        public Builder subject(String subject) {
            entity.subject = subject;
            return this;
        }
        
        public Builder body(String body) {
            entity.body = body;
            return this;
        }
        
        public Builder templateName(String templateName) {
            entity.templateName = templateName;
            return this;
        }
        
        public Builder status(String status) {
            entity.status = status;
            return this;
        }
        
        public Builder priority(String priority) {
            entity.priority = priority;
            return this;
        }
        
        public Builder externalId(String externalId) {
            entity.externalId = externalId;
            return this;
        }
        
        public Builder retryCount(int retryCount) {
            entity.retryCount = retryCount;
            return this;
        }
        
        public Builder lastError(String lastError) {
            entity.lastError = lastError;
            return this;
        }
        
        public Builder scheduledAt(Instant scheduledAt) {
            entity.scheduledAt = scheduledAt;
            return this;
        }
        
        public Builder sentAt(Instant sentAt) {
            entity.sentAt = sentAt;
            return this;
        }
        
        public Builder deliveredAt(Instant deliveredAt) {
            entity.deliveredAt = deliveredAt;
            return this;
        }
        
        public Builder createdAt(Instant createdAt) {
            entity.createdAt = createdAt;
            return this;
        }
        
        public Builder updatedAt(Instant updatedAt) {
            entity.updatedAt = updatedAt;
            return this;
        }
        
        public Builder metadata(Map<String, String> metadata) {
            entity.metadata = metadata != null ? new HashMap<>(metadata) : new HashMap<>();
            return this;
        }
        
        public NotificationEntity build() {
            return entity;
        }
    }
    
    // Getters
    
    public String getId() {
        return id;
    }
    
    public String getChannel() {
        return channel;
    }
    
    public String getRecipientId() {
        return recipientId;
    }
    
    public String getRecipientAddress() {
        return recipientAddress;
    }
    
    public String getSubject() {
        return subject;
    }
    
    public String getBody() {
        return body;
    }
    
    public String getTemplateName() {
        return templateName;
    }
    
    public String getStatus() {
        return status;
    }
    
    public String getPriority() {
        return priority;
    }
    
    public String getExternalId() {
        return externalId;
    }
    
    public int getRetryCount() {
        return retryCount;
    }
    
    public String getLastError() {
        return lastError;
    }
    
    public Instant getScheduledAt() {
        return scheduledAt;
    }
    
    public Instant getSentAt() {
        return sentAt;
    }
    
    public Instant getDeliveredAt() {
        return deliveredAt;
    }
    
    public Instant getCreatedAt() {
        return createdAt;
    }
    
    public Instant getUpdatedAt() {
        return updatedAt;
    }
    
    public Map<String, String> getMetadata() {
        return metadata;
    }
    
    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
        updatedAt = Instant.now();
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}

