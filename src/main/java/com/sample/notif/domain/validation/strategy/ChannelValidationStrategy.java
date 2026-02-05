package com.sample.notif.domain.validation.strategy;

import com.sample.notif.domain.aggregate.notification.NotificationAggregate;
import com.sample.notif.domain.shared.enums.NotificationChannel;
import com.sample.notif.domain.validation.ValidationResult;

/**
 * Strategy interface for channel-specific validation.
 * Each channel implements its own validation rules for recipient format and content.
 * Uses IoC/DI pattern - implementations are auto-discovered and registered.
 */
public interface ChannelValidationStrategy {
    
    /**
     * The channel this strategy handles.
     * @return the NotificationChannel
     */
    NotificationChannel getChannel();
    
    /**
     * Validate recipient address format for this channel.
     * @param recipientAddress the recipient address to validate
     * @return ValidationResult with any errors found
     */
    ValidationResult validateRecipient(String recipientAddress);
    
    /**
     * Validate content constraints for this channel.
     * @param notification the notification aggregate to validate
     * @return ValidationResult with any errors found
     */
    ValidationResult validateContent(NotificationAggregate notification);
}
