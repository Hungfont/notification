package com.sample.notif.application.service;

import com.sample.notif.domain.aggregate.notification.NotificationAggregate;
import com.sample.notif.domain.aggregate.notification.NotificationContent;
import com.sample.notif.domain.aggregate.notification.NotificationId;
import com.sample.notif.domain.aggregate.notification.RecipientId;
import com.sample.notif.domain.port.outbound.*;
import com.sample.notif.domain.shared.enums.NotificationChannel;
import com.sample.notif.domain.shared.enums.NotificationPriority;
import com.sample.notif.domain.validation.ValidationResult;
import com.sample.notif.domain.validation.ValidatorChain;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

/**
 * Notification Orchestrator - coordinates the notification sending workflow.
 * 
 * Responsibilities:
 * 1. Validate notification through validator chain
 * 2. Check rate limits
 * 3. Render templates if needed
 * 4. Select appropriate sender via factory
 * 5. Execute send and handle results
 * 6. Publish domain events
 * 
 * This is the core workflow engine that the Facade delegates to.
 */
public class NotificationOrchestrator {
    
    private static final Logger log = LoggerFactory.getLogger(NotificationOrchestrator.class);
    
    private final NotificationRepository notificationRepository;
    private final NotificationSenderFactory senderFactory;
    private final RateLimiterPort rateLimiter;
    private final TemplateRendererPort templateRenderer;
    private final DomainEventPublisher eventPublisher;
    private final ValidatorChain validatorChain;
    
    public NotificationOrchestrator(
            NotificationRepository notificationRepository,
            NotificationSenderFactory senderFactory,
            RateLimiterPort rateLimiter,
            TemplateRendererPort templateRenderer,
            DomainEventPublisher eventPublisher,
            ValidatorChain validatorChain
    ) {
        this.notificationRepository = notificationRepository;
        this.senderFactory = senderFactory;
        this.rateLimiter = rateLimiter;
        this.templateRenderer = templateRenderer;
        this.eventPublisher = eventPublisher;
        this.validatorChain = validatorChain;
    }
    
    /**
     * Orchestrate the notification sending workflow.
     */
    public OrchestratorResult send(NotificationRequest request) {
        log.info("Orchestrating notification to {} via {}", 
            request.recipientId(), request.channel());
        
        try {
            // Step 1: Create notification aggregate
            NotificationAggregate notification = createNotification(request);
            
            // Step 2: Validate through chain
            ValidationResult validation = validatorChain.validate(notification);
            if (!validation.isValid()) {
                log.warn("Notification validation failed: {}", validation.getErrorMessage());
                notification.markAsFailed("Validation failed: " + validation.getErrorMessage());
                notificationRepository.save(notification);
                publishEvents(notification);
                return OrchestratorResult.validationFailed(
                    notification.getId().value(), validation);
            }
            
            // Step 3: Check rate limit
            RateLimitResult rateLimitResult = checkRateLimit(notification);
            if (!rateLimitResult.allowed()) {
                log.warn("Rate limit exceeded for {}", request.recipientId());
                notification.markAsRateLimited(rateLimitResult.reason());
                notificationRepository.save(notification);
                publishEvents(notification);
                return OrchestratorResult.rateLimited(
                    notification.getId().value(), rateLimitResult.reason());
            }
            
            // Step 4: Save notification (pending state)
            notificationRepository.save(notification);
            publishEvents(notification);
            
            // Step 5: Get sender from factory
            Optional<NotificationSenderPort> senderOpt = 
                senderFactory.getSender(request.channel());
            
            if (senderOpt.isEmpty()) {
                log.error("No sender available for channel: {}", request.channel());
                notification.markAsFailed("No sender available for channel: " + request.channel());
                notificationRepository.save(notification);
                publishEvents(notification);
                return OrchestratorResult.senderUnavailable(
                    notification.getId().value(), request.channel());
            }
            
            // Step 6: Send notification
            NotificationSenderPort sender = senderOpt.get();
            notification.startProcessing();
            notificationRepository.save(notification);
            
            NotificationSenderPort.SendResult sendResult = sender.send(notification);
            
            // Step 7: Update based on result
            if (sendResult.success()) {
                notification.markAsSent(sendResult.messageId());
                log.info("Notification {} sent successfully in {}ms", 
                    notification.getId(), sendResult.processingTimeMs());
            } else {
                notification.markAsFailed(sendResult.errorMessage());
                log.warn("Notification {} failed: {}", 
                    notification.getId(), sendResult.errorMessage());
            }
            
            // Step 8: Save final state and publish events
            notificationRepository.save(notification);
            publishEvents(notification);
            
            return sendResult.success() 
                ? OrchestratorResult.success(notification.getId().value(), sendResult.messageId())
                : OrchestratorResult.sendFailed(notification.getId().value(), 
                    sendResult.errorCode(), sendResult.errorMessage());
            
        } catch (Exception e) {
            log.error("Orchestration failed: {}", e.getMessage(), e);
            return OrchestratorResult.error("ORCHESTRATION_ERROR", e.getMessage());
        }
    }
    
    /**
     * Orchestrate sending with template.
     */
    public OrchestratorResult sendWithTemplate(TemplateNotificationRequest request) {
        log.info("Orchestrating template notification to {} via {}", 
            request.recipientId(), request.channel());
        
        try {
            // Render template
            if (!templateRenderer.templateExists(request.templateName())) {
                return OrchestratorResult.error("TEMPLATE_NOT_FOUND", 
                    "Template not found: " + request.templateName());
            }
            
            TemplateRendererPort.RenderedContent rendered = 
                templateRenderer.render(request.templateName(), request.templateVariables());
            
            // Create regular request with rendered content
            NotificationRequest notificationRequest = new NotificationRequest(
                request.channel(),
                request.recipientId(),
                request.recipientAddress(),
                rendered.subject(),
                rendered.body(),
                request.priority(),
                request.metadata(),
                request.scheduledAt()
            );
            
            return send(notificationRequest);
            
        } catch (Exception e) {
            log.error("Template orchestration failed: {}", e.getMessage(), e);
            return OrchestratorResult.error("TEMPLATE_ERROR", e.getMessage());
        }
    }
    
    /**
     * Orchestrate scheduled notification processing.
     */
    public BatchResult processScheduled() {
        log.info("Processing scheduled notifications");
        
        int processed = 0;
        int succeeded = 0;
        int failed = 0;
        long startTime = System.currentTimeMillis();
        
        var scheduledNotifications = notificationRepository.findScheduledBefore(Instant.now());
        
        for (NotificationAggregate notification : scheduledNotifications) {
            processed++;
            
            try {
                OrchestratorResult result = processExisting(notification);
                if (result.success()) {
                    succeeded++;
                } else {
                    failed++;
                }
            } catch (Exception e) {
                failed++;
                log.error("Failed to process scheduled notification {}: {}", 
                    notification.getId(), e.getMessage());
            }
        }
        
        long duration = System.currentTimeMillis() - startTime;
        log.info("Processed {} scheduled notifications in {}ms: {} succeeded, {} failed",
            processed, duration, succeeded, failed);
        
        return new BatchResult(processed, succeeded, failed, duration);
    }
    
    /**
     * Process an existing notification (for retry or scheduled delivery).
     */
    public OrchestratorResult processExisting(NotificationAggregate notification) {
        try {
            Optional<NotificationSenderPort> senderOpt = 
                senderFactory.getSender(notification.getChannel());
            
            if (senderOpt.isEmpty()) {
                notification.markAsFailed("No sender available");
                notificationRepository.save(notification);
                publishEvents(notification);
                return OrchestratorResult.senderUnavailable(
                    notification.getId().value(), notification.getChannel());
            }
            
            notification.startProcessing();
            notificationRepository.save(notification);
            
            NotificationSenderPort.SendResult sendResult = senderOpt.get().send(notification);
            
            if (sendResult.success()) {
                notification.markAsSent(sendResult.messageId());
            } else {
                notification.markAsFailed(sendResult.errorMessage());
            }
            
            notificationRepository.save(notification);
            publishEvents(notification);
            
            return sendResult.success()
                ? OrchestratorResult.success(notification.getId().value(), sendResult.messageId())
                : OrchestratorResult.sendFailed(notification.getId().value(),
                    sendResult.errorCode(), sendResult.errorMessage());
            
        } catch (Exception e) {
            log.error("Failed to process notification {}: {}", notification.getId(), e.getMessage());
            return OrchestratorResult.error("PROCESS_ERROR", e.getMessage());
        }
    }
    
    private NotificationAggregate createNotification(NotificationRequest request) {
        NotificationContent content = new NotificationContent(
            request.subject(),
            request.body(),
            null,
            null
        );
        
        NotificationAggregate notification;
        if (request.scheduledAt() != null) {
            notification = NotificationAggregate.createScheduled(
                request.channel(),
                RecipientId.of(request.recipientId()),
                request.recipientAddress(),
                content,
                request.priority(),
                request.scheduledAt()
            );
        } else {
            notification = NotificationAggregate.create(
                request.channel(),
                RecipientId.of(request.recipientId()),
                request.recipientAddress(),
                content,
                request.priority()
            );
        }
        
        if (request.metadata() != null) {
            request.metadata().forEach(notification::addMetadata);
        }
        
        return notification;
    }
    
    private RateLimitResult checkRateLimit(NotificationAggregate notification) {
        String key = String.format("notif:%s:%s", 
            notification.getChannel().name(),
            notification.getRecipient().value());
        
        RateLimiterPort.RateLimitResult result = rateLimiter.tryAcquire(key);
        return new RateLimitResult(result.allowed(), result.reason());
    }
    
    private void publishEvents(NotificationAggregate notification) {
        eventPublisher.publishAll(notification.getDomainEvents());
        notification.clearDomainEvents();
    }
    
    // Request/Response records
    
    public record NotificationRequest(
        NotificationChannel channel,
        String recipientId,
        String recipientAddress,
        String subject,
        String body,
        NotificationPriority priority,
        Map<String, String> metadata,
        Instant scheduledAt
    ) {}
    
    public record TemplateNotificationRequest(
        NotificationChannel channel,
        String recipientId,
        String recipientAddress,
        String templateName,
        Map<String, Object> templateVariables,
        NotificationPriority priority,
        Map<String, String> metadata,
        Instant scheduledAt
    ) {}
    
    public record OrchestratorResult(
        boolean success,
        String notificationId,
        String messageId,
        String errorCode,
        String errorMessage,
        ValidationResult validationResult
    ) {
        public static OrchestratorResult success(String notificationId, String messageId) {
            return new OrchestratorResult(true, notificationId, messageId, null, null, null);
        }
        
        public static OrchestratorResult validationFailed(String notificationId, 
                                                          ValidationResult validation) {
            return new OrchestratorResult(false, notificationId, null, 
                "VALIDATION_FAILED", validation.getErrorMessage(), validation);
        }
        
        public static OrchestratorResult rateLimited(String notificationId, String reason) {
            return new OrchestratorResult(false, notificationId, null, 
                "RATE_LIMITED", reason, null);
        }
        
        public static OrchestratorResult senderUnavailable(String notificationId, 
                                                           NotificationChannel channel) {
            return new OrchestratorResult(false, notificationId, null,
                "SENDER_UNAVAILABLE", "No sender available for channel: " + channel, null);
        }
        
        public static OrchestratorResult sendFailed(String notificationId, 
                                                    String errorCode, String errorMessage) {
            return new OrchestratorResult(false, notificationId, null, 
                errorCode, errorMessage, null);
        }
        
        public static OrchestratorResult error(String errorCode, String errorMessage) {
            return new OrchestratorResult(false, null, null, errorCode, errorMessage, null);
        }
    }
    
    public record RateLimitResult(boolean allowed, String reason) {}
    
    public record BatchResult(int processed, int succeeded, int failed, long durationMs) {}
}
