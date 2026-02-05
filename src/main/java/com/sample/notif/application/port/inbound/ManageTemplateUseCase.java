package com.sample.notif.application.port.inbound;

import com.sample.notif.domain.shared.enums.NotificationChannel;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Primary/Driving Port for managing notification templates.
 */
public interface ManageTemplateUseCase {
    
    /**
     * Create a new template.
     * @param command The create command
     * @return The result of the operation
     */
    TemplateResult create(CreateTemplateCommand command);
    
    /**
     * Update an existing template.
     * @param command The update command
     * @return The result of the operation
     */
    TemplateResult update(UpdateTemplateCommand command);
    
    /**
     * Delete a template.
     * @param templateId The template ID
     * @return The result of the operation
     */
    DeleteResult delete(String templateId);
    
    /**
     * Get a template by ID.
     * @param templateId The template ID
     * @return The template view if found
     */
    Optional<TemplateView> findById(String templateId);
    
    /**
     * Get all active templates.
     * @return List of template views
     */
    List<TemplateView> findAllActive();
    
    /**
     * Preview a template with sample data.
     * @param templateId The template ID
     * @param variables Sample variables
     * @return The preview result
     */
    PreviewResult preview(String templateId, Map<String, Object> variables);
    
    // Commands
    
    record CreateTemplateCommand(
        String name,
        String description,
        NotificationChannel channel,
        String subjectTemplate,
        String bodyTemplate,
        String locale,
        String engine
    ) {
        public CreateTemplateCommand {
            if (name == null || name.isBlank()) 
                throw new IllegalArgumentException("Template name is required");
            if (channel == null) 
                throw new IllegalArgumentException("Channel is required");
            if (bodyTemplate == null || bodyTemplate.isBlank()) 
                throw new IllegalArgumentException("Body template is required");
            if (locale == null || locale.isBlank()) locale = "en";
            if (engine == null || engine.isBlank()) engine = "thymeleaf";
        }
    }
    
    record UpdateTemplateCommand(
        String templateId,
        String name,
        String description,
        String subjectTemplate,
        String bodyTemplate
    ) {
        public UpdateTemplateCommand {
            if (templateId == null || templateId.isBlank()) 
                throw new IllegalArgumentException("Template ID is required");
        }
    }
    
    // Results and Views
    
    record TemplateResult(
        boolean success,
        String templateId,
        String message
    ) {
        public static TemplateResult success(String templateId, String message) {
            return new TemplateResult(true, templateId, message);
        }
        
        public static TemplateResult failure(String message) {
            return new TemplateResult(false, null, message);
        }
    }
    
    record DeleteResult(
        boolean success,
        String message
    ) {
        public static DeleteResult deleted() {
            return new DeleteResult(true, "Template deleted");
        }
        
        public static DeleteResult failed(String message) {
            return new DeleteResult(false, message);
        }
        
        public boolean isSuccess() {
            return success;
        }
    }
    
    record TemplateView(
        String id,
        String name,
        String description,
        NotificationChannel channel,
        String subjectTemplate,
        String bodyTemplate,
        String locale,
        String engine,
        boolean active,
        int version,
        Set<String> requiredVariables
    ) {}
    
    record PreviewResult(
        boolean success,
        String renderedSubject,
        String renderedBody,
        String errorMessage
    ) {
        public static PreviewResult success(String subject, String body) {
            return new PreviewResult(true, subject, body, null);
        }
        
        public static PreviewResult failure(String error) {
            return new PreviewResult(false, null, null, error);
        }
    }
}
