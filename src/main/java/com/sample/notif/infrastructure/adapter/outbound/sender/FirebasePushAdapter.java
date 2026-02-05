package com.sample.notif.infrastructure.adapter.outbound.sender;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.Notification;
import com.sample.notif.domain.port.outbound.PushPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

/**
 * Firebase FCM adapter implementing PushPort.
 * Uses Firebase Admin SDK for push notification delivery.
 * 
 * Hexagonal Architecture:
 * - Implements domain port (PushPort)
 * - Encapsulates infrastructure detail (Firebase SDK)
 */
public class FirebasePushAdapter implements PushPort {
    
    private static final Logger log = LoggerFactory.getLogger(FirebasePushAdapter.class);
    
    private final FirebaseMessaging firebaseMessaging;
    
    public FirebasePushAdapter(FirebaseMessaging firebaseMessaging) {
        this.firebaseMessaging = firebaseMessaging;
        log.info("Firebase Push adapter initialized");
    }
    
    @Override
    public String send(String deviceToken, String title, String body) {
        return send(deviceToken, title, body, null);
    }
    
    @Override
    public String send(String deviceToken, String title, String body, Map<String, String> data) {
        try {
            Message.Builder messageBuilder = Message.builder()
                .setToken(deviceToken)
                .setNotification(Notification.builder()
                    .setTitle(title)
                    .setBody(body)
                    .build());
            
            if (data != null && !data.isEmpty()) {
                messageBuilder.putAllData(data);
            }
            
            String messageId = firebaseMessaging.send(messageBuilder.build());
            log.debug("Sent push notification to {}, messageId: {}", deviceToken, messageId);
            return messageId;
        } catch (Exception e) {
            log.error("Failed to send push notification: {}", e.getMessage());
            throw new RuntimeException("Failed to send push notification", e);
        }
    }
    
    @Override
    public String sendToTopic(String topic, String title, String body) {
        try {
            Message message = Message.builder()
                .setTopic(topic)
                .setNotification(Notification.builder()
                    .setTitle(title)
                    .setBody(body)
                    .build())
                .build();
            
            String messageId = firebaseMessaging.send(message);
            log.debug("Sent push notification to topic {}, messageId: {}", topic, messageId);
            return messageId;
        } catch (Exception e) {
            log.error("Failed to send push to topic {}: {}", topic, e.getMessage());
            throw new RuntimeException("Failed to send push notification", e);
        }
    }
    
    @Override
    public boolean isAvailable() {
        return firebaseMessaging != null;
    }
    
    @Override
    public String getProviderName() {
        return "Firebase";
    }
}
