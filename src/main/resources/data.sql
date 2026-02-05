-- ====================================
-- Sample Data for Development/Testing
-- ====================================

-- ====================================
-- System Configuration (Runtime Config)
-- ====================================
INSERT INTO notification_config (id, config_key, config_value, description, active, created_at) VALUES
    (UUID(), 'notification.ratelimit.email.limit', '100', 'Email rate limit per hour', true, NOW()),
    (UUID(), 'notification.ratelimit.sms.limit', '50', 'SMS rate limit per hour', true, NOW()),
    (UUID(), 'notification.ratelimit.push.limit', '200', 'Push notification rate limit per hour', true, NOW()),
    (UUID(), 'notification.ratelimit.zalo.limit', '100', 'Zalo rate limit per hour', true, NOW()),
    (UUID(), 'notification.sender.smtp.enabled', 'true', 'Enable SMTP sender', true, NOW()),
    (UUID(), 'notification.feature.rest-api.enabled', 'true', 'Enable REST API', true, NOW());

-- ====================================
-- Notification Templates
-- ====================================
-- Email Templates
INSERT INTO notification_templates (id, code, name, description, channel, subject, body_template, locale, engine, active, created_at) VALUES
    (UUID(), 'welcome-email', 'Welcome Email', 'Welcome email for new users', 'EMAIL', 
     'Welcome to ${appName}!', 
     '<html><body><h1>Welcome, ${userName}!</h1><p>Thank you for joining ${appName}. We are excited to have you on board.</p><p>Best regards,<br/>The ${appName} Team</p></body></html>',
     'en', 'thymeleaf', true, NOW()),
    
    (UUID(), 'welcome-email-vi', 'Welcome Email Vietnamese', 'Welcome email in Vietnamese', 'EMAIL',
     'Chào mừng đến với ${appName}!',
     '<html><body><h1>Xin chào, ${userName}!</h1><p>Cảm ơn bạn đã tham gia ${appName}. Chúng tôi rất vui khi có bạn.</p><p>Trân trọng,<br/>Đội ngũ ${appName}</p></body></html>',
     'vi', 'thymeleaf', true, NOW()),
    
    (UUID(), 'password-reset', 'Password Reset', 'Password reset email', 'EMAIL',
     'Reset Your Password - ${appName}',
     '<html><body><h1>Password Reset Request</h1><p>Hi ${userName},</p><p>Click the link below to reset your password:</p><p><a href="${resetLink}">${resetLink}</a></p><p>This link expires in ${expiryHours} hours.</p><p>If you did not request this, please ignore this email.</p></body></html>',
     'en', 'thymeleaf', true, NOW()),
    
    (UUID(), 'order-confirmation', 'Order Confirmation', 'Order confirmation email', 'EMAIL',
     'Order Confirmation #${orderId}',
     '<html><body><h1>Order Confirmed!</h1><p>Hi ${userName},</p><p>Your order #${orderId} has been confirmed.</p><p><strong>Total:</strong> ${orderTotal}</p><p><strong>Estimated delivery:</strong> ${deliveryDate}</p><p>Thank you for your purchase!</p></body></html>',
     'en', 'thymeleaf', true, NOW()),
    
    (UUID(), 'order-shipped', 'Order Shipped', 'Order shipping notification', 'EMAIL',
     'Your Order #${orderId} Has Shipped!',
     '<html><body><h1>Order Shipped!</h1><p>Hi ${userName},</p><p>Great news! Your order #${orderId} has been shipped.</p><p><strong>Tracking Number:</strong> ${trackingNumber}</p><p><strong>Carrier:</strong> ${carrier}</p></body></html>',
     'en', 'thymeleaf', true, NOW());

-- SMS Templates
INSERT INTO notification_templates (id, code, name, description, channel, subject, body_template, locale, engine, active, created_at) VALUES
    (UUID(), 'otp-sms', 'OTP SMS', 'One-time password SMS', 'SMS',
     NULL,
     'Your ${appName} verification code is: ${otpCode}. Valid for ${validMinutes} minutes. Do not share this code.',
     'en', 'thymeleaf', true, NOW()),
    
    (UUID(), 'order-status-sms', 'Order Status SMS', 'Order status update via SMS', 'SMS',
     NULL,
     'Your order #${orderId} status: ${status}. Track at: ${trackingUrl}',
     'en', 'thymeleaf', true, NOW()),
    
    (UUID(), 'appointment-reminder', 'Appointment Reminder', 'Appointment reminder SMS', 'SMS',
     NULL,
     'Reminder: You have an appointment on ${appointmentDate} at ${appointmentTime}. Location: ${location}. Reply CONFIRM to confirm.',
     'en', 'thymeleaf', true, NOW());

-- Push Notification Templates
INSERT INTO notification_templates (id, code, name, description, channel, subject, body_template, locale, engine, active, created_at) VALUES
    (UUID(), 'new-message-push', 'New Message Push', 'New message push notification', 'PUSH',
     'New message from ${senderName}',
     '${messagePreview}',
     'en', 'thymeleaf', true, NOW()),
    
    (UUID(), 'promotion-push', 'Promotion Push', 'Promotional push notification', 'PUSH',
     '${promotionTitle}',
     '${promotionMessage}. Tap to view details.',
     'en', 'thymeleaf', true, NOW());

-- Zalo Templates
INSERT INTO notification_templates (id, code, name, description, channel, subject, body_template, locale, engine, active, created_at) VALUES
    (UUID(), 'order-zalo', 'Order Notification Zalo', 'Order notification via Zalo', 'ZALO',
     NULL,
     'Đơn hàng #${orderId} của bạn: ${status}. Tổng: ${total}đ. Chi tiết: ${detailUrl}',
     'vi', 'thymeleaf', true, NOW());

-- ====================================
-- Sample Notifications (for testing)
-- ====================================
INSERT INTO notifications (id, channel, recipient_id, recipient_address, subject, body, status, priority, created_at) VALUES
    (UUID(), 'EMAIL', 'user-001', 'test@example.com', 
     'Test Email', 'This is a test notification', 
     'PENDING', 'NORMAL', NOW()),
    
    (UUID(), 'SMS', 'user-002', '+1234567890', 
     NULL, 'Test SMS notification message', 
     'PENDING', 'HIGH', NOW()),
    
    (UUID(), 'EMAIL', 'user-003', 'admin@example.com', 
     'System Alert', 'This is a system alert notification', 
     'SENT', 'URGENT', NOW());
