package com.sample.notif.domain.validation.strategy;

import com.sample.notif.domain.aggregate.notification.NotificationAggregate;
import com.sample.notif.domain.shared.enums.NotificationChannel;
import com.sample.notif.domain.validation.ValidationResult;

import java.util.regex.Pattern;

/**
 * Validation strategy for SMS channel.
 * Validates phone number format and message length constraints.
 */
public class SmsValidationStrategy implements ChannelValidationStrategy {
    
    private static final Pattern PHONE_PATTERN = Pattern.compile(
        "^\\+?[1-9]\\d{6,14}$"
    );
    
    private static final int MAX_LENGTH = 1600; // 10 segments
    
    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.SMS;
    }
    
    @Override
    public ValidationResult validateRecipient(String recipientAddress) {
        // Remove common formatting characters
        String normalized = recipientAddress.replaceAll("[\\s()-]", "");
        
        if (!PHONE_PATTERN.matcher(normalized).matches()) {
            return ValidationResult.invalid(
                "INVALID_PHONE_FORMAT",
                "Invalid phone number format: " + recipientAddress,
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
                "SMS_TOO_LONG",
                String.format("SMS body exceeds %d characters (got %d, %d segments)", 
                    MAX_LENGTH, body.length(), calculateSegments(body.length())),
                "content.body"
            );
        }
        return ValidationResult.success();
    }
    
    private int calculateSegments(int length) {
        if (length <= 160) return 1;
        return (int) Math.ceil(length / 153.0); // Multipart SMS uses 153 chars per segment
    }
}
