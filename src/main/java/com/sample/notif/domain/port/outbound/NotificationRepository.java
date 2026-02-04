package com.sample.notif.domain.port.outbound;

import com.sample.notif.domain.aggregate.notification.NotificationAggregate;
import com.sample.notif.domain.aggregate.notification.NotificationId;
import com.sample.notif.domain.shared.enums.NotificationChannel;
import com.sample.notif.domain.shared.enums.NotificationStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Repository Port for Notification Aggregate.
 * Defines the contract for notification persistence operations.
 * This is a secondary/driven port in hexagonal architecture.
 */
public interface NotificationRepository {
    
    /**
     * Save a notification aggregate.
     * @param notification The aggregate to save
     * @return The saved aggregate
     */
    NotificationAggregate save(NotificationAggregate notification);
    
    /**
     * Find a notification by its ID.
     * @param id The notification ID
     * @return Optional containing the aggregate if found
     */
    Optional<NotificationAggregate> findById(NotificationId id);
    
    /**
     * Find notifications by status.
     * @param status The status to filter by
     * @return List of matching aggregates
     */
    List<NotificationAggregate> findByStatus(NotificationStatus status);
    
    /**
     * Find notifications by channel.
     * @param channel The channel to filter by
     * @return List of matching aggregates
     */
    List<NotificationAggregate> findByChannel(NotificationChannel channel);
    
    /**
     * Find pending notifications ready for processing.
     * @param limit Maximum number to retrieve
     * @return List of pending aggregates
     */
    List<NotificationAggregate> findPendingNotifications(int limit);
    
    /**
     * Find notifications scheduled before a given time.
     * @param scheduledBefore The cutoff time
     * @return List of scheduled aggregates
     */
    List<NotificationAggregate> findScheduledBefore(Instant scheduledBefore);
    
    /**
     * Find notifications by recipient.
     * @param recipientId The recipient ID
     * @return List of notifications for the recipient
     */
    List<NotificationAggregate> findByRecipientId(String recipientId);
    
    /**
     * Delete a notification.
     * @param id The notification ID to delete
     */
    void deleteById(NotificationId id);
    
    /**
     * Check if a notification exists.
     * @param id The notification ID
     * @return true if exists
     */
    boolean existsById(NotificationId id);
    
    /**
     * Count notifications by status.
     * @param status The status to count
     * @return The count
     */
    long countByStatus(NotificationStatus status);
    
    /**
     * Find failed notifications for retry.
     * @param maxRetryCount Maximum retry count to include
     * @param limit Maximum number to retrieve
     * @return List of failed aggregates eligible for retry
     */
    List<NotificationAggregate> findFailedForRetry(int maxRetryCount, int limit);
}
