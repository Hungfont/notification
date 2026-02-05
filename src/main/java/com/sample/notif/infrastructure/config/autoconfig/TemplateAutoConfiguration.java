package com.sample.notif.infrastructure.config.autoconfig;

import com.sample.notif.domain.port.outbound.TemplateRendererPort;
import com.sample.notif.infrastructure.adapter.outbound.template.ThymeleafTemplateAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.thymeleaf.TemplateEngine;

/**
 * Auto-configuration for template renderer adapters.
 * 
 * Hexagonal Architecture:
 * - Creates TemplateRendererPort (domain port) implementation
 * - Uses Thymeleaf when available
 * - Can add other template engines (FreeMarker, Mustache) as alternatives
 */
@Configuration
public class TemplateAutoConfiguration {
    
    private static final Logger log = LoggerFactory.getLogger(TemplateAutoConfiguration.class);
    
    /**
     * Thymeleaf template renderer.
     * Used when TemplateEngine bean is available.
     */
    @Bean
    @ConditionalOnBean(TemplateEngine.class)
    @ConditionalOnMissingBean(TemplateRendererPort.class)
    public TemplateRendererPort thymeleafTemplateRenderer(TemplateEngine templateEngine) {
        log.info("Creating Thymeleaf template renderer");
        return new ThymeleafTemplateAdapter(templateEngine);
    }
}
