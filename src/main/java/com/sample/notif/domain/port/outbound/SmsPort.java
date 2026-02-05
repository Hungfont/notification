package com.sample.notif.domain.port.outbound;

/**
 * Port for SMS sending operations.
 * Abstracts SMS infrastructure (Twilio, Nexmo, AWS SNS, etc.)
 * Following Hexagonal Architecture - domain defines the port, infrastructure provides adapters.
 */
public interface SmsPort {
    
    /**
     * Send an SMS message.
     * @param to Recipient phone number (E.164 format)
     * @param message SMS message content
     * @return Message ID from provider
     */
    String send(String to, String message);
    
    /**
     * Send an SMS with sender ID.
     * @param to Recipient phone number
     * @param from Sender ID or phone number
     * @param message SMS message content
     * @return Message ID from provider
     */
    String send(String to, String from, String message);
    
    /**
     * Check if the SMS service is available.
     * @return true if available
     */
    boolean isAvailable();
    
    /**
     * Get the provider name.
     * @return Provider name (e.g., "Twilio", "Nexmo", "AWS SNS")
     */
    String getProviderName();
}
