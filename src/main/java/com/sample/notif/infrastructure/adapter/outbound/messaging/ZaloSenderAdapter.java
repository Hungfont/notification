package com.sample.notif.infrastructure.adapter.outbound.messaging;

import com.sample.notif.domain.aggregate.notification.NotificationAggregate;
import com.sample.notif.domain.port.outbound.NotificationSenderPort;
import com.sample.notif.domain.shared.enums.NotificationChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

/**
 * Zalo notification sender adapter.
 * Implements NotificationSenderPort for ZALO channel using Zalo OA API.
 */
@Component
public class ZaloSenderAdapter implements NotificationSenderPort {
    
    private static final Logger log = LoggerFactory.getLogger(ZaloSenderAdapter.class);
    private static final String ZALO_API_URL = "https://openapi.zalo.me/v2.0/oa/message";
    
    private final RestTemplate restTemplate;
    private final String accessToken;
    private final boolean initialized;
    
    public ZaloSenderAdapter(
            @Value("${notification.zalo.access-token:}") String accessToken
    ) {
        this.restTemplate = new RestTemplate();
        this.accessToken = accessToken;
        this.initialized = accessToken != null && !accessToken.isBlank();
        
        if (initialized) {
            log.info("Zalo sender initialized successfully");
        } else {
            log.warn("Zalo access token not configured, Zalo notifications disabled");
        }
    }
    
    @Override
    public SendResult send(NotificationAggregate notification) {
        if (!initialized) {
            return SendResult.failure("NOT_CONFIGURED", "Zalo sender not configured", 0);
        }
        
        long startTime = System.currentTimeMillis();
        
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("access_token", accessToken);
            
            Map<String, Object> recipient = new HashMap<>();
            recipient.put("user_id", notification.getRecipientAddress()); // Zalo user ID
            
            Map<String, Object> message = new HashMap<>();
            message.put("text", notification.getContent().body());
            
            Map<String, Object> payload = new HashMap<>();
            payload.put("recipient", recipient);
            payload.put("message", message);
            
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(payload, headers);
            
            ResponseEntity<Map> response = restTemplate.exchange(
                ZALO_API_URL,
                HttpMethod.POST,
                request,
                Map.class
            );
            
            long processingTime = System.currentTimeMillis() - startTime;
            
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Object errorCode = response.getBody().get("error");
                if (errorCode != null && !errorCode.equals(0)) {
                    String errorMsg = (String) response.getBody().get("message");
                    return SendResult.failure(String.valueOf(errorCode), errorMsg, processingTime);
                }
                
                String messageId = String.valueOf(response.getBody().get("message_id"));
                log.info("Zalo message sent successfully to {} with ID: {} in {}ms",
                    notification.getRecipientAddress(), messageId, processingTime);
                
                return SendResult.success(messageId, processingTime);
            }
            
            return SendResult.failure(
                String.valueOf(response.getStatusCode().value()),
                "Unexpected response from Zalo API",
                processingTime
            );
            
        } catch (Exception e) {
            long processingTime = System.currentTimeMillis() - startTime;
            log.error("Failed to send Zalo message to {}: {}", 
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
        return channel == NotificationChannel.ZALO;
    }
    
    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.ZALO;
    }
    
    @Override
    public boolean isAvailable() {
        return initialized;
    }
    
    private String categorizeError(Exception e) {
        String message = e.getMessage() != null ? e.getMessage().toLowerCase() : "";
        
        if (message.contains("timeout")) {
            return "TIMEOUT";
        }
        if (message.contains("connection")) {
            return "CONNECTION_ERROR";
        }
        if (message.contains("unauthorized") || message.contains("401")) {
            return "AUTH_ERROR";
        }
        if (message.contains("rate") || message.contains("429")) {
            return "RATE_LIMITED";
        }
        
        return "SEND_ERROR";
    }
}

