package com.credivault.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Flow;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import tools.jackson.databind.ObjectMapper;

class BrevoMailProviderTest {

    @Test
    void sendsBrevoRequestWithApiKeyTimeoutAndBase64Attachment()
            throws Exception {

        HttpClient httpClient = mock(HttpClient.class);
        @SuppressWarnings("unchecked")
        HttpResponse<Void> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(201);
        when(httpClient.send(
                any(HttpRequest.class),
                any(HttpResponse.BodyHandler.class)
        )).thenReturn(response);

        byte[] pdf = "%PDF-test".getBytes(StandardCharsets.UTF_8);
        BrevoMailProvider provider = new BrevoMailProvider(
                httpClient,
                new ObjectMapper(),
                "test-api-key",
                "verified@example.test"
        );

        provider.send(new MailMessage(
                "student@example.test",
                "Your certificate",
                "<p>Attached</p>",
                new MailMessage.Attachment(
                        "certificate.pdf",
                        "application/pdf",
                        pdf
                )
        ));

        ArgumentCaptor<HttpRequest> requestCaptor =
                ArgumentCaptor.forClass(HttpRequest.class);
        verify(httpClient).send(
                requestCaptor.capture(),
                any(HttpResponse.BodyHandler.class)
        );

        HttpRequest request = requestCaptor.getValue();
        assertEquals(
                URI.create("https://api.brevo.com/v3/smtp/email"),
                request.uri()
        );
        assertEquals(
                "test-api-key",
                request.headers().firstValue("api-key").orElseThrow()
        );
        assertEquals(Duration.ofSeconds(10), request.timeout().orElseThrow());

        String requestBody = readBody(request);
        assertTrue(requestBody.contains("certificate.pdf"));
        assertTrue(requestBody.contains(
                java.util.Base64.getEncoder().encodeToString(pdf)
        ));
    }

    @Test
    void reportsBrevoHttpStatusWithoutIncludingResponseBody() throws Exception {
        HttpClient httpClient = mock(HttpClient.class);
        @SuppressWarnings("unchecked")
        HttpResponse<Void> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(401);
        when(httpClient.send(
                any(HttpRequest.class),
                any(HttpResponse.BodyHandler.class)
        )).thenReturn(response);

        BrevoMailProvider provider = new BrevoMailProvider(
                httpClient,
                new ObjectMapper(),
                "test-api-key",
                "verified@example.test"
        );

        MailDeliveryException exception = assertThrows(
                MailDeliveryException.class,
                () -> provider.send(new MailMessage(
                        "student@example.test",
                        "Subject",
                        "<p>Body</p>",
                        null
                ))
        );

        assertEquals(401, exception.getHttpStatus());
        assertEquals("brevo", exception.getProvider());
    }

    private String readBody(HttpRequest request) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        CountDownLatch completed = new CountDownLatch(1);

        request.bodyPublisher().orElseThrow().subscribe(
                new Flow.Subscriber<>() {
                    @Override
                    public void onSubscribe(Flow.Subscription subscription) {
                        subscription.request(Long.MAX_VALUE);
                    }

                    @Override
                    public void onNext(ByteBuffer item) {
                        byte[] bytes = new byte[item.remaining()];
                        item.get(bytes);
                        output.write(bytes, 0, bytes.length);
                    }

                    @Override
                    public void onError(Throwable throwable) {
                        completed.countDown();
                    }

                    @Override
                    public void onComplete() {
                        completed.countDown();
                    }
                }
        );

        assertTrue(completed.await(2, TimeUnit.SECONDS));
        return output.toString(StandardCharsets.UTF_8);
    }
}
