package com.sample.notif.application.port.inbound;

import com.sample.notif.domain.shared.enums.NotificationChannel;
import com.sample.notif.domain.shared.enums.NotificationStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Primary/Driving Port for querying notification information.
 * Follows CQRS pattern - separates queries from commands.
 */
public interface QueryNotificationUseCase {
    
    /**
     * Get a notification by ID.
     * @param notificationId The notification ID
     * @return The notification view if found
     */
    Optional<NotificationView> findById(String notificationId);
    
    /**
     * Get notifications by recipient.
     * @param recipientId The recipient ID
     * @return List of notification views
     */
    List<NotificationView> findByRecipient(String recipientId);
    
    /**
     * Get notifications by status.
     * @param status The status to filter by
     * @return List of notification views
     */
    List<NotificationView> findByStatus(NotificationStatus status);
    
    /**
     * Get notification statistics.
     * @return Current statistics
     */
    NotificationStatistics getStatistics();
    
    /**
     * Get notification statistics for a time range.
     * @param from Start time
     * @param to End time
     * @return Statistics for the time range
     */
    NotificationStatistics getStatistics(Instant from, Instant to);
    
    // View Models
    
    record NotificationView(
        String id,
        NotificationChannel channel,
        String recipientId,
        String recipientAddress,
        String subject,
        String body,
        NotificationStatus status,
        String priority,
        Instant createdAt,
        Instant sentAt,
        Instant deliveredAt,
        int retryCount,
        String lastError
    ) {}
    
    record NotificationStatistics(
        long totalCount,
        long pendingCount,
        long sentCount,
        long deliveredCount,
        long failedCount,
        double successRate,
        double averageDeliveryTimeMs,
        StatsByChannel statsByChannel
    ) {}
    
    record StatsByChannel(
        ChannelStats email,
        ChannelStats sms,
        ChannelStats push,
        ChannelStats zalo
    ) {}
    
    record ChannelStats(
        long total,
        long sent,
        long failed,
        double successRate
    ) {}
}
