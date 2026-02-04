package com.sample.notif.infrastructure.adapter.outbound.messaging;

import com.sample.notif.domain.aggregate.notification.NotificationAggregate;
import com.sample.notif.domain.port.outbound.NotificationSenderPort;
import com.sample.notif.domain.shared.enums.NotificationChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.services.ses.SesClient;
import software.amazon.awssdk.services.ses.model.*;

/**
 * AWS SES email sender adapter.
 * Alternative to SMTP-based EmailSenderAdapter for AWS environments.
 * Implements Strategy pattern - same interface, different implementation.
 */
public class AwsSesSenderAdapter implements NotificationSenderPort {
    
    private static final Logger log = LoggerFactory.getLogger(AwsSesSenderAdapter.class);
    
    private final SesClient sesClient;
    private final String fromAddress;
    private final String configurationSet;
    private volatile boolean available = true;
    
    public AwsSesSenderAdapter(SesClient sesClient, String fromAddress) {
        this(sesClient, fromAddress, null);
    }
    
    public AwsSesSenderAdapter(SesClient sesClient, String fromAddress, String configurationSet) {
        this.sesClient = sesClient;
        this.fromAddress = fromAddress;
        this.configurationSet = configurationSet;
    }
    
    @Override
    public SendResult send(NotificationAggregate notification) {
        long startTime = System.currentTimeMillis();
        
        try {
            // Build email content
            Content subjectContent = Content.builder()
                .data(notification.getContent().subject())
                .charset("UTF-8")
                .build();
            
            String bodyText = notification.getContent().body();
            boolean isHtml = bodyText.contains("<html") || bodyText.contains("<body") || 
                            bodyText.contains("<div") || bodyText.contains("<p>");
            
            Body emailBody;
            if (isHtml) {
                emailBody = Body.builder()
                    .html(Content.builder().data(bodyText).charset("UTF-8").build())
                    .build();
            } else {
                emailBody = Body.builder()
                    .text(Content.builder().data(bodyText).charset("UTF-8").build())
                    .build();
            }
            
            Message message = Message.builder()
                .subject(subjectContent)
                .body(emailBody)
                .build();
            
            // Build destination
            Destination destination = Destination.builder()
                .toAddresses(notification.getRecipientAddress())
                .build();
            
            // Build send request
            SendEmailRequest.Builder requestBuilder = SendEmailRequest.builder()
                .source(fromAddress)
                .destination(destination)
                .message(message);
            
            if (configurationSet != null && !configurationSet.isBlank()) {
                requestBuilder.configurationSetName(configurationSet);
            }
            
            // Send email
            SendEmailResponse response = sesClient.sendEmail(requestBuilder.build());
            
            long processingTime = System.currentTimeMillis() - startTime;
            String messageId = response.messageId();
            
            log.info("AWS SES email sent successfully to {} in {}ms, messageId: {}", 
                notification.getRecipientAddress(), processingTime, messageId);
            
            return SendResult.success(messageId, processingTime);
            
        } catch (MessageRejectedException e) {
            long processingTime = System.currentTimeMillis() - startTime;
            log.error("AWS SES rejected email to {}: {}", 
                notification.getRecipientAddress(), e.getMessage());
            return SendResult.failure("MESSAGE_REJECTED", e.getMessage(), processingTime);
            
        } catch (MailFromDomainNotVerifiedException e) {
            long processingTime = System.currentTimeMillis() - startTime;
            log.error("AWS SES domain not verified: {}", e.getMessage());
            return SendResult.failure("DOMAIN_NOT_VERIFIED", e.getMessage(), processingTime);
            
        } catch (SesException e) {
            long processingTime = System.currentTimeMillis() - startTime;
            log.error("AWS SES error sending to {}: {}", 
                notification.getRecipientAddress(), e.getMessage());
            
            String errorCode = categorizeAwsError(e);
            return SendResult.failure(errorCode, e.getMessage(), processingTime);
            
        } catch (Exception e) {
            long processingTime = System.currentTimeMillis() - startTime;
            log.error("Unexpected error sending AWS SES email: {}", e.getMessage(), e);
            return SendResult.failure("SEND_ERROR", e.getMessage(), processingTime);
        }
    }
    
    @Override
    public boolean supports(NotificationChannel channel) {
        return channel == NotificationChannel.EMAIL;
    }
    
    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.EMAIL;
    }
    
    @Override
    public boolean isAvailable() {
        if (!available) {
            return false;
        }
        
        try {
            // Simple health check - verify account is accessible
            sesClient.getSendQuota();
            return true;
        } catch (Exception e) {
            log.warn("AWS SES health check failed: {}", e.getMessage());
            return false;
        }
    }
    
    /**
     * Set availability status (for circuit breaker integration).
     */
    public void setAvailable(boolean available) {
        this.available = available;
    }
    
    /**
     * Get send quota information.
     */
    public SendQuotaInfo getSendQuota() {
        try {
            GetSendQuotaResponse quota = sesClient.getSendQuota();
            return new SendQuotaInfo(
                quota.max24HourSend(),
                quota.sentLast24Hours(),
                quota.maxSendRate()
            );
        } catch (Exception e) {
            log.warn("Failed to get AWS SES send quota: {}", e.getMessage());
            return null;
        }
    }
    
    private String categorizeAwsError(SesException e) {
        String errorCode = e.awsErrorDetails() != null ? 
            e.awsErrorDetails().errorCode() : "UNKNOWN";
        
        return switch (errorCode) {
            case "Throttling" -> "THROTTLED";
            case "LimitExceeded" -> "LIMIT_EXCEEDED";
            case "InvalidParameterValue" -> "INVALID_PARAMETER";
            case "ConfigurationSetDoesNotExist" -> "CONFIG_ERROR";
            default -> "AWS_SES_ERROR";
        };
    }
    
    /**
     * AWS SES send quota information.
     */
    public record SendQuotaInfo(
        double max24HourSend,
        double sentLast24Hours,
        double maxSendRate
    ) {
        public double remainingQuota() {
            return max24HourSend - sentLast24Hours;
        }
        
        public double usagePercentage() {
            return (sentLast24Hours / max24HourSend) * 100;
        }
    }
}

