package com.sample.notif.domain.validation;

import com.sample.notif.domain.aggregate.notification.NotificationAggregate;
import com.sample.notif.domain.shared.enums.NotificationChannel;

import java.util.regex.Pattern;

/**
 * Validates recipient address format based on notification channel.
 * Email, phone number, device token formats etc.
 */
public class RecipientFormatValidator extends AbstractNotificationValidator {
    
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
        "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$"
    );
    
    private static final Pattern PHONE_PATTERN = Pattern.compile(
        "^\\+?[1-9]\\d{6,14}$"
    );
    
    private static final Pattern DEVICE_TOKEN_PATTERN = Pattern.compile(
        "^[a-zA-Z0-9_-]{20,500}$"
    );
    
    @Override
    public String getName() {
        return "RecipientFormatValidator";
    }
    
    @Override
    public int getOrder() {
        return 20;
    }
    
    @Override
    protected ValidationResult doValidate(NotificationAggregate notification) {
        String address = notification.getRecipientAddress();
        NotificationChannel channel = notification.getChannel();
        
        return switch (channel) {
            case EMAIL -> validateEmail(address);
            case SMS -> validatePhone(address);
            case PUSH -> validateDeviceToken(address);
            case ZALO -> validateZaloId(address);
        };
    }
    
    private ValidationResult validateEmail(String email) {
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            return ValidationResult.invalid(
                "INVALID_EMAIL_FORMAT",
                "Invalid email address format: " + email,
                "recipientAddress"
            );
        }
        return ValidationResult.valid();
    }
    
    private ValidationResult validatePhone(String phone) {
        // Remove common formatting characters
        String normalized = phone.replaceAll("[\\s()-]", "");
        
        if (!PHONE_PATTERN.matcher(normalized).matches()) {
            return ValidationResult.invalid(
                "INVALID_PHONE_FORMAT",
                "Invalid phone number format: " + phone,
                "recipientAddress"
            );
        }
        return ValidationResult.valid();
    }
    
    private ValidationResult validateDeviceToken(String token) {
        if (!DEVICE_TOKEN_PATTERN.matcher(token).matches()) {
            return ValidationResult.invalid(
                "INVALID_DEVICE_TOKEN",
                "Invalid device token format",
                "recipientAddress"
            );
        }
        return ValidationResult.valid();
    }
    
    private ValidationResult validateZaloId(String zaloId) {
        // Zalo IDs are typically numeric
        if (zaloId == null || zaloId.isBlank() || zaloId.length() < 5) {
            return ValidationResult.invalid(
                "INVALID_ZALO_ID",
                "Invalid Zalo ID format",
                "recipientAddress"
            );
        }
        return ValidationResult.valid();
    }
}
