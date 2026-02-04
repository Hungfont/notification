package com.sample.notif.domain.validation;

import com.sample.notif.domain.aggregate.notification.NotificationAggregate;
import com.sample.notif.domain.shared.enums.NotificationChannel;

/**
 * Validates content length and format constraints based on channel.
 * Each channel has specific limits (SMS 1600 chars, Push 4096 chars, etc.)
 */
public class ContentLengthValidator extends AbstractNotificationValidator {
    
    private static final int EMAIL_SUBJECT_MAX = 200;
    private static final int EMAIL_BODY_MAX = 1_000_000; // 1MB text
    private static final int SMS_MAX_LENGTH = 1600; // 10 segments
    private static final int PUSH_TITLE_MAX = 100;
    private static final int PUSH_BODY_MAX = 4096;
    private static final int ZALO_MAX_LENGTH = 2000;
    
    @Override
    public String getName() {
        return "ContentLengthValidator";
    }
    
    @Override
    public int getOrder() {
        return 30;
    }
    
    @Override
    protected ValidationResult doValidate(NotificationAggregate notification) {
        NotificationChannel channel = notification.getChannel();
        String subject = notification.getContent().subject();
        String body = notification.getContent().body();
        
        return switch (channel) {
            case EMAIL -> validateEmailContent(subject, body);
            case SMS -> validateSmsContent(body);
            case PUSH -> validatePushContent(subject, body);
            case ZALO -> validateZaloContent(body);
        };
    }
    
    private ValidationResult validateEmailContent(String subject, String body) {
        ValidationResult result = ValidationResult.valid();
        
        if (subject == null || subject.isBlank()) {
            result = result.merge(ValidationResult.invalid(
                "EMAIL_SUBJECT_REQUIRED",
                "Email requires a subject",
                "content.subject"
            ));
        } else if (subject.length() > EMAIL_SUBJECT_MAX) {
            result = result.merge(ValidationResult.invalid(
                "EMAIL_SUBJECT_TOO_LONG",
                String.format("Email subject exceeds %d characters (got %d)", 
                    EMAIL_SUBJECT_MAX, subject.length()),
                "content.subject"
            ));
        }
        
        if (body.length() > EMAIL_BODY_MAX) {
            result = result.merge(ValidationResult.invalid(
                "EMAIL_BODY_TOO_LONG",
                String.format("Email body exceeds %d characters", EMAIL_BODY_MAX),
                "content.body"
            ));
        }
        
        return result;
    }
    
    private ValidationResult validateSmsContent(String body) {
        if (body.length() > SMS_MAX_LENGTH) {
            return ValidationResult.invalid(
                "SMS_TOO_LONG",
                String.format("SMS body exceeds %d characters (got %d, %d segments)", 
                    SMS_MAX_LENGTH, body.length(), calculateSmsSegments(body.length())),
                "content.body"
            );
        }
        return ValidationResult.valid();
    }
    
    private ValidationResult validatePushContent(String title, String body) {
        ValidationResult result = ValidationResult.valid();
        
        if (title != null && title.length() > PUSH_TITLE_MAX) {
            result = result.merge(ValidationResult.invalid(
                "PUSH_TITLE_TOO_LONG",
                String.format("Push notification title exceeds %d characters", PUSH_TITLE_MAX),
                "content.subject"
            ));
        }
        
        if (body.length() > PUSH_BODY_MAX) {
            result = result.merge(ValidationResult.invalid(
                "PUSH_BODY_TOO_LONG",
                String.format("Push notification body exceeds %d characters", PUSH_BODY_MAX),
                "content.body"
            ));
        }
        
        return result;
    }
    
    private ValidationResult validateZaloContent(String body) {
        if (body.length() > ZALO_MAX_LENGTH) {
            return ValidationResult.invalid(
                "ZALO_MESSAGE_TOO_LONG",
                String.format("Zalo message exceeds %d characters (got %d)", 
                    ZALO_MAX_LENGTH, body.length()),
                "content.body"
            );
        }
        return ValidationResult.valid();
    }
    
    private int calculateSmsSegments(int length) {
        if (length <= 160) return 1;
        return (int) Math.ceil(length / 153.0); // Multipart SMS uses 153 chars per segment
    }
}
