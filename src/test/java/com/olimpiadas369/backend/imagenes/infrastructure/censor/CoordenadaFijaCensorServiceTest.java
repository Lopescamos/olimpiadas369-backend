package com.olimpiadas369.backend.imagenes.infrastructure.censor;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * No prueba que las coordenadas sean las reales de la ficha (siguen siendo placeholder,
 * ver state/pendientes.md) — prueba el invariante que sí es exigible hoy: que el servicio
 * efectivamente pinta algo encima de la imagen y no la devuelve intacta.
 */
class CoordenadaFijaCensorServiceTest {

    private final CoordenadaFijaCensorService censor = new CoordenadaFijaCensorService();

    private byte[] imagenBlancaDe(int width, int height) throws Exception {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        var g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, width, height);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }

    @Test
    void censurarModificaLaImagenOriginal() throws Exception {
        byte[] original = imagenBlancaDe(1000, 1400);

        byte[] censurada = censor.censurar(original, "image/png");

        assertNotEquals(original.length, 0);
        BufferedImage resultado = ImageIO.read(new ByteArrayInputStream(censurada));
        // Al menos un píxel en la zona de censura del DNI (placeholder) debe quedar negro.
        int pixel = resultado.getRGB(100, 150);
        assertEquals(Color.BLACK.getRGB(), pixel);
    }

    @Test
    void preservaElTamañoDeLaImagen() throws Exception {
        byte[] original = imagenBlancaDe(800, 1200);

        byte[] censurada = censor.censurar(original, "image/jpeg");

        BufferedImage resultado = ImageIO.read(new ByteArrayInputStream(censurada));
        assertEquals(800, resultado.getWidth());
        assertEquals(1200, resultado.getHeight());
    }

    @Test
    void contenidoQueNoEsUnaImagenSeDevuelveSinCambios() {
        byte[] noEsImagen = "esto no es una imagen".getBytes();

        byte[] resultado = censor.censurar(noEsImagen, "image/png");

        assertEquals(noEsImagen, resultado);
    }
}
