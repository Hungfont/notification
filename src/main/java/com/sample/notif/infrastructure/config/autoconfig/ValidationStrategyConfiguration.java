package com.sample.notif.infrastructure.config.autoconfig;

import com.sample.notif.domain.validation.ContentLengthValidator;
import com.sample.notif.domain.validation.RecipientFormatValidator;
import com.sample.notif.domain.validation.RequiredFieldsValidator;
import com.sample.notif.domain.validation.ScheduleValidator;
import com.sample.notif.domain.validation.ValidatorChain;
import com.sample.notif.domain.validation.strategy.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Spring configuration for validation strategies.
 * Uses IoC/DI to register all channel validation strategies.
 * Adding a new channel only requires creating a new strategy bean.
 */
@Configuration
public class ValidationStrategyConfiguration {
    
    // ========== Channel Validation Strategies ==========
    
    @Bean
    public ChannelValidationStrategy emailValidationStrategy() {
        return new EmailValidationStrategy();
    }
    
    @Bean
    public ChannelValidationStrategy smsValidationStrategy() {
        return new SmsValidationStrategy();
    }
    
    @Bean
    public ChannelValidationStrategy pushValidationStrategy() {
        return new PushValidationStrategy();
    }
    
    @Bean
    public ChannelValidationStrategy zaloValidationStrategy() {
        return new ZaloValidationStrategy();
    }
    
    @Bean
    public ChannelValidationStrategy inAppValidationStrategy() {
        return new InAppValidationStrategy();
    }
    
    // ========== Strategy Registry ==========
    
    /**
     * Registry that auto-discovers all ChannelValidationStrategy beans.
     * Spring injects all beans of type ChannelValidationStrategy into the list.
     */
    @Bean
    public ChannelValidationRegistry channelValidationRegistry(
            List<ChannelValidationStrategy> strategies) {
        return new DefaultChannelValidationRegistry(strategies);
    }
    
    // ========== Validators with IoC/DI ==========
    
    @Bean
    public RecipientFormatValidator recipientFormatValidator(
            ChannelValidationRegistry registry) {
        return new RecipientFormatValidator(registry);
    }
    
    @Bean
    public ContentLengthValidator contentLengthValidator(
            ChannelValidationRegistry registry) {
        return new ContentLengthValidator(registry);
    }
    
    @Bean
    public RequiredFieldsValidator requiredFieldsValidator() {
        return new RequiredFieldsValidator();
    }
    
    @Bean
    public ScheduleValidator scheduleValidator() {
        return new ScheduleValidator();
    }
    
    // ========== Validator Chain ==========
    
    /**
     * Pre-configured validator chain with all validators injected via DI.
     */
    @Bean
    public ValidatorChain validatorChain(
            RequiredFieldsValidator requiredFieldsValidator,
            RecipientFormatValidator recipientFormatValidator,
            ContentLengthValidator contentLengthValidator,
            ScheduleValidator scheduleValidator) {
        return ValidatorChain.builder()
            .addValidator(requiredFieldsValidator)
            .addValidator(recipientFormatValidator)
            .addValidator(contentLengthValidator)
            .addValidator(scheduleValidator)
            .build();
    }
}
