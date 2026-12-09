package com.credivault.service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import tools.jackson.databind.ObjectMapper;

public class BrevoMailProvider implements MailProvider {

    private static final URI EMAIL_ENDPOINT =
            URI.create("https://api.brevo.com/v3/smtp/email");

    private static final Duration REQUEST_TIMEOUT =
            Duration.ofSeconds(10);

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String sender;

    public BrevoMailProvider(
            HttpClient httpClient,
            ObjectMapper objectMapper,
            String apiKey,
            String sender) {

        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.sender = sender;
    }

    @Override
    public void send(MailMessage mail) {
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("sender", Map.of(
                    "email", sender,
                    "name", "CrediVault"
            ));
            payload.put("to", List.of(Map.of(
                    "email", mail.recipient()
            )));
            payload.put("subject", mail.subject());
            payload.put("htmlContent", mail.htmlContent());

            if (mail.attachment() != null) {
                MailMessage.Attachment attachment = mail.attachment();
                payload.put("attachment", List.of(Map.of(
                        "name", attachment.fileName(),
                        "content", Base64.getEncoder()
                                .encodeToString(attachment.content())
                )));
            }

            String json = objectMapper.writeValueAsString(payload);
            HttpRequest request = HttpRequest.newBuilder(EMAIL_ENDPOINT)
                    .timeout(REQUEST_TIMEOUT)
                    .header("api-key", apiKey)
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<Void> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.discarding()
            );

            if (response.statusCode() < 200
                    || response.statusCode() >= 300) {
                throw new MailDeliveryException(
                        name(),
                        response.statusCode(),
                        null
                );
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new MailDeliveryException(name(), null, exception);
        } catch (IOException | RuntimeException exception) {
            if (exception instanceof MailDeliveryException mailException) {
                throw mailException;
            }
            throw new MailDeliveryException(name(), null, exception);
        }
    }

    @Override
    public String name() {
        return "brevo";
    }
}
