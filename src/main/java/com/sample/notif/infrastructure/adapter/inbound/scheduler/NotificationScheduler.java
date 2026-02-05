package com.sample.notif.infrastructure.adapter.inbound.scheduler;

import com.sample.notif.application.port.inbound.ManageNotificationUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * Scheduled task for processing notifications.
 * Handles pending and scheduled notification processing.
 * 
 * Configured via @ConditionalOnProperty in FeatureAutoConfiguration.
 */
public class NotificationScheduler {
    
    private static final Logger log = LoggerFactory.getLogger(NotificationScheduler.class);
    
    private final ManageNotificationUseCase manageUseCase;
    private final int batchSize;
    
    public NotificationScheduler(ManageNotificationUseCase manageUseCase, int batchSize) {
        this.manageUseCase = manageUseCase;
        this.batchSize = batchSize;
    }
    
    /**
     * Process pending notifications every 5 seconds.
     */
    @Scheduled(fixedDelayString = "${notification.scheduler.pending-delay:5000}")
    public void processPendingNotifications() {
        log.debug("Processing pending notifications...");
        
        try {
            var result = manageUseCase.processPending(batchSize);
            
            if (result.processed() > 0) {
                log.info("Processed {} pending notifications: {} succeeded, {} failed in {}ms",
                    result.processed(), result.succeeded(), result.failed(), result.durationMs());
            }
        } catch (Exception e) {
            log.error("Error processing pending notifications", e);
        }
    }
    
    /**
     * Process scheduled notifications every minute.
     */
    @Scheduled(fixedDelayString = "${notification.scheduler.scheduled-delay:60000}")
    public void processScheduledNotifications() {
        log.debug("Processing scheduled notifications...");
        
        try {
            var result = manageUseCase.processScheduled();
            
            if (result.processed() > 0) {
                log.info("Processed {} scheduled notifications: {} succeeded, {} failed in {}ms",
                    result.processed(), result.succeeded(), result.failed(), result.durationMs());
            }
        } catch (Exception e) {
            log.error("Error processing scheduled notifications", e);
        }
    }
}
