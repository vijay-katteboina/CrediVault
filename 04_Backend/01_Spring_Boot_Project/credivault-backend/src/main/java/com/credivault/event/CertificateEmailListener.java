package com.credivault.event;

import com.credivault.service.CertificatePdfService;
import com.credivault.service.EmailService;
import com.credivault.service.MailDeliveryException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class CertificateEmailListener {

    private static final Logger logger =
            LoggerFactory.getLogger(CertificateEmailListener.class);

    private final CertificatePdfService certificatePdfService;
    private final EmailService emailService;

    public CertificateEmailListener(
            CertificatePdfService certificatePdfService,
            EmailService emailService) {

        this.certificatePdfService = certificatePdfService;
        this.emailService = emailService;
    }

    /**
     * Sends the generated academic certificate after the
     * credential issuance transaction has successfully committed.
     *
     * Email failure will not roll back credential issuance.
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleCredentialIssued(
            CredentialIssuedEvent event) {

        try {
            // Generate the digitally verified PDF.
            byte[] certificatePdf =
                    certificatePdfService.generateCertificate(
                            event.credentialCode()
                    );

            // Send certificate to the registered student email.
            emailService.sendCertificateEmail(
                    event.recipientEmail(),
                    event.studentName(),
                    event.institutionName(),
                    event.credentialCode(),
                    certificatePdf
            );

        } catch (MailDeliveryException exception) {
            if (exception.getHttpStatus() != null) {
                logger.error(
                        "Certificate email delivery via {} failed with "
                                + "HTTP status {}: {}. Credential issuance "
                                + "remains committed.",
                        exception.getProvider(),
                        exception.getHttpStatus(),
                        exception.getMessage()
                );
            } else {
                logger.error(
                        "Certificate email delivery via {} failed: {}. "
                                + "Credential issuance remains committed.",
                        exception.getProvider(),
                        exception.getMessage()
                );
            }

        } catch (Exception exception) {

            logger.error(
                    "Certificate email preparation failed after credential "
                            + "issuance; issuance remains committed.",
                    exception
            );
        }
    }
}