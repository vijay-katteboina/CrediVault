package com.credivault.event;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.credivault.service.EmailService;
import org.junit.jupiter.api.Test;

class PasswordResetEmailListenerTest {

    @Test
    void buildsResetLinkFromConfiguredFrontendBaseUrl() {
        EmailService emailService = mock(EmailService.class);
        PasswordResetEmailListener listener =
                new PasswordResetEmailListener(
                        emailService,
                        "https://frontend.example.test/"
                );

        listener.handlePasswordResetRequested(
                new PasswordResetEmailEvent(
                        "student@example.test",
                        "token/with+reserved"
                )
        );

        verify(emailService).sendPasswordResetEmail(
                "student@example.test",
                "https://frontend.example.test/reset-password"
                        + "?token=token%2Fwith%2Breserved"
        );
    }
}
