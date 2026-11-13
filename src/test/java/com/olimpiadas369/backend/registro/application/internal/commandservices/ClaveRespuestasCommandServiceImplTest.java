package com.olimpiadas369.backend.registro.application.internal.commandservices;

import com.olimpiadas369.backend.registro.domain.model.aggregates.Bloque;
import com.olimpiadas369.backend.registro.domain.model.aggregates.ClaveRespuestas;
import com.olimpiadas369.backend.registro.domain.model.aggregates.Registro;
import com.olimpiadas369.backend.registro.domain.model.aggregates.RespuestaAlumno;
import com.olimpiadas369.backend.registro.domain.model.commands.AplicarClaveCorreccionCommand;
import com.olimpiadas369.backend.registro.domain.model.commands.CreateBloqueCommand;
import com.olimpiadas369.backend.registro.domain.model.commands.CreateClaveRespuestasCommand;
import com.olimpiadas369.backend.registro.domain.model.entities.ClaveRespuestaDetalle;
import com.olimpiadas369.backend.registro.domain.model.valueobjects.Curso;
import com.olimpiadas369.backend.registro.domain.model.valueobjects.Grado;
import com.olimpiadas369.backend.registro.domain.model.valueobjects.Nivel;
import com.olimpiadas369.backend.registro.domain.model.valueobjects.Opcion;
import com.olimpiadas369.backend.registro.domain.model.valueobjects.TipoCorreccionClave;
import com.olimpiadas369.backend.registro.domain.repositories.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClaveRespuestasCommandServiceImplTest {

    @Mock private ClaveRespuestasRepository claves;
    @Mock private ClaveCorreccionRepository correcciones;
    @Mock private RegistroRepository registros;
    @Mock private RespuestaAlumnoRepository respuestas;
    @Mock private BloqueRepository bloques;

    private ClaveRespuestasCommandServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ClaveRespuestasCommandServiceImpl(claves, correcciones, registros, respuestas, bloques);
        when(correcciones.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private ClaveRespuestas claveConPregunta1EnA() {
        var detalle = new ClaveRespuestaDetalle((short) 1, "A");
        var command = new CreateClaveRespuestasCommand(Curso.MATEMATICA, Nivel.PRIMARIA, Grado.TERCERO, List.of(detalle));
        ClaveRespuestas cr = new ClaveRespuestas(command, null);
        cr.setId(1L);
        return cr;
    }

    private Bloque bloqueDelMismoScope() {
        Bloque b = new Bloque(new CreateBloqueCommand(5L, Curso.MATEMATICA, Nivel.PRIMARIA, Grado.TERCERO, 10L));
        b.setId(50L);
        return b;
    }

    @Test
    void casoA_unAlumnoQueMarcoLaOpcionNuevaPasaDeIncorrectaACorrecta() {
        ClaveRespuestas clave = claveConPregunta1EnA();
        when(claves.findById(1L)).thenReturn(Optional.of(clave));
        when(claves.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Bloque bloque = bloqueDelMismoScope();
        when(bloques.findByScope(Curso.MATEMATICA, Nivel.PRIMARIA, Grado.TERCERO)).thenReturn(List.of(bloque));

        Registro registro = new Registro();
        registro.setId(100L);
        registro.setCorrectas((short) 5);
        registro.setIncorrectas((short) 3);
        when(registros.findConfirmadosByBloqueId(50L)).thenReturn(List.of(registro));

        RespuestaAlumno respuesta = new RespuestaAlumno(100L, (short) 1, Opcion.B, false, null);
        when(respuestas.findByRegistroId(100L)).thenReturn(List.of(respuesta));
        when(respuestas.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(registros.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var command = new AplicarClaveCorreccionCommand(1L, TipoCorreccionClave.ERROR_REGISTRO,
                (short) 1, "A", "B", "el autor de la clave se equivocó");

        var result = service.handle(command);

        assertTrue(result.isSuccess());
        assertEquals(1, clave.getDetalles().get(0).getNumeroPregunta().intValue());
        assertEquals("B", clave.getDetalles().get(0).getOpcionCorrecta());
        assertEquals(6, registro.getCorrectas().intValue());
        assertEquals(2, registro.getIncorrectas().intValue());
        assertTrue(respuesta.getEsCorrecta());
    }

    @Test
    void casoA_unaRespuestaEnBlancoSeIgnoraYQuedaNeutral() {
        ClaveRespuestas clave = claveConPregunta1EnA();
        when(claves.findById(1L)).thenReturn(Optional.of(clave));
        when(claves.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Bloque bloque = bloqueDelMismoScope();
        when(bloques.findByScope(Curso.MATEMATICA, Nivel.PRIMARIA, Grado.TERCERO)).thenReturn(List.of(bloque));

        Registro registro = new Registro();
        registro.setId(100L);
        registro.setCorrectas((short) 5);
        registro.setIncorrectas((short) 3);
        when(registros.findConfirmadosByBloqueId(50L)).thenReturn(List.of(registro));

        RespuestaAlumno respuestaEnBlanco = new RespuestaAlumno(100L, (short) 1, null, null, null);
        when(respuestas.findByRegistroId(100L)).thenReturn(List.of(respuestaEnBlanco));

        var command = new AplicarClaveCorreccionCommand(1L, TipoCorreccionClave.ERROR_REGISTRO,
                (short) 1, "A", "B", "motivo");

        var result = service.handle(command);

        assertTrue(result.isSuccess());
        assertEquals(5, registro.getCorrectas().intValue());
        assertEquals(3, registro.getIncorrectas().intValue());
    }

    @Test
    void casoB_sumaUnPuntoATodosLasFichasConfirmadasDelScopeSinTocarLaClave() {
        ClaveRespuestas clave = claveConPregunta1EnA();
        when(claves.findById(1L)).thenReturn(Optional.of(clave));

        Bloque bloque = bloqueDelMismoScope();
        when(bloques.findByScope(Curso.MATEMATICA, Nivel.PRIMARIA, Grado.TERCERO)).thenReturn(List.of(bloque));

        Registro r1 = new Registro(); r1.setId(100L); r1.setCorrectas((short) 5); r1.setIncorrectas((short) 3); r1.recalcularPuntaje();
        Registro r2 = new Registro(); r2.setId(101L); r2.setCorrectas((short) 10); r2.setIncorrectas((short) 0); r2.recalcularPuntaje();
        when(registros.findConfirmadosByBloqueId(50L)).thenReturn(List.of(r1, r2));
        when(registros.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var command = new AplicarClaveCorreccionCommand(1L, TipoCorreccionClave.PREGUNTA_MAL_PLANTEADA,
                (short) 1, "A", null, "pregunta ambigua");

        var result = service.handle(command);

        assertTrue(result.isSuccess());
        // Caso B no toca la clave: sigue en "A".
        assertEquals("A", clave.getDetalles().get(0).getOpcionCorrecta());
        assertEquals(97 + 1, r1.getPuntaje().intValue());
        assertEquals(200 + 1, r2.getPuntaje().intValue());
    }
}
