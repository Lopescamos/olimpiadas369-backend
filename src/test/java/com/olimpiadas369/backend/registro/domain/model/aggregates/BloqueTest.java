package com.olimpiadas369.backend.registro.domain.model.aggregates;

import com.olimpiadas369.backend.registro.domain.model.commands.CreateBloqueCommand;
import com.olimpiadas369.backend.registro.domain.model.valueobjects.Curso;
import com.olimpiadas369.backend.registro.domain.model.valueobjects.Grado;
import com.olimpiadas369.backend.registro.domain.model.valueobjects.Nivel;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BloqueTest {

    private Bloque nuevoBloque() {
        return new Bloque(new CreateBloqueCommand(1L, Curso.MATEMATICA, Nivel.PRIMARIA, Grado.TERCERO, 10L));
    }

    @Test
    void seBloqueaDesdeLaSeleccionNoDesdeLaSubidaDeFotos() {
        Bloque b = nuevoBloque();
        assertNull(b.getBloqueadoDesde());

        b.bloquearPorSeleccion();

        assertNotNull(b.getBloqueadoDesde());
    }

    @Test
    void bloquearPorSeleccionEsIdempotente() {
        Bloque b = nuevoBloque();
        b.bloquearPorSeleccion();
        var primeraVez = b.getBloqueadoDesde();

        b.bloquearPorSeleccion();

        assertEquals(primeraVez, b.getBloqueadoDesde());
    }

    @Test
    void marcarCompletadoRegistraQuienYCuando() {
        Bloque b = nuevoBloque();

        b.marcarCompletado(99L);

        assertTrue(b.getCompletado());
        assertEquals(99L, b.getCompletadoPorId());
        assertNotNull(b.getCompletadoEn());
    }
}
