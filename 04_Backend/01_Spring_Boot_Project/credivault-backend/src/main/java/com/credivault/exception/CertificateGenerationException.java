package com.credivault.exception;

public class CertificateGenerationException extends RuntimeException {

    public CertificateGenerationException(Throwable cause) {
        super("Certificate generation failed.", cause);
    }
}
