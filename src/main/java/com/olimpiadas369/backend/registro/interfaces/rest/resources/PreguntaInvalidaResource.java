package com.olimpiadas369.backend.registro.interfaces.rest.resources;

import jakarta.validation.constraints.NotNull;

public record PreguntaInvalidaResource(@NotNull Short numeroPregunta, String motivo) {}
