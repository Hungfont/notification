package com.sample.notif.infrastructure.adapter.inbound.rest;

import com.sample.notif.application.port.inbound.ManageTemplateUseCase;
import com.sample.notif.domain.shared.enums.NotificationChannel;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

/**
 * REST Controller for Template API.
 * Acts as an adapter between HTTP requests and template use cases.
 */
@RestController
@RequestMapping("/api/v1/templates")
@Tag(name = "Templates", description = "Template management endpoints")
public class TemplateController {
    
    private final ManageTemplateUseCase templateUseCase;
    
    public TemplateController(ManageTemplateUseCase templateUseCase) {
        this.templateUseCase = templateUseCase;
    }
    
    @PostMapping
    @Operation(summary = "Create a new template")
    public ResponseEntity<ManageTemplateUseCase.TemplateResult> create(
            @Valid @RequestBody CreateTemplateRequest request
    ) {
        var command = new ManageTemplateUseCase.CreateTemplateCommand(
            request.name,
            request.description,
            request.channel,
            request.subjectTemplate,
            request.bodyTemplate,
            request.locale,
            request.engine
        );
        
        var result = templateUseCase.create(command);
        
        if (result.success()) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.badRequest().body(result);
        }
    }
    
    @PutMapping("/{id}")
    @Operation(summary = "Update a template")
    public ResponseEntity<ManageTemplateUseCase.TemplateResult> update(
            @PathVariable String id,
            @Valid @RequestBody UpdateTemplateRequest request
    ) {
        var command = new ManageTemplateUseCase.UpdateTemplateCommand(
            id,
            request.name,
            request.description,
            request.subjectTemplate,
            request.bodyTemplate
        );
        
        var result = templateUseCase.update(command);
        
        if (result.success()) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.badRequest().body(result);
        }
    }
    
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a template")
    public ResponseEntity<ManageTemplateUseCase.DeleteResult> delete(@PathVariable String id) {
        var result = templateUseCase.delete(id);
        
        if (result.isSuccess()) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.badRequest().body(result);
        }
    }
    
    @GetMapping("/{id}")
    @Operation(summary = "Get template by ID")
    public ResponseEntity<ManageTemplateUseCase.TemplateView> getById(@PathVariable String id) {
        return templateUseCase.findById(id)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }
    
    @GetMapping
    @Operation(summary = "Get all active templates")
    public ResponseEntity<List<ManageTemplateUseCase.TemplateView>> getAll() {
        return ResponseEntity.ok(templateUseCase.findAllActive());
    }
    
    @PostMapping("/{id}/preview")
    @Operation(summary = "Preview a template with sample data")
    public ResponseEntity<ManageTemplateUseCase.PreviewResult> preview(
            @PathVariable String id,
            @RequestBody Map<String, Object> variables
    ) {
        var result = templateUseCase.preview(id, variables);
        
        if (result.success()) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.badRequest().body(result);
        }
    }
    
    // Request DTOs
    
    public record CreateTemplateRequest(
        @NotBlank String name,
        String description,
        @NotNull NotificationChannel channel,
        String subjectTemplate,
        @NotBlank String bodyTemplate,
        String locale,
        String engine
    ) {}
    
    public record UpdateTemplateRequest(
        String name,
        String description,
        String subjectTemplate,
        String bodyTemplate
    ) {}
}



