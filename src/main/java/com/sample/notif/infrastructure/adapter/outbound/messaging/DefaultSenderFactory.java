package com.sample.notif.infrastructure.adapter.outbound.messaging;

import com.sample.notif.domain.port.outbound.NotificationSenderFactory;
import com.sample.notif.domain.port.outbound.NotificationSenderPort;
import com.sample.notif.domain.shared.enums.NotificationChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Abstract Factory implementation for notification senders.
 * Manages sender registration, selection, and availability.
 * 
 * Implements:
 * - Abstract Factory Pattern: Creates appropriate sender for channel
 * - Strategy Pattern: Different senders implement same interface
 */
@Component
public class DefaultSenderFactory implements NotificationSenderFactory {
    
    private static final Logger log = LoggerFactory.getLogger(DefaultSenderFactory.class);
    
    private final Map<NotificationChannel, List<NotificationSenderPort>> sendersByChannel;
    private final Map<NotificationChannel, Boolean> availabilityCache;
    
    public DefaultSenderFactory(List<NotificationSenderPort> senders) {
        this.sendersByChannel = new ConcurrentHashMap<>();
        this.availabilityCache = new ConcurrentHashMap<>();
        
        // Register all senders
        for (NotificationSenderPort sender : senders) {
            registerSender(sender);
        }
        
        log.info("Sender factory initialized with {} senders for {} channels",
            senders.size(), sendersByChannel.keySet());
    }
    
    private void registerSender(NotificationSenderPort sender) {
        NotificationChannel channel = sender.getChannel();
        sendersByChannel.computeIfAbsent(channel, k -> new ArrayList<>()).add(sender);
        log.debug("Registered sender {} for channel {}", 
            sender.getClass().getSimpleName(), channel);
    }
    
    @Override
    public Optional<NotificationSenderPort> getSender(NotificationChannel channel) {
        List<NotificationSenderPort> senders = sendersByChannel.get(channel);
        
        if (senders == null || senders.isEmpty()) {
            log.warn("No senders registered for channel: {}", channel);
            return Optional.empty();
        }
        
        // Return first available sender (could implement more sophisticated selection)
        for (NotificationSenderPort sender : senders) {
            if (sender.isAvailable()) {
                return Optional.of(sender);
            }
        }
        
        log.warn("No available senders for channel: {}", channel);
        return Optional.empty();
    }
    
    @Override
    public boolean hasSender(NotificationChannel channel) {
        // Check cache first
        Boolean cached = availabilityCache.get(channel);
        if (cached != null) {
            return cached;
        }
        
        boolean available = getSender(channel).isPresent();
        availabilityCache.put(channel, available);
        return available;
    }
    
    @Override
    public Set<NotificationChannel> getAvailableChannels() {
        return sendersByChannel.keySet().stream()
            .filter(this::hasSender)
            .collect(Collectors.toSet());
    }
    
    @Override
    public Set<NotificationSenderPort> getAllSenders() {
        return sendersByChannel.values().stream()
            .flatMap(List::stream)
            .collect(Collectors.toSet());
    }
    
    @Override
    public void refreshAvailability() {
        log.info("Refreshing sender availability");
        availabilityCache.clear();
        
        for (NotificationChannel channel : sendersByChannel.keySet()) {
            boolean available = hasSender(channel);
            log.debug("Channel {} availability: {}", channel, available);
        }
    }
    
    /**
     * Get sender statistics for monitoring.
     */
    public SenderStatistics getStatistics() {
        Map<NotificationChannel, Integer> senderCounts = new HashMap<>();
        Map<NotificationChannel, Boolean> availability = new HashMap<>();
        
        for (Map.Entry<NotificationChannel, List<NotificationSenderPort>> entry : 
                sendersByChannel.entrySet()) {
            senderCounts.put(entry.getKey(), entry.getValue().size());
            availability.put(entry.getKey(), hasSender(entry.getKey()));
        }
        
        return new SenderStatistics(senderCounts, availability);
    }
    
    /**
     * Statistics about registered senders.
     */
    public record SenderStatistics(
        Map<NotificationChannel, Integer> senderCounts,
        Map<NotificationChannel, Boolean> availability
    ) {}
}

