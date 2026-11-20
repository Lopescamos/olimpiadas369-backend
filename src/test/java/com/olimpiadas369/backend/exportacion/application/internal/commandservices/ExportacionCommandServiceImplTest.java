package com.olimpiadas369.backend.exportacion.application.internal.commandservices;

import com.olimpiadas369.backend.exportacion.application.internal.outboundservices.acl.ExternalRegistroReader;
import com.olimpiadas369.backend.exportacion.domain.model.commands.ExportarRegistrosBloqueCommand;
import com.olimpiadas369.backend.exportacion.infrastructure.excel.ExcelPorBloqueGenerator;
import com.olimpiadas369.backend.registro.domain.model.aggregates.Registro;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExportacionCommandServiceImplTest {

    @Mock private ExternalRegistroReader registros;
    @Mock private ExcelPorBloqueGenerator generator;

    private ExportacionCommandServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ExportacionCommandServiceImpl(registros, generator);
    }

    @Test
    void fallaSiNoHayFichasConfirmadasEnElBloque() {
        when(registros.registrosConfirmados(1L)).thenReturn(List.of());

        var result = service.handle(new ExportarRegistrosBloqueCommand(1L));

        assertTrue(result.isFailure());
    }

    @Test
    void devuelveLosBytesDelExcelGeneradoCuandoHayFichasConfirmadas() throws Exception {
        List<Registro> confirmados = List.of(new Registro());
        byte[] xlsxEsperado = "xlsx-fake-bytes".getBytes();
        when(registros.registrosConfirmados(1L)).thenReturn(confirmados);
        when(generator.generar(1L, confirmados)).thenReturn(xlsxEsperado);

        var result = service.handle(new ExportarRegistrosBloqueCommand(1L));

        assertTrue(result.isSuccess());
        assertArrayEquals(xlsxEsperado, result.toOptional().orElseThrow());
    }
}
