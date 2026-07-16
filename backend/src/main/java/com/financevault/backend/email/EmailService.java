package com.financevault.backend.email;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Sends real email when SMTP credentials are configured (spring.mail.username). Otherwise,
 * falls back to logging the message so the app stays fully usable in local development.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final String fromAddress;
    private final boolean configured;

    public EmailService(JavaMailSender mailSender,
                         @Value("${spring.mail.username:}") String mailUsername,
                         @Value("${app.mail.from:}") String fromAddress) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress.isBlank() ? mailUsername : fromAddress;
        this.configured = !mailUsername.isBlank();
    }

    public void sendPasswordResetEmail(String toEmail, String resetLink) {
        String subject = "Reset your FinanceVault password";
        String body = "We received a request to reset your FinanceVault password.\n\n"
                + "Click the link below to choose a new password. This link expires in 30 minutes "
                + "and can only be used once.\n\n"
                + resetLink + "\n\n"
                + "If you didn't request this, you can safely ignore this email.";

        if (!configured) {
            log.warn("SMTP is not configured (spring.mail.username is empty). "
                    + "Password reset link for {}: {}", toEmail, resetLink);
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(toEmail);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
        } catch (MailException ex) {
            log.error("Failed to send password reset email to {}", toEmail, ex);
        }
    }
}
