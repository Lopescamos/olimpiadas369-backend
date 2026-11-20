package com.olimpiadas369.backend.imagenes.domain.model.aggregates;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ImagenTest {

    @Test
    void seCreaSinVersionCensuradaNiReemplazo() {
        Imagen img = new Imagen(1L, 1, "lotes/1/original/a", 100L, "hash");

        assertNull(img.getStoragePathCensurada());
        assertNull(img.getReemplazaImagenId());
    }

    @Test
    void registrarCensuradaGuardaElPath() {
        Imagen img = new Imagen(1L, 1, "lotes/1/original/a", 100L, "hash");

        img.registrarCensurada("lotes/1/original/a_censurada");

        assertEquals("lotes/1/original/a_censurada", img.getStoragePathCensurada());
    }

    @Test
    void marcarComoReemplazoDeGuardaElIdOriginal() {
        Imagen img = new Imagen(1L, 1, "lotes/1/original/b", 100L, "hash2");

        img.marcarComoReemplazoDe(7L);

        assertEquals(7L, img.getReemplazaImagenId());
    }
}
