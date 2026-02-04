package com.sample.notif.infrastructure.adapter.outbound.messaging;

import com.sample.notif.domain.aggregate.notification.NotificationAggregate;
import com.sample.notif.domain.port.outbound.NotificationSenderPort;
import com.sample.notif.domain.shared.enums.NotificationChannel;
import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

/**
 * SMS sender adapter using Twilio.
 * Implements NotificationSenderPort for SMS channel.
 */
@Component
public class SmsSenderAdapter implements NotificationSenderPort {
    
    private static final Logger log = LoggerFactory.getLogger(SmsSenderAdapter.class);
    
    private final String accountSid;
    private final String authToken;
    private final String fromNumber;
    private boolean initialized = false;
    
    public SmsSenderAdapter(
            @Value("${notification.sms.twilio.account-sid:}") String accountSid,
            @Value("${notification.sms.twilio.auth-token:}") String authToken,
            @Value("${notification.sms.twilio.from-number:}") String fromNumber
    ) {
        this.accountSid = accountSid;
        this.authToken = authToken;
        this.fromNumber = fromNumber;
    }
    
    @PostConstruct
    public void init() {
        if (accountSid != null && !accountSid.isBlank() &&
            authToken != null && !authToken.isBlank()) {
            try {
                Twilio.init(accountSid, authToken);
                initialized = true;
                log.info("Twilio SMS sender initialized successfully");
            } catch (Exception e) {
                log.warn("Failed to initialize Twilio: {}", e.getMessage());
            }
        } else {
            log.warn("Twilio credentials not configured, SMS sending disabled");
        }
    }
    
    @Override
    public SendResult send(NotificationAggregate notification) {
        if (!initialized) {
            return SendResult.failure("NOT_CONFIGURED", "SMS sender not configured", 0);
        }
        
        long startTime = System.currentTimeMillis();
        
        try {
            Message message = Message.creator(
                new PhoneNumber(notification.getRecipientAddress()),
                new PhoneNumber(fromNumber),
                notification.getContent().body()
            ).create();
            
            long processingTime = System.currentTimeMillis() - startTime;
            
            log.info("SMS sent successfully to {} with SID: {} in {}ms",
                notification.getRecipientAddress(), message.getSid(), processingTime);
            
            return SendResult.success(message.getSid(), processingTime);
            
        } catch (Exception e) {
            long processingTime = System.currentTimeMillis() - startTime;
            log.error("Failed to send SMS to {}: {}", 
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
        return channel == NotificationChannel.SMS;
    }
    
    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.SMS;
    }
    
    @Override
    public boolean isAvailable() {
        return initialized;
    }
    
    private String categorizeError(Exception e) {
        String message = e.getMessage() != null ? e.getMessage().toLowerCase() : "";
        
        if (message.contains("rate limit") || message.contains("too many")) {
            return "RATE_LIMITED";
        }
        if (message.contains("invalid") && message.contains("number")) {
            return "INVALID_RECIPIENT";
        }
        if (message.contains("authentication") || message.contains("credentials")) {
            return "AUTH_ERROR";
        }
        if (message.contains("timeout")) {
            return "TIMEOUT";
        }
        
        return "SEND_ERROR";
    }
}

