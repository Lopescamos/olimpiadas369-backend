package com.olimpiadas369.backend.registro.interfaces.rest.resources;

import com.olimpiadas369.backend.registro.domain.model.valueobjects.TipoCorreccionClave;

public record ClaveCorreccionResource(Long id, TipoCorreccionClave tipo, Short numeroPregunta,
                                      String opcionAnterior, String opcionNueva, String motivo,
                                      Long aplicadoPorId, Integer fichasRecalculadas) {}
