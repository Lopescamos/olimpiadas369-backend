package com.olimpiadas369.backend.registro.domain.services;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class NormalizadorTest {

    @Test
    void quitaTildesYPasaAMinusculas() {
        assertEquals("colegio nacional", Normalizador.normalizar("Colegio Nácional"));
    }

    @Test
    void colapsaEspaciosMultiplesYRecortaBordes() {
        assertEquals("ana maria perez", Normalizador.normalizar("  Ana   María   Pérez  "));
    }

    @Test
    void nullDaNull() {
        assertNull(Normalizador.normalizar(null));
    }
}
