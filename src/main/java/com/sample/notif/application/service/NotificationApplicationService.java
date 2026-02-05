package com.sample.notif.application.service;

import com.sample.notif.application.port.inbound.ManageNotificationUseCase;
import com.sample.notif.application.port.inbound.SendNotificationUseCase;
import com.sample.notif.domain.aggregate.notification.NotificationAggregate;
import com.sample.notif.domain.aggregate.notification.NotificationContent;
import com.sample.notif.domain.aggregate.notification.NotificationId;
import com.sample.notif.domain.aggregate.notification.RecipientId;
import com.sample.notif.domain.port.outbound.*;
import com.sample.notif.domain.service.NotificationDomainService;
import com.sample.notif.domain.shared.enums.NotificationStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Application Service implementing notification use cases.
 * Orchestrates domain logic and infrastructure concerns.
 */
@Service
@Transactional
public class NotificationApplicationService implements SendNotificationUseCase, ManageNotificationUseCase {
    
    private static final Logger log = LoggerFactory.getLogger(NotificationApplicationService.class);
    
    private final NotificationRepository notificationRepository;
    private final NotificationDomainService domainService;
    private final DomainEventPublisher eventPublisher;
    private final Map<String, NotificationSenderPort> senders;
    
    public NotificationApplicationService(
            NotificationRepository notificationRepository,
            NotificationDomainService domainService,
            DomainEventPublisher eventPublisher,
            List<NotificationSenderPort> senderList
    ) {
        this.notificationRepository = notificationRepository;
        this.domainService = domainService;
        this.eventPublisher = eventPublisher;
        this.senders = new java.util.HashMap<>();
        senderList.forEach(sender -> 
            senders.put(sender.getChannel().name(), sender)
        );
    }
    
    // SendNotificationUseCase implementation
    
    @Override
    public SendNotificationResult send(SendNotificationCommand command) {
        log.info("Processing send notification command for recipient: {}", command.recipientId());
        
        try {
            // Create notification content
            NotificationContent content = new NotificationContent(
                command.subject(),
                command.body(),
                null,
                null
            );
            
            // Validate content for channel
            var validation = domainService.validateForChannel(content, command.channel());
            if (!validation.isValid()) {
                return SendNotificationResult.failure("VALIDATION_ERROR", validation.getErrorMessage());
            }
            
            // Create aggregate
            NotificationAggregate notification = NotificationAggregate.create(
                command.channel(),
                RecipientId.of(command.recipientId()),
                command.recipientAddress(),
                content,
                command.priority()
            );
            
            // Add metadata
            if (command.metadata() != null) {
                command.metadata().forEach(notification::addMetadata);
            }
            
            // Check rate limit
            var rateLimitResult = domainService.checkRateLimit(notification);
            if (!rateLimitResult.allowed()) {
                notification.markAsRateLimited(rateLimitResult.reason());
                notificationRepository.save(notification);
                publishEvents(notification);
                return SendNotificationResult.failure("RATE_LIMITED", rateLimitResult.reason());
            }
            
            // Save notification
            notificationRepository.save(notification);
            publishEvents(notification);
            
            // Process immediately if not scheduled
            processNotification(notification);
            
            return SendNotificationResult.success(notification.getId().value());
            
        } catch (Exception e) {
            log.error("Failed to send notification", e);
            return SendNotificationResult.failure("INTERNAL_ERROR", e.getMessage());
        }
    }
    
    @Override
    public SendNotificationResult schedule(ScheduleNotificationCommand command) {
        log.info("Scheduling notification for recipient: {} at {}", 
            command.recipientId(), command.scheduledAt());
        
        try {
            NotificationContent content = new NotificationContent(
                command.subject(),
                command.body(),
                null,
                null
            );
            
            NotificationAggregate notification = NotificationAggregate.createScheduled(
                command.channel(),
                RecipientId.of(command.recipientId()),
                command.recipientAddress(),
                content,
                command.priority(),
                command.scheduledAt()
            );
            
            if (command.metadata() != null) {
                command.metadata().forEach(notification::addMetadata);
            }
            
            notificationRepository.save(notification);
            publishEvents(notification);
            
            return SendNotificationResult.success(
                notification.getId().value(), 
                "Notification scheduled for " + command.scheduledAt()
            );
            
        } catch (Exception e) {
            log.error("Failed to schedule notification", e);
            return SendNotificationResult.failure("INTERNAL_ERROR", e.getMessage());
        }
    }
    
    @Override
    public SendNotificationResult sendWithTemplate(SendWithTemplateCommand command) {
        log.info("Processing template notification for recipient: {} with template: {}", 
            command.recipientId(), command.templateName());
        
        try {
            // Render template
            NotificationContent content = domainService.renderTemplate(
                command.templateName(),
                command.templateVariables()
            );
            
            // Create and send
            SendNotificationCommand sendCommand = new SendNotificationCommand(
                command.channel(),
                command.recipientId(),
                command.recipientAddress(),
                content.subject(),
                content.body(),
                command.priority(),
                command.metadata()
            );
            
            return send(sendCommand);
            
        } catch (NotificationDomainService.TemplateNotFoundException e) {
            return SendNotificationResult.failure("TEMPLATE_NOT_FOUND", e.getMessage());
        } catch (Exception e) {
            log.error("Failed to send template notification", e);
            return SendNotificationResult.failure("INTERNAL_ERROR", e.getMessage());
        }
    }
    
    // ManageNotificationUseCase implementation
    
    @Override
    public CancelResult cancel(String notificationId) {
        log.info("Cancelling notification: {}", notificationId);
        
        Optional<NotificationAggregate> optNotification = 
            notificationRepository.findById(NotificationId.of(notificationId));
        
        if (optNotification.isEmpty()) {
            return CancelResult.failure(notificationId, "Notification not found");
        }
        
        NotificationAggregate notification = optNotification.get();
        
        try {
            notification.cancel("Cancelled by user");
            notificationRepository.save(notification);
            publishEvents(notification);
            return CancelResult.success(notificationId);
        } catch (IllegalStateException e) {
            return CancelResult.failure(notificationId, e.getMessage());
        }
    }
    
    @Override
    public RetryResult retry(String notificationId) {
        log.info("Retrying notification: {}", notificationId);
        
        Optional<NotificationAggregate> optNotification = 
            notificationRepository.findById(NotificationId.of(notificationId));
        
        if (optNotification.isEmpty()) {
            return RetryResult.failure(notificationId, "Notification not found");
        }
        
        NotificationAggregate notification = optNotification.get();
        
        if (!domainService.shouldRetry(notification, 5)) {
            return RetryResult.failure(notificationId, "Notification cannot be retried");
        }
        
        notification.retry();
        notificationRepository.save(notification);
        
        // Process immediately
        processNotification(notification);
        
        return RetryResult.success(notificationId, notification.getRetryCount());
    }
    
    @Override
    public ProcessResult processPending(int batchSize) {
        log.info("Processing pending notifications, batch size: {}", batchSize);
        
        long startTime = System.currentTimeMillis();
        int processed = 0;
        int succeeded = 0;
        int failed = 0;
        
        List<NotificationAggregate> pending = 
            notificationRepository.findPendingNotifications(batchSize);
        
        for (NotificationAggregate notification : pending) {
            processed++;
            boolean success = processNotification(notification);
            if (success) {
                succeeded++;
            } else {
                failed++;
            }
        }
        
        long duration = System.currentTimeMillis() - startTime;
        log.info("Processed {} notifications in {}ms: {} succeeded, {} failed", 
            processed, duration, succeeded, failed);
        
        return new ProcessResult(processed, succeeded, failed, duration);
    }
    
    @Override
    public ProcessResult processScheduled() {
        log.info("Processing scheduled notifications");
        
        long startTime = System.currentTimeMillis();
        int processed = 0;
        int succeeded = 0;
        int failed = 0;
        
        List<NotificationAggregate> scheduled = 
            notificationRepository.findScheduledBefore(Instant.now());
        
        for (NotificationAggregate notification : scheduled) {
            processed++;
            boolean success = processNotification(notification);
            if (success) {
                succeeded++;
            } else {
                failed++;
            }
        }
        
        long duration = System.currentTimeMillis() - startTime;
        return new ProcessResult(processed, succeeded, failed, duration);
    }
    
    // Private helper methods
    
    private boolean processNotification(NotificationAggregate notification) {
        try {
            notification.startProcessing();
            
            NotificationSenderPort sender = senders.get(notification.getChannel().name());
            if (sender == null || !sender.isAvailable()) {
                notification.markAsFailed("No sender available for channel: " + notification.getChannel());
                notificationRepository.save(notification);
                publishEvents(notification);
                return false;
            }
            
            NotificationSenderPort.SendResult result = sender.send(notification);
            
            if (result.success()) {
                notification.markAsSent(result.messageId());
            } else {
                notification.markAsFailed(result.errorMessage());
            }
            
            notificationRepository.save(notification);
            publishEvents(notification);
            
            return result.success();
            
        } catch (Exception e) {
            log.error("Error processing notification: {}", notification.getId(), e);
            notification.markAsFailed(e.getMessage());
            notificationRepository.save(notification);
            publishEvents(notification);
            return false;
        }
    }
    
    private void publishEvents(NotificationAggregate notification) {
        eventPublisher.publishAll(notification.getDomainEvents());
        notification.clearDomainEvents();
    }
}
