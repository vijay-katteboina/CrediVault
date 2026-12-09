package com.credivault.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.credivault.entity.Credential;
import com.credivault.entity.Institution;
import com.credivault.entity.Student;
import com.credivault.entity.User;
import com.credivault.repository.CredentialRepository;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import javax.imageio.ImageIO;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.ObjectMapper;

class CertificatePdfServiceTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void generatesPdfWhenInstitutionLogoIsMissing() throws Exception {
        CredentialRepository credentialRepository =
                mock(CredentialRepository.class);
        HashService hashService = mock(HashService.class);
        DigitalSignatureService signatureService =
                mock(DigitalSignatureService.class);
        QrCodeService qrCodeService = mock(QrCodeService.class);
        RevocationService revocationService =
                mock(RevocationService.class);
        ObjectMapper objectMapper = new ObjectMapper();

        Institution institution = new Institution();
        institution.setInstitutionName("Example University");
        institution.setInstitutionAddress("1 Campus Road");
        institution.setStatus("ACTIVE");
        institution.setPublicKey("test-public-key");
        institution.setLogoPath("institution-logos/missing.png");
        institution.setLogoBytes(null);

        User user = new User();
        user.setFullName("Student Name");

        Student student = new Student();
        student.setStudentNumber("S-100");
        student.setUser(user);

        Credential credential = new Credential();
        credential.setCredentialId(1L);
        credential.setCredentialCode("CV-TEST-100");
        credential.setStatus("ACTIVE");
        credential.setInstitution(institution);
        credential.setStudent(student);
        credential.setIssuedAt(LocalDateTime.now());
        credential.setDataHash("verified-hash");
        credential.setDigitalSignature("verified-signature");
        credential.setCredentialData(Map.of(
                "degree", "Bachelor of Science",
                "course", "Computer Science",
                "academicYear", "2025"
        ));

        when(credentialRepository.findByCredentialCode(anyString()))
                .thenReturn(Optional.of(credential));
        when(revocationService.findByCredentialId(1L))
                .thenReturn(Optional.empty());
        when(hashService.sha256(anyString())).thenReturn("verified-hash");
        when(signatureService.verify(
                anyString(),
                anyString(),
                anyString()
        )).thenReturn(true);
        when(qrCodeService.generateVerificationQr(anyString()))
                .thenReturn(createQrPng());

        CertificatePdfService service = new CertificatePdfService(
                credentialRepository,
                hashService,
                signatureService,
                qrCodeService,
                objectMapper,
                revocationService,
                temporaryDirectory.toString()
        );

        byte[] pdf = service.generateCertificate("CV-TEST-100");

        assertTrue(pdf.length > 0);
        try (PDDocument document = Loader.loadPDF(pdf)) {
            assertEquals(1, document.getNumberOfPages());
        }
    }

    private byte[] createQrPng() throws Exception {
        BufferedImage image = new BufferedImage(
                2,
                2,
                BufferedImage.TYPE_INT_RGB
        );
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }
}
