package com.sample.notif.domain.validation;

/**
 * Represents a single validation error.
 * Immutable value object with error code, message, and optional field reference.
 */
public record ValidationError(
    String code,
    String message,
    String field
) {
    public ValidationError {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Error code is required");
        }
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Error message is required");
        }
    }
    
    /**
     * Create an error without field reference.
     */
    public static ValidationError of(String code, String message) {
        return new ValidationError(code, message, null);
    }
    
    /**
     * Create an error with field reference.
     */
    public static ValidationError of(String code, String message, String field) {
        return new ValidationError(code, message, field);
    }
    
    /**
     * Check if this error has a field reference.
     */
    public boolean hasField() {
        return field != null && !field.isBlank();
    }
    
    @Override
    public String toString() {
        if (hasField()) {
            return String.format("[%s] %s (field: %s)", code, message, field);
        }
        return String.format("[%s] %s", code, message);
    }
}
