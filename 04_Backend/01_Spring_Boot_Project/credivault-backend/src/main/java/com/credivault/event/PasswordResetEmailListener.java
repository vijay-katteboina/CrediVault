package com.credivault.event;

import com.credivault.service.EmailService;
import com.credivault.service.MailDeliveryException;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class PasswordResetEmailListener {

    private static final Logger logger =
            LoggerFactory.getLogger(PasswordResetEmailListener.class);

    private final EmailService emailService;
    private final String frontendUrl;

    public PasswordResetEmailListener(
            EmailService emailService,
            @Value("${credivault.frontend.url}") String frontendUrl) {

        this.emailService = emailService;
        this.frontendUrl = frontendUrl;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handlePasswordResetRequested(
            PasswordResetEmailEvent event) {

        String baseUrl = frontendUrl.replaceAll("/+$", "");
        String resetLink = baseUrl
                + "/reset-password?token="
                + URLEncoder.encode(
                        event.rawToken(),
                        StandardCharsets.UTF_8
                );

        try {
            emailService.sendPasswordResetEmail(
                    event.recipientEmail(),
                    resetLink
            );
        } catch (MailDeliveryException exception) {
            if (exception.getHttpStatus() != null) {
                logger.error(
                        "Password-reset email delivery via {} failed "
                                + "with HTTP status {}: {}",
                        exception.getProvider(),
                        exception.getHttpStatus(),
                        exception.getMessage()
                );
            } else {
                logger.error(
                        "Password-reset email delivery via {} failed: {}",
                        exception.getProvider(),
                        exception.getMessage()
                );
            }
        } catch (RuntimeException exception) {
            logger.error(
                    "Password-reset email preparation failed."
            );
        }
    }
}
