package com.legacyloop.auth.service.impl;

import com.legacyloop.auth.enums.OtpPurpose;
import com.legacyloop.auth.service.EmailService;
import com.legacyloop.common.constant.AppConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Async so a slow SMTP server never delays a registration response.
 *
 * <p>When {@code legacyloop.mail.enabled=false} (the default in dev) the message is logged
 * instead of sent - which also means the OTP is visible in the console during development
 * without needing a real mailbox.</p>
 */
@Slf4j
@Service
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;
    private final boolean enabled;
    private final String from;

    public EmailServiceImpl(JavaMailSender mailSender,
                            @Value("${legacyloop.mail.enabled:false}") boolean enabled,
                            @Value("${legacyloop.mail.from:noreply@legacyloop.in}") String from) {
        this.mailSender = mailSender;
        this.enabled = enabled;
        this.from = from;
    }

    @Override
    @Async("mailExecutor")
    public void sendOtp(String to, String fullName, String code, OtpPurpose purpose) {
        String subject = purpose == OtpPurpose.EMAIL_VERIFICATION
                ? "Verify your LegacyLoop account"
                : "Reset your LegacyLoop password";
        String body = """
                Hi %s,

                Your one-time code is: %s

                It expires in %d minutes. If you did not request this, ignore this email.

                - LegacyLoop
                """.formatted(fullName, code, AppConstants.OTP_VALIDITY_MINUTES);
        send(to, subject, body, "OTP " + code);
    }

    @Override
    @Async("mailExecutor")
    public void sendAccountApproved(String to, String fullName) {
        String body = """
                Hi %s,

                Your LegacyLoop account has been approved. You can now sign in.

                - LegacyLoop
                """.formatted(fullName);
        send(to, "Your LegacyLoop account is approved", body, "approval");
    }

    @Override
    @Async("mailExecutor")
    public void sendPremiumActivated(String to, String fullName, Instant until) {
        String body = """
                Hi %s,

                Premium is active on your account until %s. The AI resume builder and tailored
                resume variants are now unlocked.

                - LegacyLoop
                """.formatted(fullName, until);
        send(to, "LegacyLoop Premium activated", body, "premium");
    }

    private void send(String to, String subject, String body, String devHint) {
        if (!enabled) {
            log.info("[MAIL DISABLED] to={} subject='{}' {}", to, subject, devHint);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            log.info("Sent '{}' to {}", subject, to);
        } catch (Exception ex) {
            // Never propagate: a failed email must not roll back a registration.
            log.error("Failed to send '{}' to {}", subject, to, ex);
        }
    }
}
