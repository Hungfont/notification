package com.sample.notif.application.service;

import com.sample.notif.application.port.inbound.QueryNotificationUseCase.*;
import com.sample.notif.domain.aggregate.notification.*;
import com.sample.notif.domain.port.outbound.NotificationRepository;
import com.sample.notif.domain.shared.enums.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("NotificationQueryService Tests")
class NotificationQueryServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    private NotificationQueryService queryService;

    @BeforeEach
    void setUp() {
        queryService = new NotificationQueryService(notificationRepository);
    }

    @Nested
    @DisplayName("findById() method tests")
    class FindByIdTests {

        @Test
        @DisplayName("should return notification view when found")
        void shouldReturnNotificationViewWhenFound() {
            // Given
            String notificationId = "notif-123";
            NotificationAggregate notification = createTestNotification(
                    notificationId,
                    NotificationChannel.EMAIL,
                    NotificationStatus.SENT
            );
            
            when(notificationRepository.findById(NotificationId.of(notificationId)))
                    .thenReturn(Optional.of(notification));

            // When
            Optional<NotificationView> result = queryService.findById(notificationId);

            // Then
            assertThat(result).isPresent();
            NotificationView view = result.get();
            assertThat(view.id()).isEqualTo(notificationId);
            assertThat(view.channel()).isEqualTo(NotificationChannel.EMAIL);
            assertThat(view.status()).isEqualTo(NotificationStatus.SENT);
            assertThat(view.recipientId()).isEqualTo("user-123");
            assertThat(view.subject()).isEqualTo("Test Subject");
        }

        @Test
        @DisplayName("should return empty when notification not found")
        void shouldReturnEmptyWhenNotFound() {
            // Given
            String notificationId = "non-existent";
            when(notificationRepository.findById(NotificationId.of(notificationId)))
                    .thenReturn(Optional.empty());

            // When
            Optional<NotificationView> result = queryService.findById(notificationId);

            // Then
            assertThat(result).isEmpty();
        }
    }

    @Nested
    @DisplayName("findByRecipient() method tests")
    class FindByRecipientTests {

        @Test
        @DisplayName("should return all notifications for recipient")
        void shouldReturnAllNotificationsForRecipient() {
            // Given
            String recipientId = "user-123";
            List<NotificationAggregate> notifications = List.of(
                    createTestNotification("notif-1", NotificationChannel.EMAIL, NotificationStatus.SENT),
                    createTestNotification("notif-2", NotificationChannel.SMS, NotificationStatus.PENDING)
            );
            
            when(notificationRepository.findByRecipientId(recipientId)).thenReturn(notifications);

            // When
            List<NotificationView> result = queryService.findByRecipient(recipientId);

            // Then
            assertThat(result).hasSize(2);
            assertThat(result).extracting(NotificationView::channel)
                    .containsExactly(NotificationChannel.EMAIL, NotificationChannel.SMS);
        }

        @Test
        @DisplayName("should return empty list when no notifications found")
        void shouldReturnEmptyListWhenNoNotifications() {
            // Given
            String recipientId = "unknown-user";
            when(notificationRepository.findByRecipientId(recipientId)).thenReturn(List.of());

            // When
            List<NotificationView> result = queryService.findByRecipient(recipientId);

            // Then
            assertThat(result).isEmpty();
        }
    }

    @Nested
    @DisplayName("findByStatus() method tests")
    class FindByStatusTests {

        @Test
        @DisplayName("should return notifications with specified status")
        void shouldReturnNotificationsWithStatus() {
            // Given
            NotificationStatus status = NotificationStatus.FAILED;
            List<NotificationAggregate> notifications = List.of(
                    createTestNotification("notif-1", NotificationChannel.EMAIL, status),
                    createTestNotification("notif-2", NotificationChannel.PUSH, status)
            );
            
            when(notificationRepository.findByStatus(status)).thenReturn(notifications);

            // When
            List<NotificationView> result = queryService.findByStatus(status);

            // Then
            assertThat(result).hasSize(2);
            assertThat(result).allMatch(v -> v.status() == NotificationStatus.FAILED);
        }

        @Test
        @DisplayName("should correctly map notification details to view")
        void shouldCorrectlyMapNotificationDetailsToView() {
            // Given
            NotificationAggregate notification = NotificationAggregate.reconstitute(
                    NotificationId.of("notif-123"),
                    NotificationChannel.SMS,
                    RecipientId.of("user-456"),
                    "+1234567890",
                    new NotificationContent("SMS Alert", "Your code is 1234", null),
                    NotificationStatus.DELIVERED,
                    NotificationPriority.HIGH,
                    "ext-msg-789",
                    2,
                    "Previous retry failed",
                    null,
                    Instant.now().minus(10, ChronoUnit.MINUTES),
                    Instant.now().minus(5, ChronoUnit.MINUTES),
                    Instant.now().minus(15, ChronoUnit.MINUTES),
                    Instant.now(),
                    null
            );
            
            when(notificationRepository.findByStatus(NotificationStatus.DELIVERED))
                    .thenReturn(List.of(notification));

            // When
            List<NotificationView> result = queryService.findByStatus(NotificationStatus.DELIVERED);

            // Then
            assertThat(result).hasSize(1);
            NotificationView view = result.get(0);
            assertThat(view.id()).isEqualTo("notif-123");
            assertThat(view.channel()).isEqualTo(NotificationChannel.SMS);
            assertThat(view.recipientAddress()).isEqualTo("+1234567890");
            assertThat(view.retryCount()).isEqualTo(2);
            assertThat(view.lastError()).isEqualTo("Previous retry failed");
            assertThat(view.sentAt()).isNotNull();
            assertThat(view.deliveredAt()).isNotNull();
        }
    }

    @Nested
    @DisplayName("getStatistics() method tests")
    class GetStatisticsTests {

        @Test
        @DisplayName("should calculate overall statistics correctly")
        void shouldCalculateOverallStatistics() {
            // Given
            when(notificationRepository.countByStatus(NotificationStatus.PENDING)).thenReturn(10L);
            when(notificationRepository.countByStatus(NotificationStatus.PROCESSING)).thenReturn(5L);
            when(notificationRepository.countByStatus(NotificationStatus.SENT)).thenReturn(50L);
            when(notificationRepository.countByStatus(NotificationStatus.DELIVERED)).thenReturn(30L);
            when(notificationRepository.countByStatus(NotificationStatus.FAILED)).thenReturn(5L);
            when(notificationRepository.findByChannel(any())).thenReturn(List.of());

            // When
            NotificationStatistics stats = queryService.getStatistics();

            // Then
            assertThat(stats.totalCount()).isEqualTo(100L);
            assertThat(stats.pendingCount()).isEqualTo(10L);
            assertThat(stats.sentCount()).isEqualTo(50L);
            assertThat(stats.deliveredCount()).isEqualTo(30L);
            assertThat(stats.failedCount()).isEqualTo(5L);
            // Success rate = (50 + 30) / 100 * 100 = 80%
            assertThat(stats.successRate()).isCloseTo(80.0, within(0.01));
        }

        @Test
        @DisplayName("should handle zero notifications gracefully")
        void shouldHandleZeroNotifications() {
            // Given
            when(notificationRepository.countByStatus(any())).thenReturn(0L);
            when(notificationRepository.findByChannel(any())).thenReturn(List.of());

            // When
            NotificationStatistics stats = queryService.getStatistics();

            // Then
            assertThat(stats.totalCount()).isEqualTo(0L);
            assertThat(stats.successRate()).isEqualTo(0.0);
        }

        @Test
        @DisplayName("should calculate channel statistics")
        void shouldCalculateChannelStatistics() {
            // Given
            when(notificationRepository.countByStatus(any())).thenReturn(0L);
            
            List<NotificationAggregate> emailNotifications = List.of(
                    createTestNotification("e1", NotificationChannel.EMAIL, NotificationStatus.SENT),
                    createTestNotification("e2", NotificationChannel.EMAIL, NotificationStatus.SENT),
                    createTestNotification("e3", NotificationChannel.EMAIL, NotificationStatus.FAILED)
            );
            
            when(notificationRepository.findByChannel(NotificationChannel.EMAIL))
                    .thenReturn(emailNotifications);
            when(notificationRepository.findByChannel(NotificationChannel.SMS))
                    .thenReturn(List.of());
            when(notificationRepository.findByChannel(NotificationChannel.PUSH))
                    .thenReturn(List.of());
            when(notificationRepository.findByChannel(NotificationChannel.ZALO))
                    .thenReturn(List.of());

            // When
            NotificationStatistics stats = queryService.getStatistics();

            // Then
            ChannelStats emailStats = stats.statsByChannel().email();
            assertThat(emailStats.total()).isEqualTo(3L);
            assertThat(emailStats.sent()).isEqualTo(2L);
            assertThat(emailStats.failed()).isEqualTo(1L);
            // Success rate = 2/3 * 100 ≈ 66.67%
            assertThat(emailStats.successRate()).isCloseTo(66.67, within(0.1));
        }
    }

    @Nested
    @DisplayName("getStatistics(from, to) method tests")
    class GetStatisticsWithTimeRangeTests {

        @Test
        @DisplayName("should return statistics for time range")
        void shouldReturnStatisticsForTimeRange() {
            // Given
            Instant from = Instant.now().minus(7, ChronoUnit.DAYS);
            Instant to = Instant.now();
            
            when(notificationRepository.countByStatus(any())).thenReturn(25L);
            when(notificationRepository.findByChannel(any())).thenReturn(List.of());

            // When
            NotificationStatistics stats = queryService.getStatistics(from, to);

            // Then
            assertThat(stats).isNotNull();
            verify(notificationRepository, times(5)).countByStatus(any());
        }
    }

    // Helper method to create test notification
    private NotificationAggregate createTestNotification(
            String id,
            NotificationChannel channel,
            NotificationStatus status
    ) {
        NotificationContent content = new NotificationContent("Test Subject", "Test Body", null);
        return NotificationAggregate.reconstitute(
                NotificationId.of(id),
                channel,
                RecipientId.of("user-123"),
                "user@example.com",
                content,
                status,
                NotificationPriority.NORMAL,
                status == NotificationStatus.SENT || status == NotificationStatus.DELIVERED 
                        ? "ext-" + id : null,
                0,
                status == NotificationStatus.FAILED ? "Error message" : null,
                null,
                status == NotificationStatus.SENT || status == NotificationStatus.DELIVERED 
                        ? Instant.now() : null,
                status == NotificationStatus.DELIVERED ? Instant.now() : null,
                Instant.now(),
                Instant.now(),
                null
        );
    }
}
