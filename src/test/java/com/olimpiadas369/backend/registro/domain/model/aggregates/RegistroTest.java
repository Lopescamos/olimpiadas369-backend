package com.olimpiadas369.backend.registro.domain.model.aggregates;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RegistroTest {

    private Registro registroConfirmadoCon(int correctas, int incorrectas) {
        Registro r = new Registro();
        r.setCorrectas((short) correctas);
        r.setIncorrectas((short) incorrectas);
        r.recalcularPuntaje();
        return r;
    }

    @Test
    void recalcularPuntajeAplicaLaFormula() {
        Registro r = registroConfirmadoCon(5, 3);
        assertEquals(5 * 20 - 3 * 1, r.getPuntaje().intValue());
    }

    @Test
    void correccionDeClaveCasoA_unaPreguntaQueEraCorrectaPasaAIncorrecta() {
        Registro r = registroConfirmadoCon(10, 2); // puntaje = 198

        r.ajustarPorCorreccionClave(true, false);

        assertEquals(9, r.getCorrectas().intValue());
        assertEquals(3, r.getIncorrectas().intValue());
        assertEquals(9 * 20 - 3, r.getPuntaje().intValue());
    }

    @Test
    void correccionDeClaveCasoA_unaPreguntaQueEraIncorrectaPasaACorrecta() {
        Registro r = registroConfirmadoCon(10, 2); // puntaje = 198

        r.ajustarPorCorreccionClave(false, true);

        assertEquals(11, r.getCorrectas().intValue());
        assertEquals(1, r.getIncorrectas().intValue());
        assertEquals(11 * 20 - 1, r.getPuntaje().intValue());
    }

    @Test
    void correccionDeClaveCasoA_sinCambioDeEstadoNoAlteraNada() {
        Registro r = registroConfirmadoCon(10, 2);
        int puntajeOriginal = r.getPuntaje();

        r.ajustarPorCorreccionClave(true, true);

        assertEquals(10, r.getCorrectas().intValue());
        assertEquals(2, r.getIncorrectas().intValue());
        assertEquals(puntajeOriginal, r.getPuntaje().intValue());
    }

    @Test
    void correccionDeClaveCasoB_sumaLaBonificacionSinTocarCorrectasEIncorrectas() {
        Registro r = registroConfirmadoCon(10, 2); // puntaje = 198

        r.aplicarBonificacionPreguntaAnulada(1);

        assertEquals(10, r.getCorrectas().intValue());
        assertEquals(2, r.getIncorrectas().intValue());
        assertEquals(199, r.getPuntaje().intValue());
    }

    @Test
    void estaConfirmadoReflejaElEstado() {
        Registro r = new Registro();
        r.confirmar(1L);
        assertEquals(true, r.estaConfirmado());
    }
}
