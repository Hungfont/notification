package com.sample.notif.domain.validation;

import com.sample.notif.domain.aggregate.notification.NotificationAggregate;

/**
 * Validates that required notification fields are present.
 * First validator in the chain - stops on failure.
 */
public class RequiredFieldsValidator extends AbstractNotificationValidator {
    
    @Override
    public String getName() {
        return "RequiredFieldsValidator";
    }
    
    @Override
    public int getOrder() {
        return 10; // Run first
    }
    
    @Override
    protected boolean stopOnFailure() {
        return true; // Stop chain if required fields missing
    }
    
    @Override
    protected ValidationResult doValidate(NotificationAggregate notification) {
        if (notification == null) {
            return ValidationResult.invalid("REQUIRED_FIELD", "Notification cannot be null");
        }
        
        ValidationResult result = ValidationResult.success();
        
        if (notification.getChannel() == null) {
            result = result.merge(ValidationResult.invalid(
                "REQUIRED_FIELD", "Channel is required", "channel"));
        }
        
        if (notification.getRecipient() == null) {
            result = result.merge(ValidationResult.invalid(
                "REQUIRED_FIELD", "Recipient is required", "recipient"));
        }
        
        if (notification.getRecipientAddress() == null || notification.getRecipientAddress().isBlank()) {
            result = result.merge(ValidationResult.invalid(
                "REQUIRED_FIELD", "Recipient address is required", "recipientAddress"));
        }
        
        if (notification.getContent() == null) {
            result = result.merge(ValidationResult.invalid(
                "REQUIRED_FIELD", "Content is required", "content"));
        } else if (notification.getContent().body() == null || notification.getContent().body().isBlank()) {
            result = result.merge(ValidationResult.invalid(
                "REQUIRED_FIELD", "Message body is required", "content.body"));
        }
        
        return result;
    }
}
