package com.sample.notif.domain.port.outbound;

/**
 * Port for email sending operations.
 * Abstracts email infrastructure (JavaMailSender, AWS SES SDK, SendGrid, etc.)
 * Following Hexagonal Architecture - domain defines the port, infrastructure provides adapters.
 */
public interface EmailPort {
    
    /**
     * Send a simple text email.
     * @param to Recipient email address
     * @param subject Email subject
     * @param body Email body (plain text)
     */
    void sendSimple(String to, String subject, String body);
    
    /**
     * Send an HTML email.
     * @param to Recipient email address
     * @param subject Email subject
     * @param htmlBody Email body (HTML)
     */
    void sendHtml(String to, String subject, String htmlBody);
    
    /**
     * Send an HTML email with CC.
     * @param to Recipient email address
     * @param cc CC recipients
     * @param subject Email subject
     * @param htmlBody Email body (HTML)
     */
    void sendHtml(String to, String[] cc, String subject, String htmlBody);
    
    /**
     * Send an email with attachment.
     * @param to Recipient email address
     * @param subject Email subject
     * @param htmlBody Email body (HTML)
     * @param attachmentName Attachment filename
     * @param attachmentData Attachment content
     * @param contentType MIME type of attachment
     */
    void sendWithAttachment(String to, String subject, String htmlBody, 
                           String attachmentName, byte[] attachmentData, String contentType);
    
    /**
     * Check if the email service is available.
     * @return true if available
     */
    boolean isAvailable();
    
    /**
     * Get the provider name.
     * @return Provider name (e.g., "SMTP", "AWS SES", "SendGrid")
     */
    String getProviderName();
}
