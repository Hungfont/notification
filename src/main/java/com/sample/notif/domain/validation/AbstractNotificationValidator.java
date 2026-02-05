package com.sample.notif.domain.validation;

import com.sample.notif.domain.aggregate.notification.NotificationAggregate;

/**
 * Abstract base class for validators implementing Chain of Responsibility pattern.
 * Handles chain traversal logic so concrete validators focus on validation logic only.
 */
public abstract class AbstractNotificationValidator implements NotificationValidator {
    
    protected NotificationValidator nextValidator;
    
    @Override
    public NotificationValidator setNext(NotificationValidator next) {
        this.nextValidator = next;
        return next;
    }
    
    @Override
    public ValidationResult validate(NotificationAggregate notification) {
        // Perform this validator's validation
        ValidationResult result = doValidate(notification);
        
        // If validation failed and should stop chain, return immediately
        if (!result.isValid() && stopOnFailure()) {
            return result;
        }
        
        // Continue to next validator in chain
        if (nextValidator != null) {
            ValidationResult nextResult = nextValidator.validate(notification);
            return result.merge(nextResult);
        }
        
        return result;
    }
    
    /**
     * Perform the actual validation logic.
     * Subclasses implement this method.
     * @param notification The notification to validate
     * @return ValidationResult with any errors found
     */
    protected abstract ValidationResult doValidate(NotificationAggregate notification);
    
    /**
     * Whether to stop the chain if this validation fails.
     * Override to return true if subsequent validators should not run on failure.
     * Default is false (collect all errors).
     * @return true to stop chain on failure
     */
    protected boolean stopOnFailure() {
        return false;
    }
}
