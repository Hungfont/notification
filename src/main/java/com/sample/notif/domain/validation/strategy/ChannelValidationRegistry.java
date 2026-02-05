package com.sample.notif.domain.validation.strategy;

import com.sample.notif.domain.shared.enums.NotificationChannel;

import java.util.Optional;

/**
 * Registry for channel validation strategies.
 * Provides lookup functionality to find the appropriate strategy for a channel.
 * Implementations can be backed by Spring DI for automatic strategy discovery.
 */
public interface ChannelValidationRegistry {
    
    /**
     * Get the validation strategy for a specific channel.
     * @param channel the notification channel
     * @return Optional containing the strategy, or empty if no strategy registered
     */
    Optional<ChannelValidationStrategy> getStrategy(NotificationChannel channel);
    
    /**
     * Get the validation strategy for a channel, throwing if not found.
     * @param channel the notification channel
     * @return the validation strategy
     * @throws IllegalArgumentException if no strategy is registered for the channel
     */
    default ChannelValidationStrategy getStrategyOrThrow(NotificationChannel channel) {
        return getStrategy(channel)
            .orElseThrow(() -> new IllegalArgumentException(
                "No validation strategy registered for channel: " + channel));
    }
}
