package com.sample.notif.infrastructure.adapter.outbound.messaging;

import com.sample.notif.domain.port.outbound.TemplateRendererPort;
import org.springframework.stereotype.Component;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.thymeleaf.exceptions.TemplateInputException;

import java.util.Map;

/**
 * Thymeleaf implementation of TemplateRendererPort.
 * Renders notification templates using the Thymeleaf template engine.
 */
@Component
public class ThymeleafTemplateRenderer implements TemplateRendererPort {
    
    private final TemplateEngine templateEngine;
    
    public ThymeleafTemplateRenderer(TemplateEngine templateEngine) {
        this.templateEngine = templateEngine;
    }
    
    @Override
    public RenderedContent render(String templateName, Map<String, Object> variables) {
        Context context = createContext(variables);
        
        try {
            String body = templateEngine.process(templateName, context);
            
            // Try to render subject if exists
            String subject = null;
            String subjectTemplateName = templateName + "_subject";
            if (templateExists(subjectTemplateName)) {
                subject = templateEngine.process(subjectTemplateName, context);
            }
            
            boolean isHtml = body.contains("<html") || body.contains("<body") || 
                            body.contains("<div") || body.contains("<p");
            
            return RenderedContent.withSubject(subject, body, isHtml);
            
        } catch (TemplateInputException e) {
            throw new TemplateRenderException("Failed to render template: " + templateName, e);
        }
    }
    
    @Override
    public RenderedContent renderInline(String templateContent, Map<String, Object> variables) {
        Context context = createContext(variables);
        
        try {
            // Process inline template string
            String rendered = templateEngine.process(
                "inline", 
                new java.util.HashSet<>(java.util.List.of(
                    new org.thymeleaf.templateresource.StringTemplateResource(templateContent)
                )),
                context
            );
            
            boolean isHtml = rendered.contains("<html") || rendered.contains("<body") || 
                            rendered.contains("<div") || rendered.contains("<p");
            
            return RenderedContent.textOnly(rendered);
            
        } catch (Exception e) {
            // Fallback to simple variable replacement
            String rendered = simpleVariableReplacement(templateContent, variables);
            return RenderedContent.textOnly(rendered);
        }
    }
    
    @Override
    public boolean templateExists(String templateName) {
        try {
            templateEngine.getConfiguration()
                .getTemplateResolver()
                .resolveTemplate(
                    templateEngine.getConfiguration(),
                    null,
                    templateName,
                    null
                );
            return true;
        } catch (Exception e) {
            return false;
        }
    }
    
    private Context createContext(Map<String, Object> variables) {
        Context context = new Context();
        if (variables != null) {
            variables.forEach(context::setVariable);
        }
        return context;
    }
    
    private String simpleVariableReplacement(String template, Map<String, Object> variables) {
        if (variables == null) {
            return template;
        }
        
        String result = template;
        for (Map.Entry<String, Object> entry : variables.entrySet()) {
            String placeholder = "${" + entry.getKey() + "}";
            String thymeleafPlaceholder = "[[${" + entry.getKey() + "}]]";
            String value = entry.getValue() != null ? entry.getValue().toString() : "";
            
            result = result.replace(placeholder, value);
            result = result.replace(thymeleafPlaceholder, value);
        }
        return result;
    }
    
    public static class TemplateRenderException extends RuntimeException {
        public TemplateRenderException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}

