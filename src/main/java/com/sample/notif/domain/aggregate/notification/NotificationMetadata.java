package com.sample.notif.domain.aggregate.notification;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Value Object for notification metadata.
 */
public record NotificationMetadata(Map<String, String> data) {

    public NotificationMetadata {
        data = data != null 
                ? Collections.unmodifiableMap(new HashMap<>(data)) 
                : Collections.emptyMap();
    }

    public NotificationMetadata(String correlationId, String source, Map<String, String> attributes) {
        this(buildMap(correlationId, source, attributes));
    }

    private static Map<String, String> buildMap(String correlationId, String source, Map<String, String> attributes) {
        Map<String, String> map = attributes != null ? new HashMap<>(attributes) : new HashMap<>();
        if (correlationId != null) map.put("correlationId", correlationId);
        if (source != null) map.put("source", source);
        return map;
    }

    public static NotificationMetadata empty() {
        return new NotificationMetadata(Collections.emptyMap());
    }

    public static NotificationMetadata of(Map<String, String> data) {
        return new NotificationMetadata(data);
    }

    public String get(String key) {
        return data.get(key);
    }

    public boolean has(String key) {
        return data.containsKey(key);
    }

    public NotificationMetadata with(String key, String value) {
        Map<String, String> newData = new HashMap<>(this.data);
        newData.put(key, value);
        return new NotificationMetadata(newData);
    }

    public Map<String, String> asMap() {
        return new HashMap<>(data);
    }
}
