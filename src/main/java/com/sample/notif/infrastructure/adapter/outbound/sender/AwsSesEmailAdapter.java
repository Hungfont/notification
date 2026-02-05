package com.sample.notif.infrastructure.adapter.outbound.sender;

import com.sample.notif.domain.port.outbound.EmailPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.services.ses.SesClient;
import software.amazon.awssdk.services.ses.model.*;

/**
 * AWS SES adapter implementing EmailPort.
 * Uses AWS SDK for email delivery via Amazon SES.
 * 
 * Hexagonal Architecture:
 * - Implements domain port (EmailPort)
 * - Encapsulates infrastructure detail (SesClient)
 */
public class AwsSesEmailAdapter implements EmailPort {
    
    private static final Logger log = LoggerFactory.getLogger(AwsSesEmailAdapter.class);
    
    private final SesClient sesClient;
    private final String fromAddress;
    private final String configurationSet;
    
    public AwsSesEmailAdapter(SesClient sesClient, String fromAddress, String configurationSet) {
        this.sesClient = sesClient;
        this.fromAddress = fromAddress;
        this.configurationSet = configurationSet;
        log.info("AWS SES Email adapter initialized with from: {}", fromAddress);
    }
    
    @Override
    public void sendSimple(String to, String subject, String body) {
        try {
            SendEmailRequest.Builder requestBuilder = SendEmailRequest.builder()
                .source(fromAddress)
                .destination(Destination.builder().toAddresses(to).build())
                .message(Message.builder()
                    .subject(Content.builder().data(subject).charset("UTF-8").build())
                    .body(Body.builder()
                        .text(Content.builder().data(body).charset("UTF-8").build())
                        .build())
                    .build());
            
            if (configurationSet != null && !configurationSet.isBlank()) {
                requestBuilder.configurationSetName(configurationSet);
            }
            
            SendEmailResponse response = sesClient.sendEmail(requestBuilder.build());
            log.debug("Sent simple email via SES to {}, messageId: {}", to, response.messageId());
        } catch (Exception e) {
            log.error("Failed to send simple email via SES to {}: {}", to, e.getMessage());
            throw new RuntimeException("Failed to send email via SES", e);
        }
    }
    
    @Override
    public void sendHtml(String to, String subject, String htmlBody) {
        sendHtml(to, null, subject, htmlBody);
    }
    
    @Override
    public void sendHtml(String to, String[] cc, String subject, String htmlBody) {
        try {
            Destination.Builder destBuilder = Destination.builder().toAddresses(to);
            if (cc != null && cc.length > 0) {
                destBuilder.ccAddresses(cc);
            }
            
            SendEmailRequest.Builder requestBuilder = SendEmailRequest.builder()
                .source(fromAddress)
                .destination(destBuilder.build())
                .message(Message.builder()
                    .subject(Content.builder().data(subject).charset("UTF-8").build())
                    .body(Body.builder()
                        .html(Content.builder().data(htmlBody).charset("UTF-8").build())
                        .build())
                    .build());
            
            if (configurationSet != null && !configurationSet.isBlank()) {
                requestBuilder.configurationSetName(configurationSet);
            }
            
            SendEmailResponse response = sesClient.sendEmail(requestBuilder.build());
            log.debug("Sent HTML email via SES to {}, messageId: {}", to, response.messageId());
        } catch (Exception e) {
            log.error("Failed to send HTML email via SES to {}: {}", to, e.getMessage());
            throw new RuntimeException("Failed to send email via SES", e);
        }
    }
    
    @Override
    public void sendWithAttachment(String to, String subject, String htmlBody,
                                   String attachmentName, byte[] attachmentData, String contentType) {
        // SES requires raw email for attachments - simplified implementation
        log.warn("AWS SES attachment support requires raw email API - using simple HTML instead");
        sendHtml(to, subject, htmlBody);
    }
    
    @Override
    public boolean isAvailable() {
        try {
            sesClient.getSendQuota();
            return true;
        } catch (Exception e) {
            log.debug("AWS SES not available: {}", e.getMessage());
            return false;
        }
    }
    
    @Override
    public String getProviderName() {
        return "AWS SES";
    }
}
