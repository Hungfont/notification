package com.sample.notif.domain.port.outbound;

import com.sample.notif.domain.shared.enums.NotificationChannel;

import java.util.Optional;
import java.util.Set;

/**
 * Abstract Factory port for creating notification senders.
 * Abstracts sender creation and selection strategy.
 */
public interface NotificationSenderFactory {
    
    /**
     * Get a sender for the specified channel.
     * @param channel The notification channel
     * @return Optional containing sender if available
     */
    Optional<NotificationSenderPort> getSender(NotificationChannel channel);
    
    /**
     * Get sender for channel or throw exception.
     * @param channel The notification channel
     * @return The sender
     * @throws SenderNotFoundException if no sender available
     */
    default NotificationSenderPort getSenderOrThrow(NotificationChannel channel) {
        return getSender(channel)
            .orElseThrow(() -> new SenderNotFoundException(
                "No sender available for channel: " + channel));
    }
    
    /**
     * Check if a sender is available for the channel.
     * @param channel The notification channel
     * @return true if sender is available
     */
    boolean hasSender(NotificationChannel channel);
    
    /**
     * Get all available channels.
     * @return Set of channels with available senders
     */
    Set<NotificationChannel> getAvailableChannels();
    
    /**
     * Get all registered senders.
     * @return Set of all senders
     */
    Set<NotificationSenderPort> getAllSenders();
    
    /**
     * Refresh sender availability status.
     */
    void refreshAvailability();
    
    /**
     * Exception thrown when no sender is found for a channel.
     */
    class SenderNotFoundException extends RuntimeException {
        public SenderNotFoundException(String message) {
            super(message);
        }
    }
}
