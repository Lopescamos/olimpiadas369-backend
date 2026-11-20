package com.olimpiadas369.backend.exportacion.infrastructure.excel;

import com.olimpiadas369.backend.registro.domain.model.aggregates.Registro;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ExcelPorBloqueGeneratorTest {

    private final ExcelPorBloqueGenerator generator = new ExcelPorBloqueGenerator();

    private Registro registro(String nombre, int puntaje) {
        Registro r = new Registro();
        r.setNombre(nombre);
        r.setApellidos("Apellido");
        r.setColegioTextoExtraido("Colegio X");
        r.setCorrectas((short) 10);
        r.setIncorrectas((short) 2);
        r.setAnuladas((short) 0);
        r.setBlancos((short) 8);
        r.setPuntaje(puntaje);
        return r;
    }

    @Test
    void laPrimeraFilaTieneLosEncabezadosEsperados() throws Exception {
        byte[] xlsx = generator.generar(1L, List.of(registro("Ana", 100)));

        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(xlsx))) {
            Row header = wb.getSheetAt(0).getRow(0);
            assertEquals("#", header.getCell(0).getStringCellValue());
            assertEquals("Nombre", header.getCell(1).getStringCellValue());
            assertEquals("Puntaje", header.getCell(8).getStringCellValue());
        }
    }

    @Test
    void ordenaPorPuntajeDescendenteParaElRanking() throws Exception {
        byte[] xlsx = generator.generar(1L, List.of(
                registro("Baja", 50),
                registro("Alta", 180),
                registro("Media", 100)
        ));

        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(xlsx))) {
            var sheet = wb.getSheetAt(0);
            assertEquals(1.0, sheet.getRow(1).getCell(0).getNumericCellValue());
            assertEquals("Alta", sheet.getRow(1).getCell(1).getStringCellValue());
            assertEquals("Media", sheet.getRow(2).getCell(1).getStringCellValue());
            assertEquals("Baja", sheet.getRow(3).getCell(1).getStringCellValue());
        }
    }

    @Test
    void camposNulosSeExportanComoVacioOCero() throws Exception {
        Registro sinDatos = new Registro();
        sinDatos.setNombre(null);
        sinDatos.setApellidos(null);
        sinDatos.setColegioTextoExtraido(null);

        byte[] xlsx = generator.generar(1L, List.of(sinDatos));

        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(xlsx))) {
            Row row = wb.getSheetAt(0).getRow(1);
            assertEquals("", row.getCell(1).getStringCellValue());
            assertEquals(0.0, row.getCell(4).getNumericCellValue());
            assertEquals(0.0, row.getCell(8).getNumericCellValue());
        }
    }
}
