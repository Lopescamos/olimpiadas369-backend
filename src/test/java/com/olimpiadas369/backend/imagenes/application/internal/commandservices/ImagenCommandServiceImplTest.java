package com.olimpiadas369.backend.imagenes.application.internal.commandservices;

import com.olimpiadas369.backend.imagenes.application.internal.outboundservices.acl.ExternalRegistroService;
import com.olimpiadas369.backend.imagenes.application.internal.outboundservices.storage.FileStorageService;
import com.olimpiadas369.backend.imagenes.domain.model.aggregates.Imagen;
import com.olimpiadas369.backend.imagenes.domain.model.commands.ReplaceImagenCommand;
import com.olimpiadas369.backend.imagenes.domain.model.commands.UploadImagenCommand;
import com.olimpiadas369.backend.imagenes.domain.repositories.ImagenRepository;
import com.olimpiadas369.backend.imagenes.domain.services.CensorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ImagenCommandServiceImplTest {

    @Mock private ImagenRepository imagenes;
    @Mock private FileStorageService storage;
    @Mock private CensorService censor;
    @Mock private ExternalRegistroService registro;

    private ImagenCommandServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ImagenCommandServiceImpl(imagenes, storage, censor, registro);
    }

    @Test
    void uploadFallaSiElLoteNoExiste() {
        when(registro.loteExiste(99L)).thenReturn(false);

        var result = service.handle(new UploadImagenCommand(99L, 1, "foto".getBytes(), "image/jpeg"));

        assertTrue(result.isFailure());
        verify(storage, never()).upload(any(), any(), any());
        verify(censor, never()).censurar(any(), any());
    }

    @Test
    void uploadSubeElOriginalYLaVersionCensuradaPorSeparado() {
        when(registro.loteExiste(1L)).thenReturn(true);
        byte[] contenido = "foto-original".getBytes();
        byte[] contenidoCensurado = "foto-censurada".getBytes();
        when(censor.censurar(eq(contenido), eq("image/jpeg"))).thenReturn(contenidoCensurado);
        when(imagenes.save(any())).thenAnswer(inv -> {
            Imagen img = inv.getArgument(0);
            img.setId(10L);
            return img;
        });

        var result = service.handle(new UploadImagenCommand(1L, 1, contenido, "image/jpeg"));

        assertTrue(result.isSuccess());
        assertEquals(10L, result.getOrElse(-1L));
        verify(storage).upload(any(), eq(contenido), eq("image/jpeg"));
        verify(storage).upload(any(), eq(contenidoCensurado), eq("image/jpeg"));

        var capturedImagen = org.mockito.ArgumentCaptor.forClass(Imagen.class);
        verify(imagenes).save(capturedImagen.capture());
        assertFalse(capturedImagen.getValue().getStoragePathCensurada() == null);
    }

    @Test
    void replaceFallaSiLaImagenOriginalNoExiste() {
        when(imagenes.findById(5L)).thenReturn(Optional.empty());

        var result = service.handle(new ReplaceImagenCommand(5L, "foto".getBytes(), "image/jpeg"));

        assertTrue(result.isFailure());
    }

    @Test
    void replaceCreaUnaNuevaImagenMarcadaComoReemplazoDeLaOriginal() {
        Imagen original = new Imagen(1L, 1, "lotes/1/original/x", 50L, "hash-x");
        original.setId(5L);
        when(imagenes.findById(5L)).thenReturn(Optional.of(original));
        when(censor.censurar(any(), any())).thenReturn("censurada".getBytes());
        when(imagenes.save(any())).thenAnswer(inv -> {
            Imagen img = inv.getArgument(0);
            img.setId(11L);
            return img;
        });

        var result = service.handle(new ReplaceImagenCommand(5L, "foto-nueva".getBytes(), "image/jpeg"));

        assertTrue(result.isSuccess());
        var capturedImagen = org.mockito.ArgumentCaptor.forClass(Imagen.class);
        verify(imagenes).save(capturedImagen.capture());
        assertEquals(5L, capturedImagen.getValue().getReemplazaImagenId());
        assertEquals(1L, capturedImagen.getValue().getLoteId());
    }
}
