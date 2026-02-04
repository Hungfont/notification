package com.sample.notif.domain.port.outbound;

import com.sample.notif.domain.aggregate.notification.NotificationAggregate;
import com.sample.notif.domain.shared.enums.NotificationChannel;

/**
 * Port for sending notifications through various channels.
 * This is a secondary/driven port in hexagonal architecture.
 * Implementations are provided by infrastructure adapters.
 */
public interface NotificationSenderPort {
    
    /**
     * Send a notification through the channel.
     * @param notification The notification aggregate to send
     * @return The result of the send operation
     */
    SendResult send(NotificationAggregate notification);
    
    /**
     * Check if this sender supports the given channel.
     * @param channel The notification channel
     * @return true if supported
     */
    boolean supports(NotificationChannel channel);
    
    /**
     * Get the channel this sender handles.
     * @return The notification channel
     */
    NotificationChannel getChannel();
    
    /**
     * Check if the sender is available/healthy.
     * @return true if the sender can process notifications
     */
    boolean isAvailable();
    
    /**
     * Result of a send operation.
     */
    record SendResult(
        boolean success,
        String messageId,
        String errorCode,
        String errorMessage,
        long processingTimeMs
    ) {
        public static SendResult success(String messageId, long processingTimeMs) {
            return new SendResult(true, messageId, null, null, processingTimeMs);
        }
        
        public static SendResult failure(String errorCode, String errorMessage, long processingTimeMs) {
            return new SendResult(false, null, errorCode, errorMessage, processingTimeMs);
        }
        
        public boolean isRetryable() {
            // Retryable error codes
            return errorCode != null && (
                errorCode.startsWith("5") || // Server errors
                errorCode.equals("TIMEOUT") ||
                errorCode.equals("CONNECTION_ERROR") ||
                errorCode.equals("RATE_LIMITED")
            );
        }
    }
}
