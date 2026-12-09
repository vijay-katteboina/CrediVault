package com.credivault.service;

public class MailDeliveryException extends RuntimeException {

    private final String provider;
    private final Integer httpStatus;

    public MailDeliveryException(
            String provider,
            Integer httpStatus,
            Throwable cause) {

        super("Mail delivery failed.", cause);
        this.provider = provider;
        this.httpStatus = httpStatus;
    }

    public String getProvider() {
        return provider;
    }

    public Integer getHttpStatus() {
        return httpStatus;
    }
}
