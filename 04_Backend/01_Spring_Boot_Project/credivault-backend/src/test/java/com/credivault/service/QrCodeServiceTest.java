package com.credivault.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import java.io.ByteArrayInputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class QrCodeServiceTest {

    @Test
    void buildsVerificationLinkFromConfiguredBaseUrl() throws Exception {
        QrCodeService service = new QrCodeService();
        ReflectionTestUtils.setField(
                service,
                "frontendUrl",
                "https://verify.example.test/"
        );

        var image = ImageIO.read(new ByteArrayInputStream(
                service.generateVerificationQr("CV-123")
        ));
        BinaryBitmap bitmap = new BinaryBitmap(
                new HybridBinarizer(
                        new BufferedImageLuminanceSource(image)
                )
        );

        assertEquals(
                "https://verify.example.test/verify?code=CV-123",
                new MultiFormatReader().decode(bitmap).getText()
        );
    }
}
