-- Sample Data for Development/Testing

-- Sample Templates
INSERT INTO notification_templates (id, code, name, description, channel, subject, body_template, locale, active, created_at, updated_at)
VALUES 
    ('tpl-001', 'welcome-email', 'Welcome Email', 'Welcome email for new users', 'email', 
     'Welcome to ${appName}!', 
     '<html><body><h1>Welcome, ${userName}!</h1><p>Thank you for joining ${appName}. We are excited to have you on board.</p><p>Best regards,<br/>The ${appName} Team</p></body></html>',
     'en', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    
    ('tpl-002', 'password-reset', 'Password Reset', 'Password reset email', 'email',
     'Reset Your Password - ${appName}',
     '<html><body><h1>Password Reset Request</h1><p>Hi ${userName},</p><p>Click the link below to reset your password:</p><p><a href="${resetLink}">${resetLink}</a></p><p>This link expires in ${expiryHours} hours.</p></body></html>',
     'en', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    
    ('tpl-003', 'order-confirmation', 'Order Confirmation', 'Order confirmation email', 'email',
     'Order Confirmation #${orderId}',
     '<html><body><h1>Order Confirmed!</h1><p>Hi ${userName},</p><p>Your order #${orderId} has been confirmed.</p><p>Total: ${orderTotal}</p><p>Estimated delivery: ${deliveryDate}</p></body></html>',
     'en', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    
    ('tpl-004', 'otp-sms', 'OTP SMS', 'One-time password SMS', 'sms',
     NULL,
     'Your ${appName} verification code is: ${otpCode}. Valid for ${validMinutes} minutes. Do not share this code.',
     'en', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    
    ('tpl-005', 'welcome-email-vi', 'Welcome Email Vietnamese', 'Welcome email in Vietnamese', 'email',
     'Chào mừng đến với ${appName}!',
     '<html><body><h1>Xin chào, ${userName}!</h1><p>Cảm ơn bạn đã tham gia ${appName}. Chúng tôi rất vui khi có bạn.</p><p>Trân trọng,<br/>Đội ngũ ${appName}</p></body></html>',
     'vi', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
