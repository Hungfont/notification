package com.sample.notif.infrastructure.adapter.outbound.persistence;

import com.sample.notif.domain.aggregate.notification.NotificationAggregate;
import com.sample.notif.domain.aggregate.notification.NotificationId;
import com.sample.notif.domain.port.outbound.NotificationRepository;
import com.sample.notif.domain.shared.enums.NotificationChannel;
import com.sample.notif.domain.shared.enums.NotificationStatus;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * JPA implementation of NotificationRepository port.
 * Adapts between domain aggregates and JPA entities.
 */
@Repository
public class JpaNotificationRepository implements NotificationRepository {
    
    @PersistenceContext
    private EntityManager entityManager;
    
    private final NotificationJpaRepository jpaRepository;
    private final NotificationMapper mapper;
    
    public JpaNotificationRepository(
            NotificationJpaRepository jpaRepository,
            NotificationMapper mapper
    ) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }
    
    @Override
    public NotificationAggregate save(NotificationAggregate notification) {
        NotificationEntity entity = mapper.toEntity(notification);
        NotificationEntity saved = jpaRepository.save(entity);
        return mapper.toDomain(saved);
    }
    
    @Override
    public Optional<NotificationAggregate> findById(NotificationId id) {
        return jpaRepository.findById(id.value())
            .map(mapper::toDomain);
    }
    
    @Override
    public List<NotificationAggregate> findByStatus(NotificationStatus status) {
        return jpaRepository.findByStatus(status.name())
            .stream()
            .map(mapper::toDomain)
            .collect(Collectors.toList());
    }
    
    @Override
    public List<NotificationAggregate> findByChannel(NotificationChannel channel) {
        return jpaRepository.findByChannel(channel.name())
            .stream()
            .map(mapper::toDomain)
            .collect(Collectors.toList());
    }
    
    @Override
    public List<NotificationAggregate> findPendingNotifications(int limit) {
        return jpaRepository.findByStatusOrderByPriorityDescCreatedAtAsc(
                NotificationStatus.PENDING.name(), 
                org.springframework.data.domain.PageRequest.of(0, limit)
            )
            .stream()
            .map(mapper::toDomain)
            .collect(Collectors.toList());
    }
    
    @Override
    public List<NotificationAggregate> findScheduledBefore(Instant scheduledBefore) {
        return jpaRepository.findByStatusAndScheduledAtBefore(
                NotificationStatus.PENDING.name(),
                scheduledBefore
            )
            .stream()
            .map(mapper::toDomain)
            .collect(Collectors.toList());
    }
    
    @Override
    public List<NotificationAggregate> findByRecipientId(String recipientId) {
        return jpaRepository.findByRecipientId(recipientId)
            .stream()
            .map(mapper::toDomain)
            .collect(Collectors.toList());
    }
    
    @Override
    public void deleteById(NotificationId id) {
        jpaRepository.deleteById(id.value());
    }
    
    @Override
    public boolean existsById(NotificationId id) {
        return jpaRepository.existsById(id.value());
    }
    
    @Override
    public long countByStatus(NotificationStatus status) {
        return jpaRepository.countByStatus(status.name());
    }
    
    @Override
    public List<NotificationAggregate> findFailedForRetry(int maxRetryCount, int limit) {
        return jpaRepository.findByStatusAndRetryCountLessThan(
                NotificationStatus.FAILED.name(),
                maxRetryCount,
                org.springframework.data.domain.PageRequest.of(0, limit)
            )
            .stream()
            .map(mapper::toDomain)
            .collect(Collectors.toList());
    }
}

