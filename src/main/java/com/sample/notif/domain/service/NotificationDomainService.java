package com.sample.notif.domain.service;

import com.sample.notif.domain.aggregate.notification.NotificationAggregate;
import com.sample.notif.domain.aggregate.notification.NotificationContent;
import com.sample.notif.domain.aggregate.notification.RecipientId;
import com.sample.notif.domain.port.outbound.RateLimiterPort;
import com.sample.notif.domain.port.outbound.TemplateRendererPort;
import com.sample.notif.domain.shared.enums.NotificationChannel;
import com.sample.notif.domain.shared.enums.NotificationPriority;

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
    
    public NotificationDomainService(
            RateLimiterPort rateLimiter,
            TemplateRendererPort templateRenderer
    ) {
        this.rateLimiter = Objects.requireNonNull(rateLimiter);
        this.templateRenderer = Objects.requireNonNull(templateRenderer);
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
            templateName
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
     */
    public ValidationResult validateForChannel(
            NotificationContent content,
            NotificationChannel channel
    ) {
        List<String> errors = new java.util.ArrayList<>();
        
        switch (channel) {
            case EMAIL -> {
                if (content.subject() == null || content.subject().isBlank()) {
                    errors.add("Email requires a subject");
                }
                if (content.subject() != null && content.subject().length() > 200) {
                    errors.add("Email subject exceeds 200 characters");
                }
            }
            case SMS -> {
                if (content.body().length() > 1600) {
                    errors.add("SMS body exceeds 1600 characters (10 segments)");
                }
            }
            case PUSH -> {
                if (content.body().length() > 4096) {
                    errors.add("Push notification body exceeds 4096 characters");
                }
            }
            case ZALO -> {
                if (content.body().length() > 2000) {
                    errors.add("Zalo message body exceeds 2000 characters");
                }
            }
        }
        
        return new ValidationResult(errors.isEmpty(), errors);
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
