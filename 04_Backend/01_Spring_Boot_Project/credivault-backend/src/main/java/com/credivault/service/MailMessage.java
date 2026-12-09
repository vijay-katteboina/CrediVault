package com.credivault.service;

public record MailMessage(
        String recipient,
        String subject,
        String htmlContent,
        Attachment attachment) {

    public record Attachment(
            String fileName,
            String contentType,
            byte[] content) {
    }
}
