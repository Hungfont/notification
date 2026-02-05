package com.sample.notif.domain.validation.strategy;

import com.sample.notif.domain.aggregate.notification.NotificationAggregate;
import com.sample.notif.domain.shared.enums.NotificationChannel;
import com.sample.notif.domain.validation.ValidationResult;

import java.util.regex.Pattern;

/**
 * Validation strategy for EMAIL channel.
 * Validates email address format and content constraints.
 */
public class EmailValidationStrategy implements ChannelValidationStrategy {
    
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
        "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$"
    );
    
    private static final int SUBJECT_MAX = 200;
    private static final int BODY_MAX = 1_000_000; // 1MB text
    
    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.EMAIL;
    }
    
    @Override
    public ValidationResult validateRecipient(String recipientAddress) {
        if (!EMAIL_PATTERN.matcher(recipientAddress).matches()) {
            return ValidationResult.invalid(
                "INVALID_EMAIL_FORMAT",
                "Invalid email address format: " + recipientAddress,
                "recipientAddress"
            );
        }
        return ValidationResult.success();
    }
    
    @Override
    public ValidationResult validateContent(NotificationAggregate notification) {
        ValidationResult result = ValidationResult.success();
        String subject = notification.getContent().subject();
        String body = notification.getContent().body();
        
        if (subject == null || subject.isBlank()) {
            result = result.merge(ValidationResult.invalid(
                "EMAIL_SUBJECT_REQUIRED",
                "Email requires a subject",
                "content.subject"
            ));
        } else if (subject.length() > SUBJECT_MAX) {
            result = result.merge(ValidationResult.invalid(
                "EMAIL_SUBJECT_TOO_LONG",
                String.format("Email subject exceeds %d characters (got %d)", 
                    SUBJECT_MAX, subject.length()),
                "content.subject"
            ));
        }
        
        if (body.length() > BODY_MAX) {
            result = result.merge(ValidationResult.invalid(
                "EMAIL_BODY_TOO_LONG",
                String.format("Email body exceeds %d characters", BODY_MAX),
                "content.body"
            ));
        }
        
        return result;
    }
}
