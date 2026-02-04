package com.sample.notif.application.service;

import com.sample.notif.application.port.inbound.ManageTemplateUseCase;
import com.sample.notif.domain.aggregate.template.TemplateAggregate;
import com.sample.notif.domain.aggregate.template.TemplateId;
import com.sample.notif.domain.port.outbound.DomainEventPublisher;
import com.sample.notif.domain.port.outbound.TemplateRendererPort;
import com.sample.notif.domain.port.outbound.TemplateRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Application Service for template management.
 */
@Service
@Transactional
public class TemplateApplicationService implements ManageTemplateUseCase {
    
    private static final Logger log = LoggerFactory.getLogger(TemplateApplicationService.class);
    
    private final TemplateRepository templateRepository;
    private final TemplateRendererPort templateRenderer;
    private final DomainEventPublisher eventPublisher;
    
    public TemplateApplicationService(
            TemplateRepository templateRepository,
            TemplateRendererPort templateRenderer,
            DomainEventPublisher eventPublisher
    ) {
        this.templateRepository = templateRepository;
        this.templateRenderer = templateRenderer;
        this.eventPublisher = eventPublisher;
    }
    
    @Override
    public TemplateResult create(CreateTemplateCommand command) {
        log.info("Creating template: {}", command.name());
        
        // Check for duplicate
        if (templateRepository.existsByNameAndChannel(command.name(), command.channel())) {
            return TemplateResult.failure(
                "Template with name '" + command.name() + "' already exists for channel " + command.channel()
            );
        }
        
        try {
            TemplateAggregate template = TemplateAggregate.create(
                command.name(),
                command.description(),
                command.subjectTemplate(),
                command.bodyTemplate(),
                command.channel(),
                command.locale(),
                command.engine()
            );
            
            templateRepository.save(template);
            eventPublisher.publishAll(template.getDomainEvents());
            template.clearDomainEvents();
            
            return TemplateResult.success(template.getId().value(), "Template created successfully");
            
        } catch (Exception e) {
            log.error("Failed to create template", e);
            return TemplateResult.failure(e.getMessage());
        }
    }
    
    @Override
    public TemplateResult update(UpdateTemplateCommand command) {
        log.info("Updating template: {}", command.templateId());
        
        Optional<TemplateAggregate> optTemplate = 
            templateRepository.findById(TemplateId.of(command.templateId()));
        
        if (optTemplate.isEmpty()) {
            return TemplateResult.failure("Template not found");
        }
        
        try {
            TemplateAggregate template = optTemplate.get();
            
            if (command.name() != null || command.description() != null) {
                template.updateMetadata(command.name(), command.description());
            }
            
            if (command.bodyTemplate() != null) {
                template.updateContent(
                    command.subjectTemplate(),
                    command.bodyTemplate(),
                    template.getContent().engine()
                );
            }
            
            templateRepository.save(template);
            eventPublisher.publishAll(template.getDomainEvents());
            template.clearDomainEvents();
            
            return TemplateResult.success(template.getId().value(), "Template updated successfully");
            
        } catch (Exception e) {
            log.error("Failed to update template", e);
            return TemplateResult.failure(e.getMessage());
        }
    }
    
    @Override
    public DeleteResult delete(String templateId) {
        log.info("Deleting template: {}", templateId);
        
        if (!templateRepository.findById(TemplateId.of(templateId)).isPresent()) {
            return DeleteResult.failure("Template not found");
        }
        
        templateRepository.deleteById(TemplateId.of(templateId));
        return DeleteResult.success();
    }
    
    @Override
    @Transactional(readOnly = true)
    public Optional<TemplateView> findById(String templateId) {
        return templateRepository.findById(TemplateId.of(templateId))
            .map(this::toView);
    }
    
    @Override
    @Transactional(readOnly = true)
    public List<TemplateView> findAllActive() {
        return templateRepository.findAllActive()
            .stream()
            .map(this::toView)
            .collect(Collectors.toList());
    }
    
    @Override
    @Transactional(readOnly = true)
    public PreviewResult preview(String templateId, Map<String, Object> variables) {
        log.info("Previewing template: {}", templateId);
        
        Optional<TemplateAggregate> optTemplate = 
            templateRepository.findById(TemplateId.of(templateId));
        
        if (optTemplate.isEmpty()) {
            return PreviewResult.failure("Template not found");
        }
        
        TemplateAggregate template = optTemplate.get();
        
        // Check for missing variables
        var missing = template.getMissingVariables(variables);
        if (!missing.isEmpty()) {
            return PreviewResult.failure("Missing variables: " + String.join(", ", missing));
        }
        
        try {
            TemplateRendererPort.RenderedContent rendered = 
                templateRenderer.renderInline(template.getContent().bodyTemplate(), variables);
            
            String subject = null;
            if (template.getContent().hasSubject()) {
                TemplateRendererPort.RenderedContent subjectRendered = 
                    templateRenderer.renderInline(template.getContent().subjectTemplate(), variables);
                subject = subjectRendered.body();
            }
            
            return PreviewResult.success(subject, rendered.body());
            
        } catch (Exception e) {
            log.error("Failed to render template preview", e);
            return PreviewResult.failure("Render error: " + e.getMessage());
        }
    }
    
    private TemplateView toView(TemplateAggregate template) {
        return new TemplateView(
            template.getId().value(),
            template.getName(),
            template.getDescription(),
            template.getChannel(),
            template.getContent().subjectTemplate(),
            template.getContent().bodyTemplate(),
            template.getLocale(),
            template.getContent().engine(),
            template.isActive(),
            template.getVersion(),
            template.getRequiredVariables()
        );
    }
}
