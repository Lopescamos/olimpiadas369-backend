package com.olimpiadas369.backend.identidad.domain.model.valueobjects;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CorreoTest {

    @Test
    void normalizaATrimYMinusculas() {
        Correo c = new Correo("  Ana.Perez@Example.COM  ");
        assertEquals("ana.perez@example.com", c.value());
    }

    @Test
    void rechazaFormatoInvalido() {
        assertThrows(IllegalArgumentException.class, () -> new Correo("no-es-un-correo"));
    }

    @Test
    void rechazaNull() {
        assertThrows(NullPointerException.class, () -> new Correo(null));
    }
}
