package com.olimpiadas369.backend.fixtures.application.internal.commandservices;

/** Fixture de test: un command cuyo handle() devuelve Result.Failure, para verificar que
 * AuditAspect sigue registrando la acción pero sin entidadId (no hay id que extraer de un
 * Failure). */
public record FallidoCommand(String motivo) {}
