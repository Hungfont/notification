package com.sample.notif.domain.aggregate.template;

import com.sample.notif.domain.shared.enums.NotificationChannel;
import com.sample.notif.domain.shared.event.DomainEvent;

import java.time.Instant;
import java.util.*;

/**
 * Aggregate Root for Notification Template.
 * Manages template lifecycle and ensures template invariants.
 */
public class TemplateAggregate {
    
    private final TemplateId id;
    private String name;
    private String description;
    private TemplateContent content;
    private NotificationChannel channel;
    private String locale;
    private boolean active;
    private int version;
    private final Instant createdAt;
    private Instant updatedAt;
    
    private final List<DomainEvent> domainEvents = new ArrayList<>();
    
    private TemplateAggregate(
            TemplateId id,
            String name,
            String description,
            TemplateContent content,
            NotificationChannel channel,
            String locale,
            Instant createdAt
    ) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.content = content;
        this.channel = channel;
        this.locale = locale;
        this.active = true;
        this.version = 1;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
    }
    
    // Factory method
    public static TemplateAggregate create(
            String name,
            String description,
            String subjectTemplate,
            String bodyTemplate,
            NotificationChannel channel,
            String locale,
            String engine
    ) {
        Objects.requireNonNull(name, "Template name is required");
        Objects.requireNonNull(channel, "Channel is required");
        
        TemplateId id = TemplateId.generate();
        TemplateContent content = new TemplateContent(subjectTemplate, bodyTemplate, engine);
        String effectiveLocale = (locale != null && !locale.isBlank()) ? locale : "en";
        
        TemplateAggregate aggregate = new TemplateAggregate(
            id, name, description, content, channel, effectiveLocale, Instant.now()
        );
        
        aggregate.registerEvent(new TemplateCreatedEvent(id, name, channel));
        
        return aggregate;
    }
    
    // Reconstitution from persistence
    public static TemplateAggregate reconstitute(
            TemplateId id,
            String name,
            String description,
            TemplateContent content,
            NotificationChannel channel,
            String locale,
            boolean active,
            int version,
            Instant createdAt,
            Instant updatedAt
    ) {
        TemplateAggregate aggregate = new TemplateAggregate(
            id, name, description, content, channel, locale, createdAt
        );
        aggregate.active = active;
        aggregate.version = version;
        aggregate.updatedAt = updatedAt;
        return aggregate;
    }
    
    // Domain operations
    
    public void updateContent(String subjectTemplate, String bodyTemplate, String engine) {
        if (!this.active) {
            throw new IllegalStateException("Cannot update inactive template");
        }
        
        this.content = new TemplateContent(subjectTemplate, bodyTemplate, engine);
        this.version++;
        this.updatedAt = Instant.now();
        
        registerEvent(new TemplateUpdatedEvent(id, name, version));
    }
    
    public void updateMetadata(String name, String description) {
        if (name != null && !name.isBlank()) {
            this.name = name;
        }
        this.description = description;
        this.updatedAt = Instant.now();
    }
    
    public void activate() {
        if (this.active) {
            return;
        }
        this.active = true;
        this.updatedAt = Instant.now();
        registerEvent(new TemplateActivatedEvent(id, name));
    }
    
    public void deactivate() {
        if (!this.active) {
            return;
        }
        this.active = false;
        this.updatedAt = Instant.now();
        registerEvent(new TemplateDeactivatedEvent(id, name));
    }
    
    public Set<String> getRequiredVariables() {
        return content.extractVariables();
    }
    
    public boolean canRenderWith(Map<String, Object> variables) {
        return content.validateVariables(variables);
    }
    
    public Set<String> getMissingVariables(Map<String, Object> variables) {
        return content.getMissingVariables(variables);
    }
    
    // Event management
    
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
    
    public TemplateId getId() {
        return id;
    }
    
    public String getName() {
        return name;
    }
    
    public String getDescription() {
        return description;
    }
    
    public TemplateContent getContent() {
        return content;
    }
    
    public NotificationChannel getChannel() {
        return channel;
    }
    
    public String getLocale() {
        return locale;
    }
    
    public boolean isActive() {
        return active;
    }
    
    public int getVersion() {
        return version;
    }
    
    public Instant getCreatedAt() {
        return createdAt;
    }
    
    public Instant getUpdatedAt() {
        return updatedAt;
    }
    
    // Domain Events
    
    public record TemplateCreatedEvent(
        TemplateId templateId,
        String name,
        NotificationChannel channel
    ) implements DomainEvent {
        @Override
        public Instant occurredAt() {
            return Instant.now();
        }
        
        @Override
        public String getAggregateId() {
            return templateId.value();
        }
        
        @Override
        public String getEventType() {
            return "TemplateCreated";
        }
    }
    
    public record TemplateUpdatedEvent(
        TemplateId templateId,
        String name,
        int newVersion
    ) implements DomainEvent {
        @Override
        public Instant occurredAt() {
            return Instant.now();
        }
        
        @Override
        public String getAggregateId() {
            return templateId.value();
        }
        
        @Override
        public String getEventType() {
            return "TemplateUpdated";
        }
    }
    
    public record TemplateActivatedEvent(
        TemplateId templateId,
        String name
    ) implements DomainEvent {
        @Override
        public Instant occurredAt() {
            return Instant.now();
        }
        
        @Override
        public String getAggregateId() {
            return templateId.value();
        }
        
        @Override
        public String getEventType() {
            return "TemplateActivated";
        }
    }
    
    public record TemplateDeactivatedEvent(
        TemplateId templateId,
        String name
    ) implements DomainEvent {
        @Override
        public Instant occurredAt() {
            return Instant.now();
        }
        
        @Override
        public String getAggregateId() {
            return templateId.value();
        }
        
        @Override
        public String getEventType() {
            return "TemplateDeactivated";
        }
    }
}
