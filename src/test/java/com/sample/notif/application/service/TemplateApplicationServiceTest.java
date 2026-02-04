package com.sample.notif.application.service;

import com.sample.notif.application.port.inbound.ManageTemplateUseCase.*;
import com.sample.notif.domain.aggregate.template.*;
import com.sample.notif.domain.port.outbound.*;
import com.sample.notif.domain.shared.enums.NotificationChannel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("TemplateApplicationService Tests")
class TemplateApplicationServiceTest {

    @Mock
    private TemplateRepository templateRepository;

    @Mock
    private TemplateRendererPort templateRenderer;

    @Mock
    private DomainEventPublisher eventPublisher;

    private TemplateApplicationService service;

    @BeforeEach
    void setUp() {
        service = new TemplateApplicationService(
                templateRepository,
                templateRenderer,
                eventPublisher
        );
    }

    @Nested
    @DisplayName("create() method tests")
    class CreateTests {

        @Test
        @DisplayName("should successfully create a new template")
        void shouldCreateTemplateSuccessfully() {
            // Given
            CreateTemplateCommand command = new CreateTemplateCommand(
                    "welcome-email",
                    "Welcome email template",
                    NotificationChannel.EMAIL,
                    "Welcome, {{name}}!",
                    "<h1>Welcome {{name}}</h1><p>Thanks for joining us!</p>",
                    "en",
                    "thymeleaf"
            );

            when(templateRepository.existsByNameAndChannel("welcome-email", NotificationChannel.EMAIL))
                    .thenReturn(false);
            when(templateRepository.save(any())).thenAnswer(i -> i.getArgument(0));

            // When
            TemplateResult result = service.create(command);

            // Then
            assertThat(result.success()).isTrue();
            assertThat(result.templateId()).isNotNull();
            assertThat(result.message()).contains("created successfully");

            ArgumentCaptor<TemplateAggregate> captor = ArgumentCaptor.forClass(TemplateAggregate.class);
            verify(templateRepository).save(captor.capture());
            
            TemplateAggregate savedTemplate = captor.getValue();
            assertThat(savedTemplate.getName()).isEqualTo("welcome-email");
            assertThat(savedTemplate.getChannel()).isEqualTo(NotificationChannel.EMAIL);
            assertThat(savedTemplate.getLocale()).isEqualTo("en");
            
            verify(eventPublisher).publishAll(anyList());
        }

        @Test
        @DisplayName("should fail when template with same name already exists for channel")
        void shouldFailWhenDuplicateTemplate() {
            // Given
            CreateTemplateCommand command = new CreateTemplateCommand(
                    "existing-template",
                    "Duplicate template",
                    NotificationChannel.EMAIL,
                    "Subject",
                    "Body",
                    "en",
                    "thymeleaf"
            );

            when(templateRepository.existsByNameAndChannel("existing-template", NotificationChannel.EMAIL))
                    .thenReturn(true);

            // When
            TemplateResult result = service.create(command);

            // Then
            assertThat(result.success()).isFalse();
            assertThat(result.message()).contains("already exists");
            verify(templateRepository, never()).save(any());
        }

        @Test
        @DisplayName("should use default locale when not provided")
        void shouldUseDefaultLocaleWhenNotProvided() {
            // Given
            CreateTemplateCommand command = new CreateTemplateCommand(
                    "sms-otp",
                    "OTP template",
                    NotificationChannel.SMS,
                    null,
                    "Your OTP is {{code}}",
                    null, // locale null - should default to "en"
                    null  // engine null - should default to "thymeleaf"
            );

            when(templateRepository.existsByNameAndChannel(anyString(), any())).thenReturn(false);
            when(templateRepository.save(any())).thenAnswer(i -> i.getArgument(0));

            // When
            TemplateResult result = service.create(command);

            // Then
            assertThat(result.success()).isTrue();
            
            ArgumentCaptor<TemplateAggregate> captor = ArgumentCaptor.forClass(TemplateAggregate.class);
            verify(templateRepository).save(captor.capture());
            assertThat(captor.getValue().getLocale()).isEqualTo("en");
        }

        @Test
        @DisplayName("should handle creation exception gracefully")
        void shouldHandleCreationException() {
            // Given
            CreateTemplateCommand command = new CreateTemplateCommand(
                    "error-template",
                    "Template causing error",
                    NotificationChannel.EMAIL,
                    "Subject",
                    "Body",
                    "en",
                    "thymeleaf"
            );

            when(templateRepository.existsByNameAndChannel(anyString(), any())).thenReturn(false);
            when(templateRepository.save(any())).thenThrow(new RuntimeException("Database error"));

            // When
            TemplateResult result = service.create(command);

            // Then
            assertThat(result.success()).isFalse();
            assertThat(result.message()).contains("Database error");
        }
    }

    @Nested
    @DisplayName("update() method tests")
    class UpdateTests {

        @Test
        @DisplayName("should successfully update template metadata")
        void shouldUpdateTemplateMetadata() {
            // Given
            String templateId = "template-123";
            TemplateAggregate existingTemplate = createTestTemplate(templateId, "old-name");
            
            UpdateTemplateCommand command = new UpdateTemplateCommand(
                    templateId,
                    "new-name",
                    "Updated description",
                    null,
                    null
            );

            when(templateRepository.findById(TemplateId.of(templateId)))
                    .thenReturn(Optional.of(existingTemplate));
            when(templateRepository.save(any())).thenAnswer(i -> i.getArgument(0));

            // When
            TemplateResult result = service.update(command);

            // Then
            assertThat(result.success()).isTrue();
            assertThat(result.message()).contains("updated successfully");
            verify(templateRepository).save(any());
            verify(eventPublisher).publishAll(anyList());
        }

        @Test
        @DisplayName("should successfully update template content")
        void shouldUpdateTemplateContent() {
            // Given
            String templateId = "template-123";
            TemplateAggregate existingTemplate = createTestTemplate(templateId, "template-name");
            
            UpdateTemplateCommand command = new UpdateTemplateCommand(
                    templateId,
                    null,
                    null,
                    "New Subject {{var}}",
                    "New Body Content {{var}}"
            );

            when(templateRepository.findById(TemplateId.of(templateId)))
                    .thenReturn(Optional.of(existingTemplate));
            when(templateRepository.save(any())).thenAnswer(i -> i.getArgument(0));

            // When
            TemplateResult result = service.update(command);

            // Then
            assertThat(result.success()).isTrue();
            verify(templateRepository).save(any());
        }

        @Test
        @DisplayName("should fail when template not found")
        void shouldFailWhenTemplateNotFound() {
            // Given
            UpdateTemplateCommand command = new UpdateTemplateCommand(
                    "non-existent",
                    "New name",
                    null,
                    null,
                    null
            );

            when(templateRepository.findById(any())).thenReturn(Optional.empty());

            // When
            TemplateResult result = service.update(command);

            // Then
            assertThat(result.success()).isFalse();
            assertThat(result.message()).contains("not found");
            verify(templateRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("delete() method tests")
    class DeleteTests {

        @Test
        @DisplayName("should successfully delete existing template")
        void shouldDeleteExistingTemplate() {
            // Given
            String templateId = "template-to-delete";
            TemplateAggregate existingTemplate = createTestTemplate(templateId, "deletable");
            
            when(templateRepository.findById(TemplateId.of(templateId)))
                    .thenReturn(Optional.of(existingTemplate));

            // When
            DeleteResult result = service.delete(templateId);

            // Then
            assertThat(result.success()).isTrue();
            verify(templateRepository).deleteById(TemplateId.of(templateId));
        }

        @Test
        @DisplayName("should fail when template not found")
        void shouldFailWhenTemplateNotFoundForDelete() {
            // Given
            String templateId = "non-existent";
            when(templateRepository.findById(TemplateId.of(templateId)))
                    .thenReturn(Optional.empty());

            // When
            DeleteResult result = service.delete(templateId);

            // Then
            assertThat(result.success()).isFalse();
            assertThat(result.message()).contains("not found");
            verify(templateRepository, never()).deleteById(any());
        }
    }

    @Nested
    @DisplayName("findById() method tests")
    class FindByIdTests {

        @Test
        @DisplayName("should return template view when found")
        void shouldReturnTemplateViewWhenFound() {
            // Given
            String templateId = "template-123";
            TemplateAggregate template = createTestTemplate(templateId, "my-template");
            
            when(templateRepository.findById(TemplateId.of(templateId)))
                    .thenReturn(Optional.of(template));

            // When
            Optional<TemplateView> result = service.findById(templateId);

            // Then
            assertThat(result).isPresent();
            TemplateView view = result.get();
            assertThat(view.id()).isEqualTo(templateId);
            assertThat(view.name()).isEqualTo("my-template");
            assertThat(view.channel()).isEqualTo(NotificationChannel.EMAIL);
            assertThat(view.active()).isTrue();
        }

        @Test
        @DisplayName("should return empty when template not found")
        void shouldReturnEmptyWhenNotFound() {
            // Given
            when(templateRepository.findById(any())).thenReturn(Optional.empty());

            // When
            Optional<TemplateView> result = service.findById("non-existent");

            // Then
            assertThat(result).isEmpty();
        }
    }

    @Nested
    @DisplayName("findAllActive() method tests")
    class FindAllActiveTests {

        @Test
        @DisplayName("should return all active templates")
        void shouldReturnAllActiveTemplates() {
            // Given
            List<TemplateAggregate> activeTemplates = List.of(
                    createTestTemplate("t1", "template-1"),
                    createTestTemplate("t2", "template-2"),
                    createTestTemplate("t3", "template-3")
            );
            
            when(templateRepository.findAllActive()).thenReturn(activeTemplates);

            // When
            List<TemplateView> result = service.findAllActive();

            // Then
            assertThat(result).hasSize(3);
            assertThat(result).extracting(TemplateView::name)
                    .containsExactly("template-1", "template-2", "template-3");
        }

        @Test
        @DisplayName("should return empty list when no active templates")
        void shouldReturnEmptyListWhenNoActiveTemplates() {
            // Given
            when(templateRepository.findAllActive()).thenReturn(List.of());

            // When
            List<TemplateView> result = service.findAllActive();

            // Then
            assertThat(result).isEmpty();
        }
    }

    @Nested
    @DisplayName("preview() method tests")
    class PreviewTests {

        @Test
        @DisplayName("should successfully preview template with variables")
        void shouldPreviewTemplateSuccessfully() {
            // Given
            String templateId = "template-123";
            TemplateAggregate template = createTestTemplateWithVariables(templateId);
            Map<String, Object> variables = Map.of("name", "John", "code", "12345");
            
            when(templateRepository.findById(TemplateId.of(templateId)))
                    .thenReturn(Optional.of(template));
            when(templateRenderer.renderInline(anyString(), anyMap()))
                    .thenReturn(new TemplateRendererPort.RenderedContent(
                            "Welcome John!",
                            "Your code is 12345",
                            false
                    ));

            // When
            PreviewResult result = service.preview(templateId, variables);

            // Then
            assertThat(result.success()).isTrue();
            assertThat(result.renderedBody()).isEqualTo("Your code is 12345");
        }

        @Test
        @DisplayName("should fail when template not found for preview")
        void shouldFailWhenTemplateNotFoundForPreview() {
            // Given
            when(templateRepository.findById(any())).thenReturn(Optional.empty());

            // When
            PreviewResult result = service.preview("non-existent", Map.of());

            // Then
            assertThat(result.success()).isFalse();
            assertThat(result.errorMessage()).contains("not found");
        }

        @Test
        @DisplayName("should fail when required variables are missing")
        void shouldFailWhenMissingVariables() {
            // Given
            String templateId = "template-123";
            TemplateAggregate template = createTestTemplateWithVariables(templateId);
            Map<String, Object> variables = Map.of("name", "John"); // missing "code"
            
            when(templateRepository.findById(TemplateId.of(templateId)))
                    .thenReturn(Optional.of(template));

            // When
            PreviewResult result = service.preview(templateId, variables);

            // Then
            assertThat(result.success()).isFalse();
            assertThat(result.errorMessage()).contains("Missing variables");
        }

        @Test
        @DisplayName("should handle render exception gracefully")
        void shouldHandleRenderException() {
            // Given
            String templateId = "template-123";
            TemplateAggregate template = createTestTemplate(templateId, "simple-template");
            
            when(templateRepository.findById(TemplateId.of(templateId)))
                    .thenReturn(Optional.of(template));
            when(templateRenderer.renderInline(anyString(), anyMap()))
                    .thenThrow(new RuntimeException("Template parse error"));

            // When
            PreviewResult result = service.preview(templateId, Map.of());

            // Then
            assertThat(result.success()).isFalse();
            assertThat(result.errorMessage()).contains("Render error");
        }
    }

    // Helper methods to create test templates
    private TemplateAggregate createTestTemplate(String id, String name) {
        TemplateContent content = new TemplateContent(
                "Subject {{var}}",
                "Body content {{var}}",
                "thymeleaf"
        );
        return TemplateAggregate.reconstitute(
                TemplateId.of(id),
                name,
                "Test description",
                content,
                NotificationChannel.EMAIL,
                "en",
                true,
                1,
                Instant.now(),
                Instant.now()
        );
    }

    private TemplateAggregate createTestTemplateWithVariables(String id) {
        TemplateContent content = new TemplateContent(
                "Welcome {{name}}!",
                "Your code is {{code}}",
                "thymeleaf"
        );
        return TemplateAggregate.reconstitute(
                TemplateId.of(id),
                "template-with-vars",
                "Template with variables",
                content,
                NotificationChannel.EMAIL,
                "en",
                true,
                1,
                Instant.now(),
                Instant.now()
        );
    }
}
