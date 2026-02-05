package com.sample.notif.infrastructure.config.autoconfig;

import com.sample.notif.infrastructure.adapter.outbound.messaging.*;
import com.sample.notif.infrastructure.config.properties.NotificationSenderProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.client.RestTemplate;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.ses.SesClient;

/**
 * Auto-configuration for notification senders.
 * Uses @ConditionalOnProperty to conditionally enable senders based on configuration.
 */
@Configuration
@EnableConfigurationProperties(NotificationSenderProperties.class)
public class SenderAutoConfiguration {
    
    private static final Logger log = LoggerFactory.getLogger(SenderAutoConfiguration.class);
    
    /**
     * SMTP Email sender - enabled when notification.sender.smtp.enabled=true
     */
    @Bean
    @ConditionalOnProperty(
        prefix = "notification.sender.smtp",
        name = "enabled",
        havingValue = "true"
    )
    public EmailSenderAdapter emailSenderAdapter(
            JavaMailSender mailSender,
            NotificationSenderProperties properties
    ) {
        log.info("Configuring SMTP Email sender with from address: {}", 
            properties.smtp().from());
        return new EmailSenderAdapter(
            mailSender,
            properties.smtp().from(),
            properties.smtp().fromName()
        );
    }
    
    /**
     * AWS SES sender - enabled when notification.sender.aws-ses.enabled=true
     */
    @Bean
    @ConditionalOnProperty(
        prefix = "notification.sender.aws-ses",
        name = "enabled",
        havingValue = "true"
    )
    public AwsSesSenderAdapter awsSesSenderAdapter(NotificationSenderProperties properties) {
        var sesProps = properties.awsSes();
        log.info("Configuring AWS SES sender for region: {}", sesProps.region());
        
        SesClient sesClient = SesClient.builder()
            .region(Region.of(sesProps.region()))
            .credentialsProvider(StaticCredentialsProvider.create(
                AwsBasicCredentials.create(sesProps.accessKey(), sesProps.secretKey())
            ))
            .build();
        
        return new AwsSesSenderAdapter(
            sesClient,
            sesProps.from(),
            sesProps.configurationSet()
        );
    }
    
    /**
     * Twilio SMS sender - enabled when notification.sender.twilio.enabled=true
     */
    @Bean
    @ConditionalOnProperty(
        prefix = "notification.sender.twilio",
        name = "enabled",
        havingValue = "true"
    )
    public SmsSenderAdapter smsSenderAdapter(NotificationSenderProperties properties) {
        var twilioProps = properties.twilio();
        log.info("Configuring Twilio SMS sender");
        return new SmsSenderAdapter(
            twilioProps.accountSid(),
            twilioProps.authToken(),
            twilioProps.fromNumber()
        );
    }
    
    /**
     * Zalo sender - enabled when notification.sender.zalo.enabled=true
     */
    @Bean
    @ConditionalOnProperty(
        prefix = "notification.sender.zalo",
        name = "enabled",
        havingValue = "true"
    )
    public ZaloSenderAdapter zaloSenderAdapter(NotificationSenderProperties properties) {
        var zaloProps = properties.zalo();
        log.info("Configuring Zalo sender");
        return new ZaloSenderAdapter(zaloProps.accessToken());
    }
    
    /**
     * Firebase Push sender - enabled when notification.sender.firebase.enabled=true
     */
    @Bean
    @ConditionalOnProperty(
        prefix = "notification.sender.firebase",
        name = "enabled",
        havingValue = "true"
    )
    public PushSenderAdapter pushSenderAdapter(NotificationSenderProperties properties) {
        var firebaseProps = properties.firebase();
        log.info("Configuring Firebase Push sender with credentials: {}", 
            firebaseProps.credentialsPath());
        return new PushSenderAdapter();
    }

    /**
     * RestTemplate bean for HTTP-based senders.
     */
    @Bean
    @ConditionalOnProperty(
        prefix = "notification.sender.zalo", 
        name = "enabled", 
        havingValue = "true"
    )
    public RestTemplate senderRestTemplate() {
        return new RestTemplate();
    }
}
