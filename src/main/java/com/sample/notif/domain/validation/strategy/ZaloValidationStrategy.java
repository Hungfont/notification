package com.sample.notif.domain.validation.strategy;

import com.sample.notif.domain.aggregate.notification.NotificationAggregate;
import com.sample.notif.domain.shared.enums.NotificationChannel;
import com.sample.notif.domain.validation.ValidationResult;

/**
 * Validation strategy for ZALO channel.
 * Validates Zalo ID format and message content constraints.
 */
public class ZaloValidationStrategy implements ChannelValidationStrategy {
    
    private static final int MAX_LENGTH = 2000;
    
    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.ZALO;
    }
    
    @Override
    public ValidationResult validateRecipient(String recipientAddress) {
        // Zalo IDs are typically numeric
        if (recipientAddress == null || recipientAddress.isBlank() || recipientAddress.length() < 5) {
            return ValidationResult.invalid(
                "INVALID_ZALO_ID",
                "Invalid Zalo ID format",
                "recipientAddress"
            );
        }
        return ValidationResult.success();
    }
    
    @Override
    public ValidationResult validateContent(NotificationAggregate notification) {
        String body = notification.getContent().body();
        
        if (body.length() > MAX_LENGTH) {
            return ValidationResult.invalid(
                "ZALO_MESSAGE_TOO_LONG",
                String.format("Zalo message exceeds %d characters (got %d)", 
                    MAX_LENGTH, body.length()),
                "content.body"
            );
        }
        return ValidationResult.success();
    }
}
