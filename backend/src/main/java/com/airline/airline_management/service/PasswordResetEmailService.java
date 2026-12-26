
package com.airline.airline_management.service;

import jakarta.mail.internet.MimeMessage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class PasswordResetEmailService {

    private static final Logger logger =
            LoggerFactory.getLogger(PasswordResetEmailService.class);

    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String senderEmail;

    @Value("${app.mail.sender-name}")
    private String senderName;

    @Value("${app.frontend.url:http://localhost:5173}")
    private String frontendUrl;

    public PasswordResetEmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendResetEmail(String email, String token) {

        try {
            MimeMessage message = mailSender.createMimeMessage();

            MimeMessageHelper helper = new MimeMessageHelper(
                    message,
                    true,
                    "UTF-8"
            );

            String resetLink = frontendUrl
                    + "/reset-password?token="
                    + token;

            helper.setFrom(senderEmail, senderName);
            helper.setTo(email);

            helper.setSubject("Reset Your SkyWings Account Password");

            String emailBody =
                    "<html>"
                    + "<body style='font-family:Arial,sans-serif;'>"
                    + "<h2 style='color:#142d55;'>"
                    + "SkyWings Password Reset"
                    + "</h2>"
                    + "<p>We received a request to reset your password.</p>"
                    + "<p>Click the button below to create a new password:</p>"
                    + "<p style='margin:30px 0;'>"
                    + "<a href='" + resetLink + "' "
                    + "style='background:#142d55;color:white;"
                    + "padding:12px 24px;text-decoration:none;"
                    + "border-radius:8px;'>"
                    + "Reset Password"
                    + "</a></p>"
                    + "<p>This link expires in 15 minutes "
                    + "and can only be used once.</p>"
                    + "<p>If you did not request a password reset, "
                    + "please ignore this email.</p>"
                    + "<p>Regards,<br>SkyWings Airlines</p>"
                    + "</body></html>";

            helper.setText(emailBody, true);

            mailSender.send(message);

            logger.info("Password reset email sent successfully.");

        } catch (Exception exception) {
            logger.error(
                    "Failed to send password reset email.",
                    exception
            );
        }
    }
}
