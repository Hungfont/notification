package com.sample.notif.infrastructure.adapter.outbound.sender;

import com.sample.notif.domain.port.outbound.SmsPort;
import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Twilio adapter implementing SmsPort.
 * Uses Twilio SDK for SMS delivery.
 * 
 * Hexagonal Architecture:
 * - Implements domain port (SmsPort)
 * - Encapsulates infrastructure detail (Twilio SDK)
 */
public class TwilioSmsAdapter implements SmsPort {
    
    private static final Logger log = LoggerFactory.getLogger(TwilioSmsAdapter.class);
    
    private final String fromNumber;
    private final String accountSid;
    private boolean initialized = false;
    
    public TwilioSmsAdapter(String accountSid, String authToken, String fromNumber) {
        this.accountSid = accountSid;
        this.fromNumber = fromNumber;
        
        try {
            Twilio.init(accountSid, authToken);
            this.initialized = true;
            log.info("Twilio SMS adapter initialized with from: {}", fromNumber);
        } catch (Exception e) {
            log.error("Failed to initialize Twilio: {}", e.getMessage());
        }
    }
    
    @Override
    public String send(String to, String message) {
        return send(to, fromNumber, message);
    }
    
    @Override
    public String send(String to, String from, String message) {
        if (!initialized) {
            throw new IllegalStateException("Twilio not initialized");
        }
        
        try {
            Message twilioMessage = Message.creator(
                new PhoneNumber(to),
                new PhoneNumber(from),
                message
            ).create();
            
            String messageId = twilioMessage.getSid();
            log.debug("Sent SMS to {} via Twilio, messageId: {}", to, messageId);
            return messageId;
        } catch (Exception e) {
            log.error("Failed to send SMS to {} via Twilio: {}", to, e.getMessage());
            throw new RuntimeException("Failed to send SMS via Twilio", e);
        }
    }
    
    @Override
    public boolean isAvailable() {
        return initialized;
    }
    
    @Override
    public String getProviderName() {
        return "Twilio";
    }
}
