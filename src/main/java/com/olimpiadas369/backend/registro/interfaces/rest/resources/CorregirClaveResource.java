package com.olimpiadas369.backend.registro.interfaces.rest.resources;

import com.olimpiadas369.backend.registro.domain.model.valueobjects.Opcion;
import jakarta.validation.constraints.NotNull;

public record CorregirClaveResource(@NotNull Short numeroPregunta, @NotNull Opcion opcionNueva, String motivo) {}
