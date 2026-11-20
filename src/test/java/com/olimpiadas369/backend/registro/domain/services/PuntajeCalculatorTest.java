package com.olimpiadas369.backend.registro.domain.services;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PuntajeCalculatorTest {

    @Test
    void correctasSumanVeintePuntosCadaUna() {
        assertEquals(40, PuntajeCalculator.calcular(2, 0));
    }

    @Test
    void incorrectasRestanUnPuntoCadaUna() {
        assertEquals(-3, PuntajeCalculator.calcular(0, 3));
    }

    @Test
    void enBlancoNiSumaNiResta() {
        // 20 preguntas, 5 correctas, 3 incorrectas, 12 en blanco (neutral, no entra a la fórmula)
        assertEquals(97, PuntajeCalculator.calcular(5, 3));
    }

    @Test
    void sinRespuestasDaCero() {
        assertEquals(0, PuntajeCalculator.calcular(0, 0));
    }
}
