package com.sample.notif.domain.validation;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents the result of a validation operation.
 * Immutable value object containing validation status and errors.
 */
public record ValidationResult(
    boolean valid,
    List<ValidationError> errors
) {
    public ValidationResult {
        errors = errors != null ? List.copyOf(errors) : List.of();
    }
    
    /**
     * Create a successful validation result.
     */
    public static ValidationResult success() {
        return new ValidationResult(true, List.of());
    }
    
    /**
     * Check if this validation result is valid.
     */
    public boolean isValid() {
        return valid;
    }
    
    /**
     * Create a failed validation result with a single error.
     */
    public static ValidationResult invalid(String code, String message) {
        return new ValidationResult(false, List.of(ValidationError.of(code, message)));
    }
    
    /**
     * Create a failed validation result with a field-specific error.
     */
    public static ValidationResult invalid(String code, String message, String field) {
        return new ValidationResult(false, List.of(ValidationError.of(code, message, field)));
    }
    
    /**
     * Create a failed validation result with multiple errors.
     */
    public static ValidationResult invalid(List<ValidationError> errors) {
        return new ValidationResult(false, errors);
    }
    
    /**
     * Merge this result with another, combining errors.
     */
    public ValidationResult merge(ValidationResult other) {
        if (this.valid && other.valid) {
            return ValidationResult.success();
        }
        
        List<ValidationError> merged = new ArrayList<>(this.errors);
        merged.addAll(other.errors);
        return ValidationResult.invalid(merged);
    }
    
    /**
     * Get all error messages as a single string.
     */
    public String getErrorMessage() {
        return errors.stream()
            .map(ValidationError::message)
            .reduce((a, b) -> a + "; " + b)
            .orElse("");
    }
    
    /**
     * Get all error messages as a list.
     */
    public List<String> getErrorMessages() {
        return errors.stream()
            .map(ValidationError::message)
            .toList();
    }
    
    /**
     * Check if a specific error code is present.
     */
    public boolean hasErrorCode(String code) {
        return errors.stream().anyMatch(e -> e.code().equals(code));
    }
    
    /**
     * Get errors for a specific field.
     */
    public List<ValidationError> getFieldErrors(String field) {
        return errors.stream()
            .filter(e -> field.equals(e.field()))
            .toList();
    }
}
