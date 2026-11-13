package com.olimpiadas369.backend.identidad.infrastructure.hashing.bcrypt;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BcryptPasswordHasherTest {

    private final BcryptPasswordHasher hasher = new BcryptPasswordHasher();

    @Test
    void hashNuncaGuardaLaContraseñaEnTextoPlano() {
        String hash = hasher.hash("mi-clave-temporal");
        assertNotEquals("mi-clave-temporal", hash);
    }

    @Test
    void matchesReconoceLaContraseñaCorrecta() {
        String hash = hasher.hash("mi-clave-temporal");
        assertTrue(hasher.matches("mi-clave-temporal", hash));
    }

    @Test
    void matchesRechazaUnaContraseñaIncorrecta() {
        String hash = hasher.hash("mi-clave-temporal");
        assertFalse(hasher.matches("otra-clave", hash));
    }
}
