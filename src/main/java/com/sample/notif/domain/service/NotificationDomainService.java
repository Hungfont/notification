package com.sample.notif.domain.service;

import com.sample.notif.domain.aggregate.notification.NotificationAggregate;
import com.sample.notif.domain.aggregate.notification.NotificationContent;
import com.sample.notif.domain.aggregate.notification.RecipientId;
import com.sample.notif.domain.port.outbound.RateLimiterPort;
import com.sample.notif.domain.port.outbound.TemplateRendererPort;
import com.sample.notif.domain.shared.enums.NotificationChannel;
import com.sample.notif.domain.shared.enums.NotificationPriority;
import com.sample.notif.domain.validation.strategy.ChannelValidationRegistry;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Domain Service for notification-related business logic
 * that doesn't naturally fit within an aggregate.
 */
public class NotificationDomainService {
    
    private final RateLimiterPort rateLimiter;
    private final TemplateRendererPort templateRenderer;
    private final ChannelValidationRegistry validationRegistry;
    
    public NotificationDomainService(
            RateLimiterPort rateLimiter,
            TemplateRendererPort templateRenderer,
            ChannelValidationRegistry validationRegistry
    ) {
        this.rateLimiter = Objects.requireNonNull(rateLimiter);
        this.templateRenderer = Objects.requireNonNull(templateRenderer);
        this.validationRegistry = validationRegistry; // Optional, can be null
    }
    
    /**
     * Check if a notification can be sent based on rate limits.
     */
    public RateLimitCheckResult checkRateLimit(NotificationAggregate notification) {
        String key = buildRateLimitKey(notification);
        RateLimiterPort.RateLimitResult result = rateLimiter.tryAcquire(key);
        
        return new RateLimitCheckResult(
            result.allowed(),
            result.remainingRequests(),
            result.resetTimeSeconds(),
            result.reason()
        );
    }
    
    /**
     * Render notification content using a template.
     */
    public NotificationContent renderTemplate(
            String templateName,
            Map<String, Object> variables
    ) {
        if (!templateRenderer.templateExists(templateName)) {
            throw new TemplateNotFoundException("Template not found: " + templateName);
        }
        
        TemplateRendererPort.RenderedContent rendered = 
            templateRenderer.render(templateName, variables);
        
        return new NotificationContent(
            rendered.subject(),
            rendered.body(),
            templateName,
            null
        );
    }
    
    /**
     * Render inline template content.
     */
    public NotificationContent renderInlineTemplate(
            String subject,
            String bodyTemplate,
            Map<String, Object> variables
    ) {
        TemplateRendererPort.RenderedContent rendered = 
            templateRenderer.renderInline(bodyTemplate, variables);
        
        return new NotificationContent(
            subject != null ? subject : rendered.subject(),
            rendered.body(),
            null,
            null
        );
    }
    
    /**
     * Calculate priority score for scheduling.
     */
    public int calculatePriorityScore(NotificationAggregate notification) {
        int baseScore = notification.getPriority().getLevel() * 100;
        
        // Add time-based urgency
        if (notification.isScheduled()) {
            long minutesUntilScheduled = 
                java.time.Duration.between(
                    java.time.Instant.now(),
                    notification.getScheduledAt()
                ).toMinutes();
            
            if (minutesUntilScheduled <= 5) {
                baseScore += 50;
            } else if (minutesUntilScheduled <= 15) {
                baseScore += 25;
            }
        }
        
        // Boost for retry attempts (prevent starvation)
        baseScore += notification.getRetryCount() * 10;
        
        return baseScore;
    }
    
    /**
     * Determine if a notification should be retried.
     */
    public boolean shouldRetry(NotificationAggregate notification, int maxRetries) {
        if (notification.getRetryCount() >= maxRetries) {
            return false;
        }
        
        // Don't retry cancelled notifications
        if (notification.isCancelled()) {
            return false;
        }
        
        // Check if the error is retryable
        return notification.getLastError() != null && 
               isRetryableError(notification.getLastError());
    }
    
    /**
     * Calculate backoff delay for retry.
     */
    public long calculateRetryDelay(int retryCount) {
        // Exponential backoff: 1s, 2s, 4s, 8s, 16s... capped at 5 minutes
        long delayMs = (long) (1000 * Math.pow(2, retryCount));
        return Math.min(delayMs, 5 * 60 * 1000);
    }
    
    /**
     * Validate notification content for the given channel.
     * Uses Strategy pattern - delegates to channel-specific validation strategies.
     */
    public ValidationResult validateForChannel(
            NotificationContent content,
            NotificationChannel channel
    ) {
        if (validationRegistry == null) {
            // Fallback to basic validation if registry not available
            return new ValidationResult(true, List.of());
        }
        
        return validationRegistry.getStrategy(channel)
            .map(strategy -> {
                // Create a minimal aggregate for validation using the factory method
                var tempAggregate = NotificationAggregate.create(
                    channel,
                    new RecipientId("validation-temp"),
                    "validation@temp.local",
                    content,
                    NotificationPriority.NORMAL
                );
                var result = strategy.validateContent(tempAggregate);
                return new ValidationResult(result.isValid(), 
                    result.errors().stream().map(e -> e.message()).toList());
            })
            .orElse(new ValidationResult(true, List.of()));
    }
    
    private String buildRateLimitKey(NotificationAggregate notification) {
        return String.format(
            "notif:%s:%s",
            notification.getChannel().name(),
            notification.getRecipient().value()
        );
    }
    
    private boolean isRetryableError(String error) {
        if (error == null) return false;
        
        String lowerError = error.toLowerCase();
        return lowerError.contains("timeout") ||
               lowerError.contains("connection") ||
               lowerError.contains("temporary") ||
               lowerError.contains("rate limit") ||
               lowerError.contains("service unavailable") ||
               lowerError.contains("500") ||
               lowerError.contains("502") ||
               lowerError.contains("503") ||
               lowerError.contains("504");
    }
    
    // Result records
    
    public record RateLimitCheckResult(
        boolean allowed,
        int remainingRequests,
        long resetTimeSeconds,
        String reason
    ) {}
    
    public record ValidationResult(
        boolean valid,
        List<String> errors
    ) {
        public boolean isValid() {
            return valid;
        }
        
        public String getErrorMessage() {
            return String.join("; ", errors);
        }
    }
    
    // Exceptions
    
    public static class TemplateNotFoundException extends RuntimeException {
        public TemplateNotFoundException(String message) {
            super(message);
        }
    }
}
