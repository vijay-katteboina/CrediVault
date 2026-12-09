package com.credivault.event;

public record PasswordResetEmailEvent(
        String recipientEmail,
        String rawToken) {
}
