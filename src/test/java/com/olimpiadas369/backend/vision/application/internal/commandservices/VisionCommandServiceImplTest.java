package com.olimpiadas369.backend.vision.application.internal.commandservices;

import com.olimpiadas369.backend.imagenes.application.queryservices.ImagenQueryService;
import com.olimpiadas369.backend.imagenes.domain.model.aggregates.Imagen;
import com.olimpiadas369.backend.imagenes.domain.model.queries.GetImagenByIdQuery;
import com.olimpiadas369.backend.registro.domain.model.aggregates.Registro;
import com.olimpiadas369.backend.registro.domain.model.aggregates.RespuestaAlumno;
import com.olimpiadas369.backend.registro.domain.repositories.RegistroRepository;
import com.olimpiadas369.backend.registro.domain.repositories.RespuestaAlumnoRepository;
import com.olimpiadas369.backend.vision.application.internal.outboundservices.acl.VisionExternalServices;
import com.olimpiadas369.backend.vision.domain.model.commands.ProcesarImagenCommand;
import com.olimpiadas369.backend.vision.domain.model.commands.ReprocesarRegistroCommand;
import com.olimpiadas369.backend.vision.domain.services.VisionProvider;
import com.olimpiadas369.backend.vision.domain.services.VisionResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VisionCommandServiceImplTest {

    @Mock private VisionProvider provider;
    @Mock private VisionExternalServices external;
    @Mock private ImagenQueryService imagenQueries;
    @Mock private RegistroRepository registros;
    @Mock private RespuestaAlumnoRepository respuestas;

    private VisionCommandServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new VisionCommandServiceImpl(provider, external, imagenQueries, registros, respuestas);
    }

    @Test
    void fallaSiLaImagenNoExiste() {
        when(imagenQueries.handle(any(GetImagenByIdQuery.class))).thenReturn(Optional.empty());

        var result = service.handle(new ProcesarImagenCommand(1L));

        assertTrue(result.isFailure());
        verify(provider, never()).extraerDesdeUrl(any());
    }

    @Test
    void fallaSiNoHaySignedUrlCensuradaDisponible() {
        Imagen img = new Imagen(1L, 1, "path", 10L, "hash");
        when(imagenQueries.handle(any(GetImagenByIdQuery.class))).thenReturn(Optional.of(img));
        when(external.fetchSignedUrlCensurada(1L)).thenReturn(Optional.empty());

        var result = service.handle(new ProcesarImagenCommand(1L));

        assertTrue(result.isFailure());
        verify(provider, never()).extraerDesdeUrl(any());
    }

    @Test
    void procesarImagenCreaElRegistroYLasRespuestasDesdeElResultadoDeVision() {
        Imagen img = new Imagen(7L, 1, "path", 10L, "hash");
        when(imagenQueries.handle(any(GetImagenByIdQuery.class))).thenReturn(Optional.of(img));
        when(external.fetchSignedUrlCensurada(1L)).thenReturn(Optional.of("https://signed-url"));
        when(external.fetchBloqueIdDelLote(7L)).thenReturn(Optional.of(70L));

        var vr = new VisionResult("Ana", "Pérez", "Colegio X", "10:30", BigDecimal.valueOf(0.9),
                List.of(new VisionResult.RespuestaExtraida((short) 1, "B", "{}")));
        when(provider.extraerDesdeUrl("https://signed-url")).thenReturn(vr);

        when(registros.save(any())).thenAnswer(inv -> {
            Registro r = inv.getArgument(0);
            r.setId(100L);
            return r;
        });

        var result = service.handle(new ProcesarImagenCommand(1L));

        assertTrue(result.isSuccess());
        assertEquals(100L, result.getOrElse(-1L));

        ArgumentCaptor<Registro> registroCaptor = ArgumentCaptor.forClass(Registro.class);
        verify(registros).save(registroCaptor.capture());
        assertEquals(7L, registroCaptor.getValue().getLoteId());
        assertEquals(70L, registroCaptor.getValue().getBloqueId());
        assertEquals("Ana", registroCaptor.getValue().getNombre());

        ArgumentCaptor<List<RespuestaAlumno>> respuestasCaptor = ArgumentCaptor.forClass(List.class);
        verify(respuestas).saveAll(respuestasCaptor.capture());
        assertEquals(1, respuestasCaptor.getValue().size());
        assertEquals(100L, respuestasCaptor.getValue().get(0).getRegistroId());
    }

    @Test
    void reprocesarRegistroFallaSiElRegistroNoExiste() {
        when(registros.findById(99L)).thenReturn(Optional.empty());

        var result = service.handle(new ReprocesarRegistroCommand(99L));

        assertTrue(result.isFailure());
    }

    @Test
    void reprocesarRegistroVuelveAProcesarLaMismaImagen() {
        Registro existente = new Registro();
        existente.setId(5L);
        existente.setImagenId(3L);
        when(registros.findById(5L)).thenReturn(Optional.of(existente));

        Imagen img = new Imagen(7L, 1, "path", 10L, "hash");
        when(imagenQueries.handle(any(GetImagenByIdQuery.class))).thenReturn(Optional.of(img));
        when(external.fetchSignedUrlCensurada(3L)).thenReturn(Optional.empty());

        var result = service.handle(new ReprocesarRegistroCommand(5L));

        assertTrue(result.isFailure());
        verify(external).fetchSignedUrlCensurada(3L);
    }
}
