package com.sample.notif.infrastructure.adapter.outbound.messaging;

import com.sample.notif.domain.aggregate.notification.NotificationAggregate;
import com.sample.notif.domain.port.outbound.NotificationSenderPort;
import com.sample.notif.domain.shared.enums.NotificationChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import jakarta.mail.internet.MimeMessage;

/**
 * Email sender adapter using Spring Mail.
 * Implements NotificationSenderPort for email channel.
 */
@Component
public class EmailSenderAdapter implements NotificationSenderPort {
    
    private static final Logger log = LoggerFactory.getLogger(EmailSenderAdapter.class);
    
    private final JavaMailSender mailSender;
    private final String fromAddress;
    private final String fromName;
    
    public EmailSenderAdapter(
            JavaMailSender mailSender,
            @Value("${notification.email.from.address:noreply@example.com}") String fromAddress,
            @Value("${notification.email.from.name:Notification Service}") String fromName
    ) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
        this.fromName = fromName;
    }
    
    @Override
    public SendResult send(NotificationAggregate notification) {
        long startTime = System.currentTimeMillis();
        
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            
            helper.setFrom(fromAddress, fromName);
            helper.setTo(notification.getRecipientAddress());
            helper.setSubject(notification.getContent().subject());
            
            // Detect if content is HTML
            String body = notification.getContent().body();
            boolean isHtml = body.contains("<html") || body.contains("<body") || 
                            body.contains("<div") || body.contains("<p>");
            helper.setText(body, isHtml);
            
            mailSender.send(message);
            
            long processingTime = System.currentTimeMillis() - startTime;
            String messageId = message.getMessageID();
            
            log.info("Email sent successfully to {} in {}ms", 
                notification.getRecipientAddress(), processingTime);
            
            return SendResult.success(messageId, processingTime);
            
        } catch (Exception e) {
            long processingTime = System.currentTimeMillis() - startTime;
            log.error("Failed to send email to {}: {}", 
                notification.getRecipientAddress(), e.getMessage());
            
            return SendResult.failure(
                categorizeError(e),
                e.getMessage(),
                processingTime
            );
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
        try {
            // Simple health check - verify mail sender is configured
            return mailSender != null;
        } catch (Exception e) {
            log.warn("Email sender health check failed", e);
            return false;
        }
    }
    
    private String categorizeError(Exception e) {
        String message = e.getMessage() != null ? e.getMessage().toLowerCase() : "";
        
        if (message.contains("timeout") || message.contains("timed out")) {
            return "TIMEOUT";
        }
        if (message.contains("connection") || message.contains("connect")) {
            return "CONNECTION_ERROR";
        }
        if (message.contains("authentication") || message.contains("auth")) {
            return "AUTH_ERROR";
        }
        if (message.contains("invalid") || message.contains("recipient")) {
            return "INVALID_RECIPIENT";
        }
        
        return "SEND_ERROR";
    }
}

