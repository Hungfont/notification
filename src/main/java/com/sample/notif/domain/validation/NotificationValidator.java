package com.sample.notif.domain.validation;

import com.sample.notif.domain.aggregate.notification.NotificationAggregate;

/**
 * Base interface for notification validators.
 * Part of Chain of Responsibility pattern.
 * 
 * Each validator performs specific validation and can delegate
 * to the next validator in the chain.
 */
public interface NotificationValidator {
    
    /**
     * Validate the notification.
     * @param notification The notification aggregate to validate
     * @return ValidationResult containing validation status and any errors
     */
    ValidationResult validate(NotificationAggregate notification);
    
    /**
     * Set the next validator in the chain.
     * @param next The next validator to invoke
     * @return The next validator for fluent chain building
     */
    NotificationValidator setNext(NotificationValidator next);
    
    /**
     * Get the validator name for logging and debugging.
     * @return The validator identifier
     */
    String getName();
    
    /**
     * Get the execution order/priority of this validator.
     * Lower numbers execute first.
     * @return The order value (default 100)
     */
    default int getOrder() {
        return 100;
    }
}
