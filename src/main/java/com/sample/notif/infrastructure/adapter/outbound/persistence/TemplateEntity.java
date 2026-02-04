package com.sample.notif.infrastructure.adapter.outbound.persistence;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * JPA Entity for Template persistence.
 */
@Entity
@Table(name = "notification_templates")
public class TemplateEntity {
    
    @Id
    @Column(name = "id", length = 36)
    private String id;
    
    @Column(name = "name", nullable = false, length = 100)
    private String name;
    
    @Column(name = "description", length = 500)
    private String description;
    
    @Column(name = "channel", nullable = false, length = 20)
    private String channel;
    
    @Column(name = "subject_template", length = 500)
    private String subjectTemplate;
    
    @Column(name = "body_template", nullable = false, columnDefinition = "TEXT")
    private String bodyTemplate;
    
    @Column(name = "locale", length = 10)
    private String locale;
    
    @Column(name = "engine", length = 50)
    private String engine;
    
    @Column(name = "active")
    private boolean active = true;
    
    @Column(name = "version")
    private int version = 1;
    
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    
    @Column(name = "updated_at")
    private Instant updatedAt;
    
    @Version
    private Long jpaVersion;
    
    protected TemplateEntity() {}
    
    public static Builder builder() {
        return new Builder();
    }
    
    public static class Builder {
        private final TemplateEntity entity = new TemplateEntity();
        
        public Builder id(String id) { entity.id = id; return this; }
        public Builder name(String name) { entity.name = name; return this; }
        public Builder description(String description) { entity.description = description; return this; }
        public Builder channel(String channel) { entity.channel = channel; return this; }
        public Builder subjectTemplate(String subjectTemplate) { entity.subjectTemplate = subjectTemplate; return this; }
        public Builder bodyTemplate(String bodyTemplate) { entity.bodyTemplate = bodyTemplate; return this; }
        public Builder locale(String locale) { entity.locale = locale; return this; }
        public Builder engine(String engine) { entity.engine = engine; return this; }
        public Builder active(boolean active) { entity.active = active; return this; }
        public Builder version(int version) { entity.version = version; return this; }
        public Builder createdAt(Instant createdAt) { entity.createdAt = createdAt; return this; }
        public Builder updatedAt(Instant updatedAt) { entity.updatedAt = updatedAt; return this; }
        
        public TemplateEntity build() { return entity; }
    }
    
    // Getters
    public String getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getChannel() { return channel; }
    public String getSubjectTemplate() { return subjectTemplate; }
    public String getBodyTemplate() { return bodyTemplate; }
    public String getLocale() { return locale; }
    public String getEngine() { return engine; }
    public boolean isActive() { return active; }
    public int getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    
    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
        updatedAt = Instant.now();
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}

