package com.sample.notif.domain.validation;

import com.sample.notif.domain.aggregate.notification.NotificationAggregate;
import com.sample.notif.domain.validation.strategy.ChannelValidationRegistry;

/**
 * Validates recipient address format based on notification channel.
 * Uses Strategy pattern with IoC/DI - delegates to channel-specific strategies.
 */
public class RecipientFormatValidator extends AbstractNotificationValidator {
    
    private final ChannelValidationRegistry validationRegistry;
    
    public RecipientFormatValidator(ChannelValidationRegistry validationRegistry) {
        this.validationRegistry = validationRegistry;
    }
    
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
        return validationRegistry
            .getStrategyOrThrow(notification.getChannel())
            .validateRecipient(notification.getRecipientAddress());
    }
}
