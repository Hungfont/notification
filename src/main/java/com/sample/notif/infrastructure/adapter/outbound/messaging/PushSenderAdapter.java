package com.sample.notif.infrastructure.adapter.outbound.messaging;

import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.Notification;
import com.sample.notif.domain.aggregate.notification.NotificationAggregate;
import com.sample.notif.domain.port.outbound.NotificationSenderPort;
import com.sample.notif.domain.shared.enums.NotificationChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Push notification sender adapter using Firebase Cloud Messaging.
 * Implements NotificationSenderPort for PUSH channel.
 * 
 * Configured via @ConditionalOnProperty in SenderAutoConfiguration.
 */
public class PushSenderAdapter implements NotificationSenderPort {
    
    private static final Logger log = LoggerFactory.getLogger(PushSenderAdapter.class);
    
    private final boolean initialized;
    
    public PushSenderAdapter() {
        this.initialized = !FirebaseApp.getApps().isEmpty();
        if (initialized) {
            log.info("Firebase Push sender initialized successfully");
        } else {
            log.warn("Firebase not configured, push notifications disabled");
        }
    }
    
    @Override
    public SendResult send(NotificationAggregate notification) {
        if (!initialized) {
            return SendResult.failure("NOT_CONFIGURED", "Push sender not configured", 0);
        }
        
        long startTime = System.currentTimeMillis();
        
        try {
            // Build FCM message
            Message.Builder messageBuilder = Message.builder()
                .setToken(notification.getRecipientAddress()); // FCM device token
            
            // Add notification payload
            Notification.Builder notificationBuilder = Notification.builder()
                .setBody(notification.getContent().body());
            
            if (notification.getContent().subject() != null) {
                notificationBuilder.setTitle(notification.getContent().subject());
            }
            
            messageBuilder.setNotification(notificationBuilder.build());
            
            // Add custom data from metadata
            notification.getMetadata().forEach(messageBuilder::putData);
            
            // Send message
            String messageId = FirebaseMessaging.getInstance().send(messageBuilder.build());
            
            long processingTime = System.currentTimeMillis() - startTime;
            
            log.info("Push notification sent successfully to {} with ID: {} in {}ms",
                notification.getRecipientAddress(), messageId, processingTime);
            
            return SendResult.success(messageId, processingTime);
            
        } catch (Exception e) {
            long processingTime = System.currentTimeMillis() - startTime;
            log.error("Failed to send push notification to {}: {}", 
                notification.getRecipientAddress(), e.getMessage());
            
            return SendResult.failure(
                categorizeError(e),
                e.getMessage(),
                processingTime
            );
        }
    }
    
    @Override
    public boolean supports(NotificationChannel channel) {
        return channel == NotificationChannel.PUSH;
    }
    
    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.PUSH;
    }
    
    @Override
    public boolean isAvailable() {
        return initialized;
    }
    
    private String categorizeError(Exception e) {
        String message = e.getMessage() != null ? e.getMessage().toLowerCase() : "";
        
        if (message.contains("not registered") || message.contains("invalid registration")) {
            return "INVALID_TOKEN";
        }
        if (message.contains("quota") || message.contains("rate")) {
            return "RATE_LIMITED";
        }
        if (message.contains("timeout")) {
            return "TIMEOUT";
        }
        if (message.contains("authentication") || message.contains("permission")) {
            return "AUTH_ERROR";
        }
        
        return "SEND_ERROR";
    }
}

