package com.credivault.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;

public class SmtpMailProvider implements MailProvider {

    private final JavaMailSender mailSender;
    private final String sender;

    public SmtpMailProvider(JavaMailSender mailSender, String sender) {
        this.mailSender = mailSender;
        this.sender = sender;
    }

    @Override
    public void send(MailMessage mail) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper =
                    new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(mail.recipient());
            if (sender != null && !sender.isBlank()) {
                helper.setFrom(sender);
            }
            helper.setSubject(mail.subject());
            helper.setText(mail.htmlContent(), true);

            if (mail.attachment() != null) {
                MailMessage.Attachment attachment = mail.attachment();
                helper.addAttachment(
                        attachment.fileName(),
                        new ByteArrayResource(attachment.content()),
                        attachment.contentType()
                );
            }

            mailSender.send(message);
        } catch (MessagingException | MailException exception) {
            throw new MailDeliveryException(name(), null, exception);
        }
    }

    @Override
    public String name() {
        return "smtp";
    }
}
