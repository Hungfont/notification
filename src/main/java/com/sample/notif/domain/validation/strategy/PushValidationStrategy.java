package com.sample.notif.domain.validation.strategy;

import com.sample.notif.domain.aggregate.notification.NotificationAggregate;
import com.sample.notif.domain.shared.enums.NotificationChannel;
import com.sample.notif.domain.validation.ValidationResult;

import java.util.regex.Pattern;

/**
 * Validation strategy for PUSH channel.
 * Validates device token format and push notification content constraints.
 */
public class PushValidationStrategy implements ChannelValidationStrategy {
    
    private static final Pattern DEVICE_TOKEN_PATTERN = Pattern.compile(
        "^[a-zA-Z0-9_-]{20,500}$"
    );
    
    private static final int TITLE_MAX = 100;
    private static final int BODY_MAX = 4096;
    
    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.PUSH;
    }
    
    @Override
    public ValidationResult validateRecipient(String recipientAddress) {
        if (!DEVICE_TOKEN_PATTERN.matcher(recipientAddress).matches()) {
            return ValidationResult.invalid(
                "INVALID_DEVICE_TOKEN",
                "Invalid device token format",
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
                "PUSH_TITLE_TOO_LONG",
                String.format("Push notification title exceeds %d characters", TITLE_MAX),
                "content.subject"
            ));
        }
        
        if (body.length() > BODY_MAX) {
            result = result.merge(ValidationResult.invalid(
                "PUSH_BODY_TOO_LONG",
                String.format("Push notification body exceeds %d characters", BODY_MAX),
                "content.body"
            ));
        }
        
        return result;
    }
}
