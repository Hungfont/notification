package com.sample.notif.application.service;

import com.sample.notif.application.port.inbound.QueryNotificationUseCase;
import com.sample.notif.domain.aggregate.notification.NotificationAggregate;
import com.sample.notif.domain.aggregate.notification.NotificationId;
import com.sample.notif.domain.port.outbound.NotificationRepository;
import com.sample.notif.domain.shared.enums.NotificationChannel;
import com.sample.notif.domain.shared.enums.NotificationStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Application Service for notification queries.
 * Implements CQRS query side.
 */
@Service
@Transactional(readOnly = true)
public class NotificationQueryService implements QueryNotificationUseCase {
    
    private final NotificationRepository notificationRepository;
    
    public NotificationQueryService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }
    
    @Override
    public Optional<NotificationView> findById(String notificationId) {
        return notificationRepository.findById(NotificationId.of(notificationId))
            .map(this::toView);
    }
    
    @Override
    public List<NotificationView> findByRecipient(String recipientId) {
        return notificationRepository.findByRecipientId(recipientId)
            .stream()
            .map(this::toView)
            .collect(Collectors.toList());
    }
    
    @Override
    public List<NotificationView> findByStatus(NotificationStatus status) {
        return notificationRepository.findByStatus(status)
            .stream()
            .map(this::toView)
            .collect(Collectors.toList());
    }
    
    @Override
    public NotificationStatistics getStatistics() {
        return calculateStatistics(null, null);
    }
    
    @Override
    public NotificationStatistics getStatistics(Instant from, Instant to) {
        return calculateStatistics(from, to);
    }
    
    private NotificationView toView(NotificationAggregate notification) {
        return new NotificationView(
            notification.getId().value(),
            notification.getChannel(),
            notification.getRecipient().value(),
            notification.getRecipientAddress(),
            notification.getContent().subject(),
            notification.getContent().body(),
            notification.getStatus(),
            notification.getPriority().name(),
            notification.getCreatedAt(),
            notification.getSentAt(),
            notification.getDeliveredAt(),
            notification.getRetryCount(),
            notification.getLastError()
        );
    }
    
    private NotificationStatistics calculateStatistics(Instant from, Instant to) {
        long pending = notificationRepository.countByStatus(NotificationStatus.PENDING);
        long processing = notificationRepository.countByStatus(NotificationStatus.PROCESSING);
        long sent = notificationRepository.countByStatus(NotificationStatus.SENT);
        long delivered = notificationRepository.countByStatus(NotificationStatus.DELIVERED);
        long failed = notificationRepository.countByStatus(NotificationStatus.FAILED);
        
        long total = pending + processing + sent + delivered + failed;
        double successRate = total > 0 ? (double)(sent + delivered) / total * 100 : 0;
        
        // Calculate channel stats
        StatsByChannel channelStats = new StatsByChannel(
            calculateChannelStats(NotificationChannel.EMAIL),
            calculateChannelStats(NotificationChannel.SMS),
            calculateChannelStats(NotificationChannel.PUSH),
            calculateChannelStats(NotificationChannel.ZALO)
        );
        
        return new NotificationStatistics(
            total,
            pending,
            sent,
            delivered,
            failed,
            successRate,
            0, // TODO: Calculate average delivery time from history
            channelStats
        );
    }
    
    private ChannelStats calculateChannelStats(NotificationChannel channel) {
        List<NotificationAggregate> channelNotifications = 
            notificationRepository.findByChannel(channel);
        
        long total = channelNotifications.size();
        long sent = channelNotifications.stream()
            .filter(n -> n.getStatus() == NotificationStatus.SENT || 
                        n.getStatus() == NotificationStatus.DELIVERED)
            .count();
        long failed = channelNotifications.stream()
            .filter(n -> n.getStatus() == NotificationStatus.FAILED)
            .count();
        
        double successRate = total > 0 ? (double) sent / total * 100 : 0;
        
        return new ChannelStats(total, sent, failed, successRate);
    }
}
