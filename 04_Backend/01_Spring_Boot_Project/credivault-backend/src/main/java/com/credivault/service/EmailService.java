package com.credivault.service;

import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final MailProvider mailProvider;

    public EmailService(MailProvider mailProvider) {
        this.mailProvider = mailProvider;
    }

    /**
     * Sends a password reset email.
     */
    public void sendPasswordResetEmail(
            String recipientEmail,
            String resetLink) {

        String emailContent = """
                    <html>
                    <body style="font-family: Arial, sans-serif;
                                 color: #1f2937;">

                        <div style="max-width: 600px;
                                    margin: auto;
                                    padding: 25px;
                                    border: 1px solid #e5e7eb;
                                    border-radius: 10px;">

                            <h2 style="color: #3730a3;">
                                CrediVault
                            </h2>

                            <h3>Password Reset Request</h3>

                            <p>
                                We received a request to reset your
                                CrediVault account password.
                            </p>

                            <p>
                                Click the button below to choose
                                a new password.
                            </p>

                            <a href="%s"
                               style="display: inline-block;
                                      padding: 12px 24px;
                                      background-color: #3730a3;
                                      color: white;
                                      text-decoration: none;
                                      border-radius: 6px;">
                                Reset Password
                            </a>

                            <p>
                                This link expires in 15 minutes
                                and can only be used once.
                            </p>

                            <p>
                                If you did not request this change,
                                you can safely ignore this email.
                            </p>

                            <hr>

                            <small>
                                CrediVault Digital Academic
                                Credential Platform
                            </small>

                        </div>
                    </body>
                    </html>
                    """.formatted(resetLink);

        mailProvider.send(new MailMessage(
                recipientEmail,
                "CrediVault - Password Reset Request",
                emailContent,
                null
        ));
    }

    /**
     * Sends an issued academic certificate as a PDF attachment.
     */
    public void sendCertificateEmail(
            String recipientEmail,
            String studentName,
            String institutionName,
            String credentialCode,
            byte[] certificatePdf) {

        if (certificatePdf == null || certificatePdf.length == 0) {
            throw new IllegalArgumentException(
                    "Certificate PDF cannot be empty"
            );
        }

        String emailContent = """
                    <html>
                    <body style="font-family: Arial, sans-serif;
                                 color: #1f2937;
                                 background-color: #f8fafc;
                                 padding: 20px;">

                        <div style="max-width: 600px;
                                    margin: auto;
                                    padding: 30px;
                                    background-color: white;
                                    border: 1px solid #e5e7eb;
                                    border-radius: 10px;">

                            <h2 style="color: #3730a3;">
                                CrediVault
                            </h2>

                            <h3>Academic Certificate Issued Successfully</h3>

                            <p>Dear %s,</p>

                            <p>
                                Congratulations! Your academic credential
                                has been successfully issued by
                                <strong>%s</strong>.
                            </p>

                            <p>
                                Your certificate is attached to this email
                                as a PDF document.
                            </p>

                            <p>
                                <strong>Credential Code:</strong> %s
                            </p>

                            <p>
                                You can verify the authenticity of your
                                certificate by scanning the QR code
                                printed on it.
                            </p>

                            <p>
                                You can also access your certificate
                                anytime through your CrediVault
                                student wallet.
                            </p>

                            <hr>

                            <small>
                                CrediVault Digital Academic
                                Credential Platform
                            </small>

                        </div>
                    </body>
                    </html>
                    """.formatted(
                    escapeHtml(studentName),
                    escapeHtml(institutionName),
                    escapeHtml(credentialCode)
            );

        String fileName = "CrediVault-Certificate-"
                + credentialCode.replaceAll("[^a-zA-Z0-9_-]", "_")
                + ".pdf";

        mailProvider.send(new MailMessage(
                recipientEmail,
                "CrediVault - Your Academic Certificate",
                emailContent,
                new MailMessage.Attachment(
                        fileName,
                        "application/pdf",
                        certificatePdf
                )
        ));
    }

    /**
     * Escapes dynamic values before inserting them into HTML.
     */
    private String escapeHtml(String value) {

        if (value == null) {
            return "";
        }

        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}