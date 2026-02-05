package com.sample.notif.domain.port.outbound;

import java.util.Map;

/**
 * Port for push notification operations.
 * Abstracts push infrastructure (Firebase FCM, Apple APNS, OneSignal, etc.)
 * Following Hexagonal Architecture - domain defines the port, infrastructure provides adapters.
 */
public interface PushPort {
    
    /**
     * Send a push notification to a single device.
     * @param deviceToken Device token/registration ID
     * @param title Notification title
     * @param body Notification body
     * @return Message ID from provider
     */
    String send(String deviceToken, String title, String body);
    
    /**
     * Send a push notification with custom data.
     * @param deviceToken Device token/registration ID
     * @param title Notification title
     * @param body Notification body
     * @param data Custom data payload
     * @return Message ID from provider
     */
    String send(String deviceToken, String title, String body, Map<String, String> data);
    
    /**
     * Send a push notification to a topic.
     * @param topic Topic name
     * @param title Notification title
     * @param body Notification body
     * @return Message ID from provider
     */
    String sendToTopic(String topic, String title, String body);
    
    /**
     * Check if the push service is available.
     * @return true if available
     */
    boolean isAvailable();
    
    /**
     * Get the provider name.
     * @return Provider name (e.g., "Firebase", "APNS", "OneSignal")
     */
    String getProviderName();
}
