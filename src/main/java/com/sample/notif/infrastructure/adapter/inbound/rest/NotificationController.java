package com.sample.notif.infrastructure.adapter.inbound.rest;

import com.sample.notif.application.port.inbound.*;
import com.sample.notif.domain.shared.enums.NotificationChannel;
import com.sample.notif.domain.shared.enums.NotificationPriority;
import com.sample.notif.domain.shared.enums.NotificationStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * REST Controller for Notification API.
 * Acts as an adapter between HTTP requests and application use cases.
 */
@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "Notifications", description = "Notification management endpoints")
public class NotificationController {
    
    private final SendNotificationUseCase sendUseCase;
    private final QueryNotificationUseCase queryUseCase;
    private final ManageNotificationUseCase manageUseCase;
    
    public NotificationController(
            SendNotificationUseCase sendUseCase,
            QueryNotificationUseCase queryUseCase,
            ManageNotificationUseCase manageUseCase
    ) {
        this.sendUseCase = sendUseCase;
        this.queryUseCase = queryUseCase;
        this.manageUseCase = manageUseCase;
    }
    
    @PostMapping
    @Operation(summary = "Send a notification")
    public ResponseEntity<NotificationResponse> send(@Valid @RequestBody SendNotificationRequest request) {
        var command = new SendNotificationUseCase.SendNotificationCommand(
            request.channel,
            request.recipientId,
            request.recipientAddress,
            request.subject,
            request.body,
            request.priority != null ? request.priority : NotificationPriority.NORMAL,
            request.metadata
        );
        
        var result = sendUseCase.send(command);
        
        if (result.success()) {
            return ResponseEntity.ok(new NotificationResponse(
                result.notificationId(),
                "ACCEPTED",
                result.message()
            ));
        } else {
            return ResponseEntity.badRequest().body(new NotificationResponse(
                null,
                result.errorCode(),
                result.message()
            ));
        }
    }
    
    @PostMapping("/schedule")
    @Operation(summary = "Schedule a notification for future delivery")
    public ResponseEntity<NotificationResponse> schedule(@Valid @RequestBody ScheduleNotificationRequest request) {
        var command = new SendNotificationUseCase.ScheduleNotificationCommand(
            request.channel,
            request.recipientId,
            request.recipientAddress,
            request.subject,
            request.body,
            request.priority != null ? request.priority : NotificationPriority.NORMAL,
            request.scheduledAt,
            request.metadata
        );
        
        var result = sendUseCase.schedule(command);
        
        if (result.success()) {
            return ResponseEntity.ok(new NotificationResponse(
                result.notificationId(),
                "SCHEDULED",
                result.message()
            ));
        } else {
            return ResponseEntity.badRequest().body(new NotificationResponse(
                null,
                result.errorCode(),
                result.message()
            ));
        }
    }
    
    @PostMapping("/template")
    @Operation(summary = "Send a notification using a template")
    public ResponseEntity<NotificationResponse> sendWithTemplate(
            @Valid @RequestBody SendTemplateNotificationRequest request
    ) {
        var command = new SendNotificationUseCase.SendWithTemplateCommand(
            request.channel,
            request.recipientId,
            request.recipientAddress,
            request.templateName,
            request.templateVariables,
            request.priority != null ? request.priority : NotificationPriority.NORMAL,
            request.metadata
        );
        
        var result = sendUseCase.sendWithTemplate(command);
        
        if (result.success()) {
            return ResponseEntity.ok(new NotificationResponse(
                result.notificationId(),
                "ACCEPTED",
                result.message()
            ));
        } else {
            return ResponseEntity.badRequest().body(new NotificationResponse(
                null,
                result.errorCode(),
                result.message()
            ));
        }
    }
    
    @GetMapping("/{id}")
    @Operation(summary = "Get notification by ID")
    public ResponseEntity<QueryNotificationUseCase.NotificationView> getById(@PathVariable String id) {
        return queryUseCase.findById(id)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }
    
    @GetMapping("/recipient/{recipientId}")
    @Operation(summary = "Get notifications by recipient")
    public ResponseEntity<List<QueryNotificationUseCase.NotificationView>> getByRecipient(
            @PathVariable String recipientId
    ) {
        return ResponseEntity.ok(queryUseCase.findByRecipient(recipientId));
    }
    
    @GetMapping("/status/{status}")
    @Operation(summary = "Get notifications by status")
    public ResponseEntity<List<QueryNotificationUseCase.NotificationView>> getByStatus(
            @PathVariable NotificationStatus status
    ) {
        return ResponseEntity.ok(queryUseCase.findByStatus(status));
    }
    
    @GetMapping("/statistics")
    @Operation(summary = "Get notification statistics")
    public ResponseEntity<QueryNotificationUseCase.NotificationStatistics> getStatistics() {
        return ResponseEntity.ok(queryUseCase.getStatistics());
    }
    
    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel a pending notification")
    public ResponseEntity<ManageNotificationUseCase.CancelResult> cancel(@PathVariable String id) {
        var result = manageUseCase.cancel(id);
        
        if (result.success()) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.badRequest().body(result);
        }
    }
    
    @PostMapping("/{id}/retry")
    @Operation(summary = "Retry a failed notification")
    public ResponseEntity<ManageNotificationUseCase.RetryResult> retry(@PathVariable String id) {
        var result = manageUseCase.retry(id);
        
        if (result.success()) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.badRequest().body(result);
        }
    }
    
    // Request DTOs
    
    public record SendNotificationRequest(
        @NotNull NotificationChannel channel,
        @NotBlank String recipientId,
        @NotBlank String recipientAddress,
        String subject,
        @NotBlank String body,
        NotificationPriority priority,
        Map<String, String> metadata
    ) {}
    
    public record ScheduleNotificationRequest(
        @NotNull NotificationChannel channel,
        @NotBlank String recipientId,
        @NotBlank String recipientAddress,
        String subject,
        @NotBlank String body,
        NotificationPriority priority,
        @NotNull Instant scheduledAt,
        Map<String, String> metadata
    ) {}
    
    public record SendTemplateNotificationRequest(
        @NotNull NotificationChannel channel,
        @NotBlank String recipientId,
        @NotBlank String recipientAddress,
        @NotBlank String templateName,
        Map<String, Object> templateVariables,
        NotificationPriority priority,
        Map<String, String> metadata
    ) {}
    
    // Response DTO
    
    public record NotificationResponse(
        String notificationId,
        String status,
        String message
    ) {}
}



