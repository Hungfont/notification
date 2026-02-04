package com.sample.notif.application.service;

import com.sample.notif.application.port.inbound.ManageNotificationUseCase.*;
import com.sample.notif.application.port.inbound.SendNotificationUseCase.*;
import com.sample.notif.domain.aggregate.notification.*;
import com.sample.notif.domain.port.outbound.*;
import com.sample.notif.domain.service.NotificationDomainService;
import com.sample.notif.domain.shared.enums.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("NotificationApplicationService Tests")
class NotificationApplicationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private NotificationDomainService domainService;

    @Mock
    private DomainEventPublisher eventPublisher;

    @Mock
    private NotificationSenderPort emailSender;

    private NotificationApplicationService service;

    @BeforeEach
    void setUp() {
        when(emailSender.getChannel()).thenReturn(NotificationChannel.EMAIL);
        
        service = new NotificationApplicationService(
                notificationRepository,
                domainService,
                eventPublisher,
                List.of(emailSender)
        );
    }

    @Nested
    @DisplayName("send() method tests")
    class SendTests {

        @Test
        @DisplayName("should successfully send notification when all conditions are met")
        void shouldSendNotificationSuccessfully() {
            // Given
            SendNotificationCommand command = new SendNotificationCommand(
                    NotificationChannel.EMAIL,
                    "user-123",
                    "user@example.com",
                    "Test Subject",
                    "Test Body",
                    NotificationPriority.NORMAL,
                    Map.of("key", "value")
            );

            NotificationContent content = new NotificationContent("Test Subject", "Test Body", null);
            when(domainService.validateForChannel(any(), eq(NotificationChannel.EMAIL)))
                    .thenReturn(new NotificationDomainService.ValidationResult(true, List.of()));
            when(domainService.checkRateLimit(any()))
                    .thenReturn(new NotificationDomainService.RateLimitCheckResult(true, 10, 60, null));
            when(notificationRepository.save(any())).thenAnswer(i -> i.getArgument(0));
            when(emailSender.isAvailable()).thenReturn(true);
            when(emailSender.send(any())).thenReturn(NotificationSenderPort.SendResult.success("msg-123", 100L));

            // When
            SendNotificationResult result = service.send(command);

            // Then
            assertThat(result.success()).isTrue();
            assertThat(result.notificationId()).isNotNull();
            assertThat(result.errorCode()).isNull();
            
            verify(notificationRepository, atLeastOnce()).save(any(NotificationAggregate.class));
            verify(eventPublisher, atLeastOnce()).publishAll(anyList());
            verify(emailSender).send(any());
        }

        @Test
        @DisplayName("should fail when validation fails")
        void shouldFailWhenValidationFails() {
            // Given
            SendNotificationCommand command = new SendNotificationCommand(
                    NotificationChannel.EMAIL,
                    "user-123",
                    "invalid-email",
                    "Test Subject",
                    "Test Body",
                    NotificationPriority.NORMAL,
                    null
            );

            when(domainService.validateForChannel(any(), eq(NotificationChannel.EMAIL)))
                    .thenReturn(new NotificationDomainService.ValidationResult(false, List.of("Invalid email format")));

            // When
            SendNotificationResult result = service.send(command);

            // Then
            assertThat(result.success()).isFalse();
            assertThat(result.errorCode()).isEqualTo("VALIDATION_ERROR");
            verify(notificationRepository, never()).save(any());
        }

        @Test
        @DisplayName("should fail when rate limited")
        void shouldFailWhenRateLimited() {
            // Given
            SendNotificationCommand command = new SendNotificationCommand(
                    NotificationChannel.EMAIL,
                    "user-123",
                    "user@example.com",
                    "Test Subject",
                    "Test Body",
                    NotificationPriority.NORMAL,
                    null
            );

            when(domainService.validateForChannel(any(), any()))
                    .thenReturn(new NotificationDomainService.ValidationResult(true, List.of()));
            when(domainService.checkRateLimit(any()))
                    .thenReturn(new NotificationDomainService.RateLimitCheckResult(false, 0, 60, "Rate limit exceeded"));
            when(notificationRepository.save(any())).thenAnswer(i -> i.getArgument(0));

            // When
            SendNotificationResult result = service.send(command);

            // Then
            assertThat(result.success()).isFalse();
            assertThat(result.errorCode()).isEqualTo("RATE_LIMITED");
            assertThat(result.message()).isEqualTo("Rate limit exceeded");
        }

        @Test
        @DisplayName("should fail when sender is not available")
        void shouldFailWhenSenderNotAvailable() {
            // Given
            SendNotificationCommand command = new SendNotificationCommand(
                    NotificationChannel.EMAIL,
                    "user-123",
                    "user@example.com",
                    "Test Subject",
                    "Test Body",
                    NotificationPriority.NORMAL,
                    null
            );

            when(domainService.validateForChannel(any(), any()))
                    .thenReturn(new NotificationDomainService.ValidationResult(true, List.of()));
            when(domainService.checkRateLimit(any()))
                    .thenReturn(new NotificationDomainService.RateLimitCheckResult(true, 10, 60, null));
            when(notificationRepository.save(any())).thenAnswer(i -> i.getArgument(0));
            when(emailSender.isAvailable()).thenReturn(false);

            // When
            SendNotificationResult result = service.send(command);

            // Then
            assertThat(result.success()).isFalse();
            verify(notificationRepository, atLeastOnce()).save(any());
        }

        @Test
        @DisplayName("should handle sender failure gracefully")
        void shouldHandleSenderFailure() {
            // Given
            SendNotificationCommand command = new SendNotificationCommand(
                    NotificationChannel.EMAIL,
                    "user-123",
                    "user@example.com",
                    "Test Subject",
                    "Test Body",
                    NotificationPriority.NORMAL,
                    null
            );

            when(domainService.validateForChannel(any(), any()))
                    .thenReturn(new NotificationDomainService.ValidationResult(true, List.of()));
            when(domainService.checkRateLimit(any()))
                    .thenReturn(new NotificationDomainService.RateLimitCheckResult(true, 10, 60, null));
            when(notificationRepository.save(any())).thenAnswer(i -> i.getArgument(0));
            when(emailSender.isAvailable()).thenReturn(true);
            when(emailSender.send(any())).thenReturn(
                    NotificationSenderPort.SendResult.failure("SMTP_ERROR", "Connection timeout", 5000L)
            );

            // When
            SendNotificationResult result = service.send(command);

            // Then
            assertThat(result.success()).isFalse();
        }
    }

    @Nested
    @DisplayName("schedule() method tests")
    class ScheduleTests {

        @Test
        @DisplayName("should successfully schedule notification for future delivery")
        void shouldScheduleNotificationSuccessfully() {
            // Given
            Instant futureTime = Instant.now().plus(1, ChronoUnit.HOURS);
            ScheduleNotificationCommand command = new ScheduleNotificationCommand(
                    NotificationChannel.EMAIL,
                    "user-123",
                    "user@example.com",
                    "Test Subject",
                    "Test Body",
                    NotificationPriority.NORMAL,
                    futureTime,
                    null
            );

            when(notificationRepository.save(any())).thenAnswer(i -> i.getArgument(0));

            // When
            SendNotificationResult result = service.schedule(command);

            // Then
            assertThat(result.success()).isTrue();
            assertThat(result.notificationId()).isNotNull();
            assertThat(result.message()).contains("scheduled");
            
            ArgumentCaptor<NotificationAggregate> captor = ArgumentCaptor.forClass(NotificationAggregate.class);
            verify(notificationRepository).save(captor.capture());
            assertThat(captor.getValue().getScheduledAt()).isEqualTo(futureTime);
        }

        @Test
        @DisplayName("should add metadata when provided")
        void shouldAddMetadataWhenProvided() {
            // Given
            Instant futureTime = Instant.now().plus(1, ChronoUnit.HOURS);
            Map<String, String> metadata = Map.of("campaign", "summer-sale", "source", "api");
            ScheduleNotificationCommand command = new ScheduleNotificationCommand(
                    NotificationChannel.EMAIL,
                    "user-123",
                    "user@example.com",
                    "Test Subject",
                    "Test Body",
                    NotificationPriority.HIGH,
                    futureTime,
                    metadata
            );

            when(notificationRepository.save(any())).thenAnswer(i -> i.getArgument(0));

            // When
            SendNotificationResult result = service.schedule(command);

            // Then
            assertThat(result.success()).isTrue();
            verify(notificationRepository).save(any());
            verify(eventPublisher).publishAll(anyList());
        }
    }

    @Nested
    @DisplayName("sendWithTemplate() method tests")
    class SendWithTemplateTests {

        @Test
        @DisplayName("should successfully send notification using template")
        void shouldSendWithTemplateSuccessfully() {
            // Given
            SendWithTemplateCommand command = new SendWithTemplateCommand(
                    NotificationChannel.EMAIL,
                    "user-123",
                    "user@example.com",
                    "welcome-email",
                    Map.of("userName", "John"),
                    NotificationPriority.NORMAL,
                    null
            );

            NotificationContent renderedContent = new NotificationContent(
                    "Welcome John!",
                    "Hello John, welcome to our platform.",
                    "welcome-email"
            );
            when(domainService.renderTemplate(eq("welcome-email"), anyMap()))
                    .thenReturn(renderedContent);
            when(domainService.validateForChannel(any(), any()))
                    .thenReturn(new NotificationDomainService.ValidationResult(true, List.of()));
            when(domainService.checkRateLimit(any()))
                    .thenReturn(new NotificationDomainService.RateLimitCheckResult(true, 10, 60, null));
            when(notificationRepository.save(any())).thenAnswer(i -> i.getArgument(0));
            when(emailSender.isAvailable()).thenReturn(true);
            when(emailSender.send(any())).thenReturn(NotificationSenderPort.SendResult.success("msg-456", 150L));

            // When
            SendNotificationResult result = service.sendWithTemplate(command);

            // Then
            assertThat(result.success()).isTrue();
            verify(domainService).renderTemplate(eq("welcome-email"), anyMap());
        }

        @Test
        @DisplayName("should fail when template not found")
        void shouldFailWhenTemplateNotFound() {
            // Given
            SendWithTemplateCommand command = new SendWithTemplateCommand(
                    NotificationChannel.EMAIL,
                    "user-123",
                    "user@example.com",
                    "non-existent-template",
                    Map.of(),
                    NotificationPriority.NORMAL,
                    null
            );

            when(domainService.renderTemplate(eq("non-existent-template"), anyMap()))
                    .thenThrow(new NotificationDomainService.TemplateNotFoundException("Template not found"));

            // When
            SendNotificationResult result = service.sendWithTemplate(command);

            // Then
            assertThat(result.success()).isFalse();
            assertThat(result.errorCode()).isEqualTo("TEMPLATE_NOT_FOUND");
        }
    }

    @Nested
    @DisplayName("cancel() method tests")
    class CancelTests {

        @Test
        @DisplayName("should successfully cancel pending notification")
        void shouldCancelPendingNotification() {
            // Given
            String notificationId = "notif-123";
            NotificationAggregate notification = createTestNotification(NotificationStatus.PENDING);
            
            when(notificationRepository.findById(NotificationId.of(notificationId)))
                    .thenReturn(Optional.of(notification));
            when(notificationRepository.save(any())).thenAnswer(i -> i.getArgument(0));

            // When
            CancelResult result = service.cancel(notificationId);

            // Then
            assertThat(result.success()).isTrue();
            assertThat(result.notificationId()).isEqualTo(notificationId);
            verify(notificationRepository).save(any());
        }

        @Test
        @DisplayName("should fail when notification not found")
        void shouldFailWhenNotificationNotFound() {
            // Given
            String notificationId = "non-existent";
            when(notificationRepository.findById(NotificationId.of(notificationId)))
                    .thenReturn(Optional.empty());

            // When
            CancelResult result = service.cancel(notificationId);

            // Then
            assertThat(result.success()).isFalse();
            assertThat(result.message()).contains("not found");
        }
    }

    @Nested
    @DisplayName("retry() method tests")
    class RetryTests {

        @Test
        @DisplayName("should successfully retry failed notification")
        void shouldRetryFailedNotification() {
            // Given
            String notificationId = "notif-123";
            NotificationAggregate notification = createTestNotification(NotificationStatus.FAILED);
            
            when(notificationRepository.findById(NotificationId.of(notificationId)))
                    .thenReturn(Optional.of(notification));
            when(domainService.shouldRetry(any(), anyInt())).thenReturn(true);
            when(notificationRepository.save(any())).thenAnswer(i -> i.getArgument(0));
            when(emailSender.isAvailable()).thenReturn(true);
            when(emailSender.send(any())).thenReturn(NotificationSenderPort.SendResult.success("retry-msg", 100L));

            // When
            RetryResult result = service.retry(notificationId);

            // Then
            assertThat(result.success()).isTrue();
            verify(domainService).shouldRetry(notification, 5);
        }

        @Test
        @DisplayName("should fail when notification cannot be retried")
        void shouldFailWhenCannotRetry() {
            // Given
            String notificationId = "notif-123";
            NotificationAggregate notification = createTestNotification(NotificationStatus.FAILED);
            
            when(notificationRepository.findById(NotificationId.of(notificationId)))
                    .thenReturn(Optional.of(notification));
            when(domainService.shouldRetry(any(), anyInt())).thenReturn(false);

            // When
            RetryResult result = service.retry(notificationId);

            // Then
            assertThat(result.success()).isFalse();
            assertThat(result.message()).contains("cannot be retried");
        }
    }

    @Nested
    @DisplayName("processPending() method tests")
    class ProcessPendingTests {

        @Test
        @DisplayName("should process batch of pending notifications")
        void shouldProcessPendingNotifications() {
            // Given
            int batchSize = 10;
            List<NotificationAggregate> pending = List.of(
                    createTestNotification(NotificationStatus.PENDING),
                    createTestNotification(NotificationStatus.PENDING)
            );
            
            when(notificationRepository.findPendingNotifications(batchSize)).thenReturn(pending);
            when(notificationRepository.save(any())).thenAnswer(i -> i.getArgument(0));
            when(emailSender.isAvailable()).thenReturn(true);
            when(emailSender.send(any())).thenReturn(NotificationSenderPort.SendResult.success("msg", 50L));

            // When
            ProcessResult result = service.processPending(batchSize);

            // Then
            assertThat(result.processed()).isEqualTo(2);
            assertThat(result.succeeded()).isEqualTo(2);
            assertThat(result.failed()).isEqualTo(0);
            verify(emailSender, times(2)).send(any());
        }

        @Test
        @DisplayName("should handle mixed success and failure in batch")
        void shouldHandleMixedResults() {
            // Given
            List<NotificationAggregate> pending = List.of(
                    createTestNotification(NotificationStatus.PENDING),
                    createTestNotification(NotificationStatus.PENDING)
            );
            
            when(notificationRepository.findPendingNotifications(anyInt())).thenReturn(pending);
            when(notificationRepository.save(any())).thenAnswer(i -> i.getArgument(0));
            when(emailSender.isAvailable()).thenReturn(true);
            when(emailSender.send(any()))
                    .thenReturn(NotificationSenderPort.SendResult.success("msg", 50L))
                    .thenReturn(NotificationSenderPort.SendResult.failure("ERR", "Failed", 100L));

            // When
            ProcessResult result = service.processPending(10);

            // Then
            assertThat(result.processed()).isEqualTo(2);
            assertThat(result.succeeded()).isEqualTo(1);
            assertThat(result.failed()).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("processScheduled() method tests")
    class ProcessScheduledTests {

        @Test
        @DisplayName("should process due scheduled notifications")
        void shouldProcessScheduledNotifications() {
            // Given
            List<NotificationAggregate> scheduled = List.of(
                    createTestNotification(NotificationStatus.PENDING)
            );
            
            when(notificationRepository.findScheduledBefore(any(Instant.class))).thenReturn(scheduled);
            when(notificationRepository.save(any())).thenAnswer(i -> i.getArgument(0));
            when(emailSender.isAvailable()).thenReturn(true);
            when(emailSender.send(any())).thenReturn(NotificationSenderPort.SendResult.success("msg", 50L));

            // When
            ProcessResult result = service.processScheduled();

            // Then
            assertThat(result.processed()).isEqualTo(1);
            assertThat(result.succeeded()).isEqualTo(1);
        }
    }

    // Helper method to create test notification
    private NotificationAggregate createTestNotification(NotificationStatus status) {
        NotificationContent content = new NotificationContent("Subject", "Body", null);
        return NotificationAggregate.reconstitute(
                NotificationId.generate(),
                NotificationChannel.EMAIL,
                RecipientId.of("user-123"),
                "user@example.com",
                content,
                status,
                NotificationPriority.NORMAL,
                null,
                0,
                status == NotificationStatus.FAILED ? "Previous error" : null,
                null,
                null,
                null,
                Instant.now(),
                Instant.now(),
                null
        );
    }
}
