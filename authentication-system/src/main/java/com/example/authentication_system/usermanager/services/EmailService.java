package com.example.authentication_system.usermanager.services;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String from;

    @Value("${app.reset-token.expiry-minutes}")
    private int expiryMinutes;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Async
    public void sendPasswordResetEmail(String to, String resetLink) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");

            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject("Reset your password");
            helper.setText(buildHtml(resetLink), true);

            mailSender.send(message);
        } catch (MessagingException | RuntimeException e) {
            // Log only; never expose failures to the caller (prevents email enumeration)
            log.error("Failed to send password reset email", e);
        }
    }

    private String buildHtml(String link) {
        return """
            <div style="font-family:Arial,sans-serif;max-width:480px;margin:auto">
              <h2>Reset your password</h2>
              <p>We received a request to reset your password. Click the button below to choose a new one.</p>
              <p style="margin:24px 0">
                <a href="%s" style="background:#2563eb;color:#fff;padding:12px 20px;
                   text-decoration:none;border-radius:6px">Reset password</a>
              </p>
              <p>This link expires in %d minutes and can only be used once.</p>
              <p style="color:#666;font-size:13px">If you didn't request this, you can safely ignore this email.</p>
              <p style="color:#666;font-size:13px">Or paste this link into your browser:<br>%s</p>
            </div>
            """.formatted(link, expiryMinutes, link);
    }
}
