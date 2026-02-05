package com.sample.notif.domain.validation;

import com.sample.notif.domain.aggregate.notification.NotificationAggregate;

import java.time.Instant;

/**
 * Validates scheduling constraints for scheduled notifications.
 * Ensures scheduled time is valid and within acceptable bounds.
 */
public class ScheduleValidator extends AbstractNotificationValidator {
    
    private static final long MIN_SCHEDULE_AHEAD_SECONDS = 60; // At least 1 minute ahead
    private static final long MAX_SCHEDULE_AHEAD_DAYS = 365;    // At most 1 year ahead
    
    @Override
    public String getName() {
        return "ScheduleValidator";
    }
    
    @Override
    public int getOrder() {
        return 40;
    }
    
    @Override
    protected ValidationResult doValidate(NotificationAggregate notification) {
        // Only validate if notification is scheduled
        if (!notification.isScheduled()) {
            return ValidationResult.success();
        }
        
        Instant scheduledAt = notification.getScheduledAt();
        Instant now = Instant.now();
        
        // Check if scheduled time is in the past
        if (scheduledAt.isBefore(now)) {
            return ValidationResult.invalid(
                "SCHEDULE_IN_PAST",
                "Scheduled time cannot be in the past",
                "scheduledAt"
            );
        }
        
        // Check if scheduled too soon
        long secondsAhead = scheduledAt.getEpochSecond() - now.getEpochSecond();
        if (secondsAhead < MIN_SCHEDULE_AHEAD_SECONDS) {
            return ValidationResult.invalid(
                "SCHEDULE_TOO_SOON",
                String.format("Notification must be scheduled at least %d seconds ahead", 
                    MIN_SCHEDULE_AHEAD_SECONDS),
                "scheduledAt"
            );
        }
        
        // Check if scheduled too far in the future
        long daysAhead = secondsAhead / 86400;
        if (daysAhead > MAX_SCHEDULE_AHEAD_DAYS) {
            return ValidationResult.invalid(
                "SCHEDULE_TOO_FAR",
                String.format("Notification cannot be scheduled more than %d days ahead", 
                    MAX_SCHEDULE_AHEAD_DAYS),
                "scheduledAt"
            );
        }
        
        return ValidationResult.success();
    }
}
