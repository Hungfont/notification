package com.sample.notif.application.port.inbound;

import com.sample.notif.domain.shared.enums.NotificationChannel;
import com.sample.notif.domain.shared.enums.NotificationPriority;

import java.time.Instant;
import java.util.Map;

/**
 * Primary/Driving Port for sending notifications.
 * This is the main entry point for the application use cases.
 */
public interface SendNotificationUseCase {
    
    /**
     * Send a notification immediately.
     * @param command The send command
     * @return The result of the operation
     */
    SendNotificationResult send(SendNotificationCommand command);
    
    /**
     * Schedule a notification for future delivery.
     * @param command The schedule command
     * @return The result of the operation
     */
    SendNotificationResult schedule(ScheduleNotificationCommand command);
    
    /**
     * Send a notification using a template.
     * @param command The template send command
     * @return The result of the operation
     */
    SendNotificationResult sendWithTemplate(SendWithTemplateCommand command);
    
    // Commands
    
    record SendNotificationCommand(
        NotificationChannel channel,
        String recipientId,
        String recipientAddress,
        String subject,
        String body,
        NotificationPriority priority,
        Map<String, String> metadata
    ) {
        public SendNotificationCommand {
            if (channel == null) throw new IllegalArgumentException("Channel is required");
            if (recipientId == null || recipientId.isBlank()) 
                throw new IllegalArgumentException("Recipient ID is required");
            if (recipientAddress == null || recipientAddress.isBlank()) 
                throw new IllegalArgumentException("Recipient address is required");
            if (body == null || body.isBlank()) 
                throw new IllegalArgumentException("Body is required");
            if (priority == null) priority = NotificationPriority.NORMAL;
        }
    }
    
    record ScheduleNotificationCommand(
        NotificationChannel channel,
        String recipientId,
        String recipientAddress,
        String subject,
        String body,
        NotificationPriority priority,
        Instant scheduledAt,
        Map<String, String> metadata
    ) {
        public ScheduleNotificationCommand {
            if (channel == null) throw new IllegalArgumentException("Channel is required");
            if (recipientId == null || recipientId.isBlank()) 
                throw new IllegalArgumentException("Recipient ID is required");
            if (scheduledAt == null) 
                throw new IllegalArgumentException("Scheduled time is required");
            if (scheduledAt.isBefore(Instant.now())) 
                throw new IllegalArgumentException("Scheduled time must be in the future");
            if (priority == null) priority = NotificationPriority.NORMAL;
        }
    }
    
    record SendWithTemplateCommand(
        NotificationChannel channel,
        String recipientId,
        String recipientAddress,
        String templateName,
        Map<String, Object> templateVariables,
        NotificationPriority priority,
        Map<String, String> metadata
    ) {
        public SendWithTemplateCommand {
            if (channel == null) throw new IllegalArgumentException("Channel is required");
            if (recipientId == null || recipientId.isBlank()) 
                throw new IllegalArgumentException("Recipient ID is required");
            if (templateName == null || templateName.isBlank()) 
                throw new IllegalArgumentException("Template name is required");
            if (priority == null) priority = NotificationPriority.NORMAL;
        }
    }
    
    // Result
    
    record SendNotificationResult(
        boolean success,
        String notificationId,
        String message,
        String errorCode
    ) {
        public static SendNotificationResult success(String notificationId) {
            return new SendNotificationResult(true, notificationId, "Notification queued", null);
        }
        
        public static SendNotificationResult success(String notificationId, String message) {
            return new SendNotificationResult(true, notificationId, message, null);
        }
        
        public static SendNotificationResult failure(String errorCode, String message) {
            return new SendNotificationResult(false, null, message, errorCode);
        }
    }
}
