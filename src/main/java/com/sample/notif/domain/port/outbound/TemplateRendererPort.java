package com.sample.notif.domain.port.outbound;

import java.util.Map;

/**
 * Port for rendering notification templates.
 * This is a secondary/driven port in hexagonal architecture.
 */
public interface TemplateRendererPort {
    
    /**
     * Render a template with the given variables.
     * @param templateName The name of the template
     * @param variables The variables to inject into the template
     * @return The rendered content
     */
    RenderedContent render(String templateName, Map<String, Object> variables);
    
    /**
     * Render raw template content with variables.
     * @param templateContent The raw template content
     * @param variables The variables to inject
     * @return The rendered content
     */
    RenderedContent renderInline(String templateContent, Map<String, Object> variables);
    
    /**
     * Check if a template exists.
     * @param templateName The template name
     * @return true if the template exists
     */
    boolean templateExists(String templateName);
    
    /**
     * Rendered template content.
     */
    record RenderedContent(
        String subject,
        String body,
        boolean isHtml
    ) {
        public static RenderedContent textOnly(String body) {
            return new RenderedContent(null, body, false);
        }
        
        public static RenderedContent withSubject(String subject, String body, boolean isHtml) {
            return new RenderedContent(subject, body, isHtml);
        }
    }
}
