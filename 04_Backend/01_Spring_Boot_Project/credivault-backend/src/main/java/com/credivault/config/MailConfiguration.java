package com.credivault.config;

import com.credivault.service.BrevoMailProvider;
import com.credivault.service.MailProvider;
import com.credivault.service.SmtpMailProvider;

import java.net.http.HttpClient;
import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.mail.javamail.JavaMailSender;

import tools.jackson.databind.ObjectMapper;

@Configuration
public class MailConfiguration {

    private static final Logger logger =
            LoggerFactory.getLogger(MailConfiguration.class);

    @Value("${credivault.mail.provider:smtp}")
    private String provider;

    @Value("${credivault.mail.brevo.api-key:}")
    private String brevoApiKey;

    @Value("${credivault.mail.from:}")
    private String sender;

    @Bean
    @ConditionalOnProperty(
            name = "credivault.mail.provider",
            havingValue = "smtp",
            matchIfMissing = true
    )
    public MailProvider smtpMailProvider(JavaMailSender mailSender) {
        return new SmtpMailProvider(mailSender, sender);
    }

    @Bean
    @ConditionalOnProperty(
            name = "credivault.mail.provider",
            havingValue = "brevo"
    )
    public MailProvider brevoMailProvider(ObjectMapper objectMapper) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        return new BrevoMailProvider(
                httpClient,
                objectMapper,
                brevoApiKey,
                sender
        );
    }

    @EventListener(ApplicationReadyEvent.class)
    public void warnForMissingMailConfiguration() {
        if ("brevo".equalsIgnoreCase(provider)) {
            if (brevoApiKey.isBlank()) {
                logger.warn(
                        "Brevo is selected but BREVO_API_KEY is not configured."
                );
            }
            if (sender.isBlank()) {
                logger.warn(
                        "Mail delivery is configured without MAIL_FROM."
                );
            }
        } else if (sender.isBlank()) {
            logger.warn(
                    "SMTP mail delivery is configured without MAIL_FROM."
            );
        }
    }
}
