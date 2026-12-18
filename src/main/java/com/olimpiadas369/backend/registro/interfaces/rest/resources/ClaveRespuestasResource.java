package com.olimpiadas369.backend.registro.interfaces.rest.resources;

import com.olimpiadas369.backend.registro.domain.model.valueobjects.*;

import java.util.List;

public record ClaveRespuestasResource(Long id, Curso curso, Nivel nivel, Grado grado, Integer version,
                                      List<DetalleResource> detalles) {
    public record DetalleResource(Short numeroPregunta, String opcionCorrecta) {}
}
