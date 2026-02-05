package com.sample.notif.infrastructure.config.autoconfig;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;

/**
 * Auto-configuration for REST API controllers.
 * Uses @ConditionalOnProperty to conditionally enable REST API based on configuration.
 */
@Configuration
@ConditionalOnProperty(
    prefix = "notification.feature.rest-api",
    name = "enabled",
    havingValue = "true",
    matchIfMissing = true
)
@ComponentScan(
    basePackages = "com.sample.notif.infrastructure.adapter.inbound.rest",
    includeFilters = @ComponentScan.Filter(
        type = FilterType.ANNOTATION,
        classes = org.springframework.web.bind.annotation.RestController.class
    )
)
public class RestApiAutoConfiguration {
    
    private static final Logger log = LoggerFactory.getLogger(RestApiAutoConfiguration.class);
    
    public RestApiAutoConfiguration() {
        log.info("REST API feature enabled - Controllers are active");
    }
}
