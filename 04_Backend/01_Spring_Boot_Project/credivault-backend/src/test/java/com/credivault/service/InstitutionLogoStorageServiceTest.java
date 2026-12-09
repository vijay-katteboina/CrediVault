package com.credivault.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

class InstitutionLogoStorageServiceTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void storesValidPngBytesAndKeepsTheRelativePath() throws Exception {
        byte[] imageBytes = createImage("png");
        InstitutionLogoStorageService service =
                new InstitutionLogoStorageService(
                        temporaryDirectory.toString()
                );

        var storedLogo = service.storeLogo(new MockMultipartFile(
                "file",
                "logo.png",
                "image/png",
                imageBytes
        ));

        assertArrayEquals(imageBytes, storedLogo.bytes());
        assertTrue(storedLogo.path().startsWith("institution-logos/"));
        assertTrue(Files.exists(temporaryDirectory.resolve(storedLogo.path())));
    }

    @Test
    void rejectsNonPngAndNonJpgImages() throws Exception {
        InstitutionLogoStorageService service =
                new InstitutionLogoStorageService(
                        temporaryDirectory.toString()
                );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.storeLogo(new MockMultipartFile(
                        "file",
                        "logo.bmp",
                        "image/bmp",
                        createImage("bmp")
                ))
        );

        assertEquals(400, exception.getStatusCode().value());
    }

    @Test
    void rejectsLogoLargerThanOneMegabyte() {
        InstitutionLogoStorageService service =
                new InstitutionLogoStorageService(
                        temporaryDirectory.toString()
                );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.storeLogo(new MockMultipartFile(
                        "file",
                        "large.png",
                        "image/png",
                        new byte[1024 * 1024 + 1]
                ))
        );

        assertEquals(400, exception.getStatusCode().value());
    }

    private byte[] createImage(String format) throws Exception {
        BufferedImage image = new BufferedImage(
                2,
                2,
                BufferedImage.TYPE_INT_RGB
        );
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, format, output);
        return output.toByteArray();
    }
}
