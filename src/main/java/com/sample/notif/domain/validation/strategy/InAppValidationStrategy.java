package com.sample.notif.domain.validation.strategy;

import com.sample.notif.domain.aggregate.notification.NotificationAggregate;
import com.sample.notif.domain.shared.enums.NotificationChannel;
import com.sample.notif.domain.validation.ValidationResult;

/**
 * Validation strategy for IN_APP channel.
 * Validates user ID format and in-app notification content constraints.
 */
public class InAppValidationStrategy implements ChannelValidationStrategy {
    
    private static final int TITLE_MAX = 200;
    private static final int BODY_MAX = 10000;
    
    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.IN_APP;
    }
    
    @Override
    public ValidationResult validateRecipient(String recipientAddress) {
        // In-app notifications use user IDs - basic validation
        if (recipientAddress == null || recipientAddress.isBlank()) {
            return ValidationResult.invalid(
                "INVALID_USER_ID",
                "Invalid user ID for in-app notification",
                "recipientAddress"
            );
        }
        return ValidationResult.success();
    }
    
    @Override
    public ValidationResult validateContent(NotificationAggregate notification) {
        ValidationResult result = ValidationResult.success();
        String title = notification.getContent().subject();
        String body = notification.getContent().body();
        
        if (title != null && title.length() > TITLE_MAX) {
            result = result.merge(ValidationResult.invalid(
                "IN_APP_TITLE_TOO_LONG",
                String.format("In-app notification title exceeds %d characters", TITLE_MAX),
                "content.subject"
            ));
        }
        
        if (body.length() > BODY_MAX) {
            result = result.merge(ValidationResult.invalid(
                "IN_APP_BODY_TOO_LONG",
                String.format("In-app notification body exceeds %d characters", BODY_MAX),
                "content.body"
            ));
        }
        
        return result;
    }
}
