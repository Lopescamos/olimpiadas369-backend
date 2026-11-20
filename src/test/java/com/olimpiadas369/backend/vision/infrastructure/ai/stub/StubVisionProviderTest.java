package com.olimpiadas369.backend.vision.infrastructure.ai.stub;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StubVisionProviderTest {

    @Test
    void devuelveUnResultadoFijoSinLlamarANingunaApiExterna() {
        var provider = new StubVisionProvider();

        var resultado = provider.extraerDesdeUrl("https://cualquier-url");

        assertNotNull(resultado);
        assertTrue(resultado.respuestas().isEmpty());
    }
}
