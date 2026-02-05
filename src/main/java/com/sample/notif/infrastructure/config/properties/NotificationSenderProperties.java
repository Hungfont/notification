package com.sample.notif.infrastructure.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for notification senders.
 * Uses @ConfigurationProperties for type-safe configuration binding.
 * Default values are defined in application.properties file.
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
        boolean enabled,
        String from,
        String fromName
    ) {}
    
    /**
     * AWS SES sender configuration.
     */
    public record AwsSesProperties(
        boolean enabled,
        String accessKey,
        String secretKey,
        String region,
        String from,
        String configurationSet
    ) {}
    
    /**
     * Twilio SMS sender configuration.
     */
    public record TwilioProperties(
        boolean enabled,
        String accountSid,
        String authToken,
        String fromNumber
    ) {}
    
    /**
     * Firebase Push sender configuration.
     */
    public record FirebaseProperties(
        boolean enabled,
        String credentialsPath
    ) {}
    
    /**
     * Zalo sender configuration.
     */
    public record ZaloProperties(
        boolean enabled,
        String accessToken,
        String oaId
    ) {}
}
