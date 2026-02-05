package com.sample.notif.domain.validation;

import com.sample.notif.domain.aggregate.notification.NotificationAggregate;
import com.sample.notif.domain.validation.strategy.ChannelValidationRegistry;

/**
 * Validates content length and format constraints based on channel.
 * Uses Strategy pattern with IoC/DI - delegates to channel-specific strategies.
 */
public class ContentLengthValidator extends AbstractNotificationValidator {
    
    private final ChannelValidationRegistry validationRegistry;
    
    public ContentLengthValidator(ChannelValidationRegistry validationRegistry) {
        this.validationRegistry = validationRegistry;
    }
    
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
        return validationRegistry
            .getStrategyOrThrow(notification.getChannel())
            .validateContent(notification);
    }
}
