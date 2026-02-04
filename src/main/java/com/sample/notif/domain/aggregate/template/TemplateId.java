package com.sample.notif.domain.aggregate.template;

import java.util.Objects;
import java.util.UUID;

/**
 * Value Object representing a unique Template identifier.
 * Immutable and validated at construction time.
 */
public record TemplateId(String value) {
    
    public TemplateId {
        Objects.requireNonNull(value, "Template ID cannot be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("Template ID cannot be blank");
        }
    }
    
    public static TemplateId generate() {
        return new TemplateId(UUID.randomUUID().toString());
    }
    
    public static TemplateId of(String value) {
        return new TemplateId(value);
    }
    
    @Override
    public String toString() {
        return value;
    }
}
