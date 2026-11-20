package com.olimpiadas369.backend.fixtures.application.internal.commandservices;

import com.olimpiadas369.backend.shared.application.result.ApplicationError;
import com.olimpiadas369.backend.shared.application.result.Result;

/**
 * Fixture de test: un command service real con la misma forma que cualquier
 * *CommandServiceImpl.handle(..Command) del proyecto, para verificar que {@code AuditAspect}
 * efectivamente lo intercepta sin depender del contexto completo de Spring.
 */
public class FixtureCommandServiceImpl {

    public Result<Long, ApplicationError> handle(CreateCosaCommand command) {
        return Result.success(42L);
    }

    public Result<Long, ApplicationError> handle(FallidoCommand command) {
        return Result.failure(ApplicationError.unexpected("fixture", "boom"));
    }
}
