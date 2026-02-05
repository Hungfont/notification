package com.sample.notif.infrastructure.adapter.outbound.sender;

import com.sample.notif.domain.port.outbound.EmailPort;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;

/**
 * SMTP adapter implementing EmailPort.
 * Uses Spring's JavaMailSender for email delivery.
 * 
 * Hexagonal Architecture:
 * - Implements domain port (EmailPort)
 * - Encapsulates infrastructure detail (JavaMailSender)
 */
public class SmtpEmailAdapter implements EmailPort {
    
    private static final Logger log = LoggerFactory.getLogger(SmtpEmailAdapter.class);
    
    private final JavaMailSender mailSender;
    private final String fromAddress;
    private final String fromName;
    
    public SmtpEmailAdapter(JavaMailSender mailSender, String fromAddress, String fromName) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
        this.fromName = fromName;
        log.info("SMTP Email adapter initialized with from: {} <{}>", fromName, fromAddress);
    }
    
    @Override
    public void sendSimple(String to, String subject, String body) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(formatFrom());
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            
            mailSender.send(message);
            log.debug("Sent simple email to {}", to);
        } catch (Exception e) {
            log.error("Failed to send simple email to {}: {}", to, e.getMessage());
            throw new RuntimeException("Failed to send email", e);
        }
    }
    
    @Override
    public void sendHtml(String to, String subject, String htmlBody) {
        sendHtml(to, null, subject, htmlBody);
    }
    
    @Override
    public void sendHtml(String to, String[] cc, String subject, String htmlBody) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            
            helper.setFrom(fromAddress, fromName);
            helper.setTo(to);
            if (cc != null && cc.length > 0) {
                helper.setCc(cc);
            }
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            
            mailSender.send(mimeMessage);
            log.debug("Sent HTML email to {}", to);
        } catch (Exception e) {
            log.error("Failed to send HTML email to {}: {}", to, e.getMessage());
            throw new RuntimeException("Failed to send email", e);
        }
    }
    
    @Override
    public void sendWithAttachment(String to, String subject, String htmlBody,
                                   String attachmentName, byte[] attachmentData, String contentType) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            
            helper.setFrom(fromAddress, fromName);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            helper.addAttachment(attachmentName, new ByteArrayResource(attachmentData), contentType);
            
            mailSender.send(mimeMessage);
            log.debug("Sent email with attachment to {}", to);
        } catch (Exception e) {
            log.error("Failed to send email with attachment to {}: {}", to, e.getMessage());
            throw new RuntimeException("Failed to send email", e);
        }
    }
    
    @Override
    public boolean isAvailable() {
        try {
            // Try to create a connection
            mailSender.createMimeMessage();
            return true;
        } catch (Exception e) {
            log.debug("SMTP not available: {}", e.getMessage());
            return false;
        }
    }
    
    @Override
    public String getProviderName() {
        return "SMTP";
    }
    
    private String formatFrom() {
        if (fromName != null && !fromName.isBlank()) {
            return String.format("%s <%s>", fromName, fromAddress);
        }
        return fromAddress;
    }
}
