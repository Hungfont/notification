package com.sample.notif.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Configuration properties for notification senders.
 * Uses @ConfigurationProperties for type-safe configuration binding.
 */
@ConfigurationProperties(prefix = "notification.sender")
public record NotificationSenderProperties(
    SmtpProperties smtp,
    AwsSesProperties awsSes,
    TwilioProperties twilio,
    FirebaseProperties firebase,
    ZaloProperties zalo
) {
    
    /**
     * SMTP Email sender configuration.
     */
    public record SmtpProperties(
        @DefaultValue("false") boolean enabled,
        @DefaultValue("noreply@example.com") String from,
        @DefaultValue("Notification Service") String fromName
    ) {}
    
    /**
     * AWS SES sender configuration.
     */
    public record AwsSesProperties(
        @DefaultValue("false") boolean enabled,
        String accessKey,
        String secretKey,
        @DefaultValue("us-east-1") String region,
        @DefaultValue("noreply@example.com") String from,
        String configurationSet
    ) {}
    
    /**
     * Twilio SMS sender configuration.
     */
    public record TwilioProperties(
        @DefaultValue("false") boolean enabled,
        String accountSid,
        String authToken,
        String fromNumber
    ) {}
    
    /**
     * Firebase Push sender configuration.
     */
    public record FirebaseProperties(
        @DefaultValue("false") boolean enabled,
        String credentialsPath
    ) {}
    
    /**
     * Zalo sender configuration.
     */
    public record ZaloProperties(
        @DefaultValue("false") boolean enabled,
        String accessToken,
        String oaId
    ) {}
}
