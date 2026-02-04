package com.sample.notif.application.facade;

import com.sample.notif.application.service.NotificationOrchestrator;
import com.sample.notif.application.service.NotificationOrchestrator.*;
import com.sample.notif.application.service.NotificationQueryService;
import com.sample.notif.application.port.inbound.QueryNotificationUseCase.*;
import com.sample.notif.domain.port.outbound.NotificationRepository;
import com.sample.notif.domain.port.outbound.NotificationSenderFactory;
import com.sample.notif.domain.aggregate.notification.NotificationAggregate;
import com.sample.notif.domain.aggregate.notification.NotificationId;
import com.sample.notif.domain.shared.enums.NotificationChannel;
import com.sample.notif.domain.shared.enums.NotificationPriority;
import com.sample.notif.domain.shared.enums.NotificationStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Notification Facade - Single entry point for all notification operations.
 * 
 * Implements Facade Pattern:
 * - Provides simplified interface to the complex notification subsystem
 * - Hides internal complexity (orchestrator, validators, senders, etc.)
 * - Entry point for REST API, Event Bus, Scheduler, and Admin UI
 * 
 * This facade delegates to:
 * - NotificationOrchestrator for send workflows
 * - NotificationQueryService for queries
 * - NotificationRepository for direct access when needed
 */
@Service
@Transactional
public class NotificationFacade {
    
    private static final Logger log = LoggerFactory.getLogger(NotificationFacade.class);
    
    private final NotificationOrchestrator orchestrator;
    private final NotificationQueryService queryService;
    private final NotificationRepository notificationRepository;
    private final NotificationSenderFactory senderFactory;
    
    public NotificationFacade(
            NotificationOrchestrator orchestrator,
            NotificationQueryService queryService,
            NotificationRepository notificationRepository,
            NotificationSenderFactory senderFactory
    ) {
        this.orchestrator = orchestrator;
        this.queryService = queryService;
        this.notificationRepository = notificationRepository;
        this.senderFactory = senderFactory;
    }
    
    // ==================== SEND OPERATIONS ====================
    
    /**
     * Send a notification immediately.
     */
    public SendResponse send(SendRequest request) {
        log.info("Facade: Send notification to {} via {}", 
            request.recipientId(), request.channel());
        
        NotificationRequest orchestratorRequest = new NotificationRequest(
            request.channel(),
            request.recipientId(),
            request.recipientAddress(),
            request.subject(),
            request.body(),
            request.priority() != null ? request.priority() : NotificationPriority.NORMAL,
            request.metadata(),
            null
        );
        
        OrchestratorResult result = orchestrator.send(orchestratorRequest);
        return toSendResponse(result);
    }
    
    /**
     * Schedule a notification for future delivery.
     */
    public SendResponse schedule(ScheduleRequest request) {
        log.info("Facade: Schedule notification to {} via {} at {}", 
            request.recipientId(), request.channel(), request.scheduledAt());
        
        NotificationRequest orchestratorRequest = new NotificationRequest(
            request.channel(),
            request.recipientId(),
            request.recipientAddress(),
            request.subject(),
            request.body(),
            request.priority() != null ? request.priority() : NotificationPriority.NORMAL,
            request.metadata(),
            request.scheduledAt()
        );
        
        OrchestratorResult result = orchestrator.send(orchestratorRequest);
        return toSendResponse(result);
    }
    
    /**
     * Send notification using a template.
     */
    public SendResponse sendWithTemplate(TemplateRequest request) {
        log.info("Facade: Send template notification to {} using {}", 
            request.recipientId(), request.templateName());
        
        TemplateNotificationRequest orchestratorRequest = new TemplateNotificationRequest(
            request.channel(),
            request.recipientId(),
            request.recipientAddress(),
            request.templateName(),
            request.templateVariables(),
            request.priority() != null ? request.priority() : NotificationPriority.NORMAL,
            request.metadata(),
            request.scheduledAt()
        );
        
        OrchestratorResult result = orchestrator.sendWithTemplate(orchestratorRequest);
        return toSendResponse(result);
    }
    
    /**
     * Send bulk notifications.
     */
    public BulkSendResponse sendBulk(List<SendRequest> requests) {
        log.info("Facade: Sending {} bulk notifications", requests.size());
        
        int succeeded = 0;
        int failed = 0;
        
        for (SendRequest request : requests) {
            SendResponse response = send(request);
            if (response.success()) {
                succeeded++;
            } else {
                failed++;
            }
        }
        
        return new BulkSendResponse(requests.size(), succeeded, failed);
    }
    
    // ==================== QUERY OPERATIONS ====================
    
    /**
     * Get notification by ID.
     */
    @Transactional(readOnly = true)
    public Optional<NotificationView> getById(String notificationId) {
        return queryService.findById(notificationId);
    }
    
    /**
     * Get notifications by recipient.
     */
    @Transactional(readOnly = true)
    public List<NotificationView> getByRecipient(String recipientId) {
        return queryService.findByRecipient(recipientId);
    }
    
    /**
     * Get notifications by status.
     */
    @Transactional(readOnly = true)
    public List<NotificationView> getByStatus(NotificationStatus status) {
        return queryService.findByStatus(status);
    }
    
    /**
     * Get notification statistics.
     */
    @Transactional(readOnly = true)
    public NotificationStatistics getStatistics() {
        return queryService.getStatistics();
    }
    
    /**
     * Get notification statistics for time range.
     */
    @Transactional(readOnly = true)
    public NotificationStatistics getStatistics(Instant from, Instant to) {
        return queryService.getStatistics(from, to);
    }
    
    // ==================== MANAGEMENT OPERATIONS ====================
    
    /**
     * Cancel a pending notification.
     */
    public CancelResponse cancel(String notificationId) {
        log.info("Facade: Cancel notification {}", notificationId);
        
        Optional<NotificationAggregate> notificationOpt = 
            notificationRepository.findById(NotificationId.of(notificationId));
        
        if (notificationOpt.isEmpty()) {
            return CancelResponse.notFound(notificationId);
        }
        
        NotificationAggregate notification = notificationOpt.get();
        
        try {
            notification.cancel("Cancelled via facade");
            notificationRepository.save(notification);
            return CancelResponse.success(notificationId);
        } catch (IllegalStateException e) {
            return CancelResponse.cannotCancel(notificationId, e.getMessage());
        }
    }
    
    /**
     * Retry a failed notification.
     */
    public RetryResponse retry(String notificationId) {
        log.info("Facade: Retry notification {}", notificationId);
        
        Optional<NotificationAggregate> notificationOpt = 
            notificationRepository.findById(NotificationId.of(notificationId));
        
        if (notificationOpt.isEmpty()) {
            return RetryResponse.notFound(notificationId);
        }
        
        NotificationAggregate notification = notificationOpt.get();
        
        if (notification.getStatus() != NotificationStatus.FAILED) {
            return RetryResponse.cannotRetry(notificationId, 
                "Can only retry failed notifications");
        }
        
        notification.retry();
        OrchestratorResult result = orchestrator.processExisting(notification);
        
        return result.success() 
            ? RetryResponse.success(notificationId, notification.getRetryCount())
            : RetryResponse.failed(notificationId, result.errorMessage());
    }
    
    /**
     * Process pending notifications (batch).
     */
    public BatchProcessResponse processPending(int batchSize) {
        log.info("Facade: Process pending notifications, batch size: {}", batchSize);
        
        List<NotificationAggregate> pending = 
            notificationRepository.findPendingNotifications(batchSize);
        
        int succeeded = 0;
        int failed = 0;
        long startTime = System.currentTimeMillis();
        
        for (NotificationAggregate notification : pending) {
            OrchestratorResult result = orchestrator.processExisting(notification);
            if (result.success()) {
                succeeded++;
            } else {
                failed++;
            }
        }
        
        long duration = System.currentTimeMillis() - startTime;
        return new BatchProcessResponse(pending.size(), succeeded, failed, duration);
    }
    
    /**
     * Process scheduled notifications.
     */
    public BatchProcessResponse processScheduled() {
        log.info("Facade: Process scheduled notifications");
        
        BatchResult result = orchestrator.processScheduled();
        return new BatchProcessResponse(
            result.processed(), result.succeeded(), result.failed(), result.durationMs());
    }
    
    // ==================== SYSTEM OPERATIONS ====================
    
    /**
     * Get available channels.
     */
    @Transactional(readOnly = true)
    public Set<NotificationChannel> getAvailableChannels() {
        return senderFactory.getAvailableChannels();
    }
    
    /**
     * Check if a channel is available.
     */
    @Transactional(readOnly = true)
    public boolean isChannelAvailable(NotificationChannel channel) {
        return senderFactory.hasSender(channel);
    }
    
    /**
     * Refresh sender availability.
     */
    public void refreshSenderAvailability() {
        senderFactory.refreshAvailability();
    }
    
    // ==================== HELPER METHODS ====================
    
    private SendResponse toSendResponse(OrchestratorResult result) {
        return new SendResponse(
            result.success(),
            result.notificationId(),
            result.messageId(),
            result.errorCode(),
            result.errorMessage()
        );
    }
    
    // ==================== REQUEST/RESPONSE RECORDS ====================
    
    public record SendRequest(
        NotificationChannel channel,
        String recipientId,
        String recipientAddress,
        String subject,
        String body,
        NotificationPriority priority,
        Map<String, String> metadata
    ) {}
    
    public record ScheduleRequest(
        NotificationChannel channel,
        String recipientId,
        String recipientAddress,
        String subject,
        String body,
        NotificationPriority priority,
        Map<String, String> metadata,
        Instant scheduledAt
    ) {}
    
    public record TemplateRequest(
        NotificationChannel channel,
        String recipientId,
        String recipientAddress,
        String templateName,
        Map<String, Object> templateVariables,
        NotificationPriority priority,
        Map<String, String> metadata,
        Instant scheduledAt
    ) {}
    
    public record SendResponse(
        boolean success,
        String notificationId,
        String messageId,
        String errorCode,
        String errorMessage
    ) {
        public static SendResponse success(String notificationId, String messageId) {
            return new SendResponse(true, notificationId, messageId, null, null);
        }
        
        public static SendResponse failure(String errorCode, String errorMessage) {
            return new SendResponse(false, null, null, errorCode, errorMessage);
        }
    }
    
    public record BulkSendResponse(int total, int succeeded, int failed) {}
    
    public record CancelResponse(boolean success, String notificationId, String message) {
        public static CancelResponse success(String notificationId) {
            return new CancelResponse(true, notificationId, "Notification cancelled");
        }
        
        public static CancelResponse notFound(String notificationId) {
            return new CancelResponse(false, notificationId, "Notification not found");
        }
        
        public static CancelResponse cannotCancel(String notificationId, String reason) {
            return new CancelResponse(false, notificationId, reason);
        }
    }
    
    public record RetryResponse(
        boolean success, 
        String notificationId, 
        String message, 
        int retryCount
    ) {
        public static RetryResponse success(String notificationId, int retryCount) {
            return new RetryResponse(true, notificationId, "Retry successful", retryCount);
        }
        
        public static RetryResponse notFound(String notificationId) {
            return new RetryResponse(false, notificationId, "Notification not found", 0);
        }
        
        public static RetryResponse cannotRetry(String notificationId, String reason) {
            return new RetryResponse(false, notificationId, reason, 0);
        }
        
        public static RetryResponse failed(String notificationId, String error) {
            return new RetryResponse(false, notificationId, "Retry failed: " + error, 0);
        }
    }
    
    public record BatchProcessResponse(int total, int succeeded, int failed, long durationMs) {}
}
