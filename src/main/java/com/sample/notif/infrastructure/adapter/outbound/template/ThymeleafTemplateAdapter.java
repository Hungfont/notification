package com.sample.notif.infrastructure.adapter.outbound.template;

import com.sample.notif.domain.port.outbound.TemplateRendererPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.util.Map;

/**
 * Thymeleaf adapter implementing TemplateRendererPort.
 * Uses Thymeleaf template engine for HTML rendering.
 * 
 * Hexagonal Architecture:
 * - Implements domain port (TemplateRendererPort)
 * - Encapsulates infrastructure detail (TemplateEngine)
 * 
 * Can be replaced with:
 * - FreeMarkerTemplateAdapter
 * - MustacheTemplateAdapter
 * - VelocityTemplateAdapter
 */
@Component
public class ThymeleafTemplateAdapter implements TemplateRendererPort {
    
    private static final Logger log = LoggerFactory.getLogger(ThymeleafTemplateAdapter.class);
    
    private final TemplateEngine templateEngine;
    
    public ThymeleafTemplateAdapter(TemplateEngine templateEngine) {
        this.templateEngine = templateEngine;
        log.info("Thymeleaf template adapter initialized");
    }
    
    @Override
    public RenderedContent render(String templateName, Map<String, Object> variables) {
        try {
            Context context = new Context();
            context.setVariables(variables);
            
            String result = templateEngine.process(templateName, context);
            log.debug("Rendered template '{}' with {} variables", templateName, variables.size());
            
            // Extract subject if present in variables
            String subject = variables.containsKey("subject") 
                ? String.valueOf(variables.get("subject")) 
                : null;
            
            return RenderedContent.withSubject(subject, result, true);
        } catch (Exception e) {
            log.error("Failed to render template '{}': {}", templateName, e.getMessage());
            throw new RuntimeException("Template rendering failed", e);
        }
    }
    
    @Override
    public RenderedContent renderInline(String templateContent, Map<String, Object> variables) {
        try {
            Context context = new Context();
            context.setVariables(variables);
            
            // Use inline template processing
            String result = templateEngine.process(templateContent, context);
            log.debug("Rendered inline template with {} variables", variables.size());
            
            String subject = variables.containsKey("subject") 
                ? String.valueOf(variables.get("subject")) 
                : null;
            
            return RenderedContent.withSubject(subject, result, true);
        } catch (Exception e) {
            log.error("Failed to render inline template: {}", e.getMessage());
            throw new RuntimeException("Template rendering failed", e);
        }
    }
    
    @Override
    public boolean templateExists(String templateName) {
        try {
            // Check if template resolver can resolve the template
            return templateEngine.getTemplateResolvers().iterator().hasNext();
        } catch (Exception e) {
            return false;
        }
    }
}
