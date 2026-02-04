package com.sample.notif.infrastructure.adapter.outbound.persistence;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

/**
 * Spring Data JPA Repository for NotificationEntity.
 */
@Repository
public interface NotificationJpaRepository extends JpaRepository<NotificationEntity, String> {
    
    List<NotificationEntity> findByStatus(String status);
    
    List<NotificationEntity> findByChannel(String channel);
    
    List<NotificationEntity> findByRecipientId(String recipientId);
    
    @Query("SELECT n FROM NotificationEntity n WHERE n.status = :status " +
           "ORDER BY n.priority DESC, n.createdAt ASC")
    List<NotificationEntity> findByStatusOrderByPriorityDescCreatedAtAsc(
        @Param("status") String status, 
        Pageable pageable
    );
    
    @Query("SELECT n FROM NotificationEntity n WHERE n.status = :status " +
           "AND n.scheduledAt <= :scheduledBefore")
    List<NotificationEntity> findByStatusAndScheduledAtBefore(
        @Param("status") String status,
        @Param("scheduledBefore") Instant scheduledBefore
    );
    
    @Query("SELECT n FROM NotificationEntity n WHERE n.status = :status " +
           "AND n.retryCount < :maxRetry")
    List<NotificationEntity> findByStatusAndRetryCountLessThan(
        @Param("status") String status,
        @Param("maxRetry") int maxRetry,
        Pageable pageable
    );
    
    long countByStatus(String status);
    
    long countByChannel(String channel);
    
    @Query("SELECT n FROM NotificationEntity n WHERE n.recipientId = :recipientId " +
           "AND n.channel = :channel AND n.createdAt >= :since")
    List<NotificationEntity> findRecentByRecipientAndChannel(
        @Param("recipientId") String recipientId,
        @Param("channel") String channel,
        @Param("since") Instant since
    );
}

