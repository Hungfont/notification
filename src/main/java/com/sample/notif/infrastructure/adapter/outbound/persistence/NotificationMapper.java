package com.sample.notif.infrastructure.adapter.outbound.persistence;

import com.sample.notif.domain.aggregate.notification.*;
import com.sample.notif.domain.shared.enums.NotificationChannel;
import com.sample.notif.domain.shared.enums.NotificationPriority;
import com.sample.notif.domain.shared.enums.NotificationStatus;
import org.springframework.stereotype.Component;

/**
 * Mapper between Notification domain aggregate and JPA entity.
 * Handles the conversion between the rich domain model and the persistence model.
 */
@Component
public class NotificationMapper {
    
    /**
     * Convert domain aggregate to JPA entity.
     */
    public NotificationEntity toEntity(NotificationAggregate aggregate) {
        return NotificationEntity.builder()
            .id(aggregate.getId().value())
            .channel(aggregate.getChannel().name())
            .recipientId(aggregate.getRecipient().value())
            .recipientAddress(aggregate.getRecipientAddress())
            .subject(aggregate.getContent().subject())
            .body(aggregate.getContent().body())
            .templateName(aggregate.getContent().templateCode())
            .status(aggregate.getStatus().name())
            .priority(aggregate.getPriority().name())
            .externalId(aggregate.getExternalId())
            .retryCount(aggregate.getRetryCount())
            .lastError(aggregate.getLastError())
            .scheduledAt(aggregate.getScheduledAt())
            .sentAt(aggregate.getSentAt())
            .deliveredAt(aggregate.getDeliveredAt())
            .createdAt(aggregate.getCreatedAt())
            .updatedAt(aggregate.getUpdatedAt())
            .metadata(aggregate.getMetadata())
            .build();
    }
    
    /**
     * Convert JPA entity to domain aggregate.
     * Uses the reconstitute factory method to avoid triggering domain events.
     */
    public NotificationAggregate toDomain(NotificationEntity entity) {
        NotificationContent content = new NotificationContent(
            entity.getSubject(),
            entity.getBody(),
            entity.getTemplateName(),
            null
        );
        
        NotificationMetadata metadata = new NotificationMetadata(entity.getMetadata());
        
        return NotificationAggregate.reconstitute(
            NotificationId.of(entity.getId()),
            NotificationChannel.valueOf(entity.getChannel()),
            RecipientId.of(entity.getRecipientId()),
            entity.getRecipientAddress(),
            content,
            NotificationStatus.valueOf(entity.getStatus()),
            NotificationPriority.valueOf(entity.getPriority()),
            entity.getExternalId(),
            entity.getRetryCount(),
            entity.getLastError(),
            entity.getScheduledAt(),
            entity.getSentAt(),
            entity.getDeliveredAt(),
            entity.getCreatedAt(),
            entity.getUpdatedAt(),
            metadata
        );
    }
}

