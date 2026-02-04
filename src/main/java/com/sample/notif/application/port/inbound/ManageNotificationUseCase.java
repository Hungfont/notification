package com.sample.notif.application.port.inbound;

/**
 * Primary/Driving Port for managing notification lifecycle.
 */
public interface ManageNotificationUseCase {
    
    /**
     * Cancel a pending notification.
     * @param notificationId The notification ID
     * @return The result of the operation
     */
    CancelResult cancel(String notificationId);
    
    /**
     * Retry a failed notification.
     * @param notificationId The notification ID
     * @return The result of the operation
     */
    RetryResult retry(String notificationId);
    
    /**
     * Process pending notifications.
     * This is typically called by a scheduler.
     * @param batchSize Maximum number to process
     * @return Processing result
     */
    ProcessResult processPending(int batchSize);
    
    /**
     * Process scheduled notifications that are due.
     * @return Processing result
     */
    ProcessResult processScheduled();
    
    // Results
    
    record CancelResult(
        boolean success,
        String notificationId,
        String message
    ) {
        public static CancelResult success(String notificationId) {
            return new CancelResult(true, notificationId, "Notification cancelled");
        }
        
        public static CancelResult failure(String notificationId, String message) {
            return new CancelResult(false, notificationId, message);
        }
    }
    
    record RetryResult(
        boolean success,
        String notificationId,
        String message,
        int newRetryCount
    ) {
        public static RetryResult success(String notificationId, int retryCount) {
            return new RetryResult(true, notificationId, "Retry scheduled", retryCount);
        }
        
        public static RetryResult failure(String notificationId, String message) {
            return new RetryResult(false, notificationId, message, -1);
        }
    }
    
    record ProcessResult(
        int processed,
        int succeeded,
        int failed,
        long durationMs
    ) {}
}
