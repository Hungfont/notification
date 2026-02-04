package com.sample.notif.domain.aggregate.notification;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public record NotificationContent(
        String subject,
        String body,
        String templateCode,
        Map<String, String> templateParams
) {

    public NotificationContent {
        templateParams = templateParams != null 
                ? Collections.unmodifiableMap(new HashMap<>(templateParams)) 
                : Collections.emptyMap();
    }

    public static NotificationContent withBody(String body) {
        return new NotificationContent(null, body, null, null);
    }

    public static NotificationContent withSubjectAndBody(String subject, String body) {
        return new NotificationContent(subject, body, null, null);
    }

    public static NotificationContent withTemplate(String templateCode, Map<String, String> params) {
        return new NotificationContent(null, null, templateCode, params);
    }

    public static NotificationContent withSubjectAndTemplate(String subject, String templateCode, Map<String, String> params) {
        return new NotificationContent(subject, null, templateCode, params);
    }

    public boolean hasTemplate() {
        return templateCode != null && !templateCode.isBlank();
    }

    public boolean hasBody() {
        return body != null && !body.isBlank();
    }

    public NotificationContent withRenderedBody(String renderedBody) {
        return new NotificationContent(this.subject, renderedBody, this.templateCode, this.templateParams);
    }

    public NotificationContent withRenderedSubject(String renderedSubject) {
        return new NotificationContent(renderedSubject, this.body, this.templateCode, this.templateParams);
    }
}
