package com.olimpiadas369.backend.imagenes.infrastructure.censor;

import com.olimpiadas369.backend.imagenes.domain.services.CensorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

/**
 * Implementación básica: pinta rectángulos negros sobre coordenadas fijas conocidas de la ficha
 * (zona del DNI y zona del celular). Las coordenadas exactas se ajustan contra la plantilla real.
 *
 * <p><strong>Sin calibrar todavía</strong> — los porcentajes abajo son un placeholder: no hay en
 * el repo ninguna foto/escaneo/diseño de la ficha física con medidas reales contra el cual
 * calibrarlos (ver ADR-008 y `feature/calibracion-censura-ficha` en `state/estado-imagenes.md`).
 * No asumir que el DNI/celular queda cubierto en producción hasta que esto se calibre.
 */
@Service
public class CoordenadaFijaCensorService implements CensorService {

    private static final Logger log = LoggerFactory.getLogger(CoordenadaFijaCensorService.class);

    // TODO: calibrar contra la plantilla real de la ficha (porcentajes del alto/ancho).
    // Placeholder sin verificar — ver nota de clase.
    private static final double DNI_X_PCT = 0.06, DNI_Y_PCT = 0.10, DNI_W_PCT = 0.30, DNI_H_PCT = 0.05;
    private static final double CEL_X_PCT = 0.60, CEL_Y_PCT = 0.10, CEL_W_PCT = 0.30, CEL_H_PCT = 0.05;

    public CoordenadaFijaCensorService() {
        log.warn("CoordenadaFijaCensorService usa coordenadas de censura SIN CALIBRAR contra la " +
                "plantilla real de la ficha. No hay garantía de que el DNI/celular queden " +
                "cubiertos. Ver state/estado-imagenes.md.");
    }

    @Override
    public byte[] censurar(byte[] original, String contentType) {
        try {
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(original));
            if (img == null) return original;
            Graphics2D g = img.createGraphics();
            try {
                g.setColor(Color.BLACK);
                g.fillRect(pct(img.getWidth(), DNI_X_PCT), pct(img.getHeight(), DNI_Y_PCT),
                        pct(img.getWidth(), DNI_W_PCT), pct(img.getHeight(), DNI_H_PCT));
                g.fillRect(pct(img.getWidth(), CEL_X_PCT), pct(img.getHeight(), CEL_Y_PCT),
                        pct(img.getWidth(), CEL_W_PCT), pct(img.getHeight(), CEL_H_PCT));
            } finally { g.dispose(); }
            ByteArrayOutputStream out = new ByteArrayOutputStream(original.length);
            String format = contentType != null && contentType.contains("png") ? "png" : "jpg";
            ImageIO.write(img, format, out);
            return out.toByteArray();
        } catch (Exception e) { return original; }
    }

    private static int pct(int size, double pct) { return (int) Math.round(size * pct); }
}
