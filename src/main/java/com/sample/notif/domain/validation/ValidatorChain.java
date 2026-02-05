package com.sample.notif.domain.validation;

import com.sample.notif.domain.aggregate.notification.NotificationAggregate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Builds and manages the validator chain.
 * Implements Chain of Responsibility pattern for notification validation.
 * 
 * Usage:
 * <pre>
 *   ValidatorChain chain = ValidatorChain.builder()
 *       .addValidator(new RequiredFieldsValidator())
 *       .addValidator(new RecipientFormatValidator())
 *       .addValidator(new ContentLengthValidator())
 *       .build();
 *   
 *   ValidationResult result = chain.validate(notification);
 * </pre>
 */
public class ValidatorChain {
    
    private static final Logger log = LoggerFactory.getLogger(ValidatorChain.class);
    
    private final NotificationValidator firstValidator;
    private final List<NotificationValidator> validators;
    
    private ValidatorChain(List<NotificationValidator> validators) {
        this.validators = List.copyOf(validators);
        this.firstValidator = buildChain(validators);
    }
    
    /**
     * Validate a notification through the entire chain.
     * @param notification The notification to validate
     * @return Aggregated validation result
     */
    public ValidationResult validate(NotificationAggregate notification) {
        if (firstValidator == null) {
            log.warn("No validators configured in chain");
            return ValidationResult.success();
        }
        
        log.debug("Starting validation chain for notification: {}", 
            notification != null ? notification.getId() : "null");
        
        ValidationResult result = firstValidator.validate(notification);
        
        if (result.isValid()) {
            log.debug("Validation passed for notification: {}", notification.getId());
        } else {
            log.debug("Validation failed with {} errors for notification: {}", 
                result.errors().size(), notification.getId());
        }
        
        return result;
    }
    
    /**
     * Get all validators in the chain.
     */
    public List<NotificationValidator> getValidators() {
        return validators;
    }
    
    /**
     * Create a new builder for constructing validator chains.
     */
    public static Builder builder() {
        return new Builder();
    }
    
    /**
     * Create a default validator chain with standard validators.
     * Note: This creates validators without IoC/DI. For production use,
     * prefer using {@link #createDefault(ChannelValidationRegistry)} or
     * inject a pre-configured ValidatorChain bean.
     * @deprecated Use createDefault(ChannelValidationRegistry) for full IoC support
     */
    @Deprecated
    public static ValidatorChain createDefault() {
        return builder()
            .addValidator(new RequiredFieldsValidator())
            .addValidator(new ScheduleValidator())
            .build();
    }
    
    /**
     * Create a default validator chain with IoC/DI support.
     * Uses the provided registry for strategy-based validation.
     * @param validationRegistry the channel validation registry
     * @return a fully configured validator chain
     */
    public static ValidatorChain createDefault(
            com.sample.notif.domain.validation.strategy.ChannelValidationRegistry validationRegistry) {
        return builder()
            .addValidator(new RequiredFieldsValidator())
            .addValidator(new RecipientFormatValidator(validationRegistry))
            .addValidator(new ContentLengthValidator(validationRegistry))
            .addValidator(new ScheduleValidator())
            .build();
    }
    
    private NotificationValidator buildChain(List<NotificationValidator> validators) {
        if (validators.isEmpty()) {
            return null;
        }
        
        // Sort by order
        List<NotificationValidator> sorted = new ArrayList<>(validators);
        sorted.sort(Comparator.comparingInt(NotificationValidator::getOrder));
        
        // Build chain
        NotificationValidator first = sorted.get(0);
        NotificationValidator current = first;
        
        for (int i = 1; i < sorted.size(); i++) {
            current = current.setNext(sorted.get(i));
        }
        
        log.info("Built validator chain with {} validators: {}", 
            sorted.size(),
            sorted.stream().map(NotificationValidator::getName).toList());
        
        return first;
    }
    
    /**
     * Builder for constructing ValidatorChain instances.
     */
    public static class Builder {
        private final List<NotificationValidator> validators = new ArrayList<>();
        
        /**
         * Add a validator to the chain.
         * Validators will be sorted by their order value.
         */
        public Builder addValidator(NotificationValidator validator) {
            if (validator != null) {
                validators.add(validator);
            }
            return this;
        }
        
        /**
         * Add multiple validators to the chain.
         */
        public Builder addValidators(List<NotificationValidator> validators) {
            if (validators != null) {
                validators.forEach(this::addValidator);
            }
            return this;
        }
        
        /**
         * Build the validator chain.
         */
        public ValidatorChain build() {
            return new ValidatorChain(validators);
        }
    }
}
