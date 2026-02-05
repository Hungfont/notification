package com.sample.notif.infrastructure.config.autoconfig;

import com.sample.notif.domain.shared.enums.NotificationChannel;
import com.sample.notif.domain.validation.strategy.ChannelValidationRegistry;
import com.sample.notif.domain.validation.strategy.ChannelValidationStrategy;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Default implementation of ChannelValidationRegistry.
 * Uses IoC/DI to auto-discover all ChannelValidationStrategy beans.
 * Strategies are registered by their channel type for O(1) lookup.
 */
public class DefaultChannelValidationRegistry implements ChannelValidationRegistry {
    
    private final Map<NotificationChannel, ChannelValidationStrategy> strategies;
    
    /**
     * Constructor injection - Spring will inject all ChannelValidationStrategy beans.
     * @param strategyList list of all registered validation strategies
     */
    public DefaultChannelValidationRegistry(List<ChannelValidationStrategy> strategyList) {
        this.strategies = new EnumMap<>(NotificationChannel.class);
        
        for (ChannelValidationStrategy strategy : strategyList) {
            NotificationChannel channel = strategy.getChannel();
            if (strategies.containsKey(channel)) {
                throw new IllegalStateException(
                    "Duplicate validation strategy for channel: " + channel);
            }
            strategies.put(channel, strategy);
        }
    }
    
    @Override
    public Optional<ChannelValidationStrategy> getStrategy(NotificationChannel channel) {
        return Optional.ofNullable(strategies.get(channel));
    }
}
