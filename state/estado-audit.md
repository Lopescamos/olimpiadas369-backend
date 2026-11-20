# Estado — Bounded Context: Audit (transversal)

**Estado global:** implementado (4 capas) en `feature/audit`, mergeado a `develop`
(commit `dfa0306`) — último BC del orden, como correspondía. Tests agregados en
`feature/audit` (2 tests), mergeados a `develop`. Auditado 2026-11-20.

## Alcance

Tabla: `Auditoria_Accion`. Intercepta comandos de los demás módulos vía Spring AOP.

## Dependencias

- Upstream: todos los demás BCs.
- Downstream: ninguno.

## Lo que ya existe

- `domain/`: aggregate `AuditoriaAccion`.
- `infrastructure/`: `AuditAspect` (Spring AOP), persistencia JPA completa.
- `application/`: `AuditoriaAccionService`.
- `interfaces/rest/`: `AuditoriaController` (consulta, solo admin).
- **Tests (2, todos verdes):** `AuditAspectTest` — tejía `AuditAspect` real con
  `AspectJProxyFactory` alrededor de un command service fixture (misma forma que cualquier
  `*CommandServiceImpl.handle(..Command)` real) para verificar, sin levantar todo el contexto
  de Spring, que el aspecto efectivamente intercepta: un `handle()` exitoso dispara
  `auditoria.registrar(...)` con la acción inferida del nombre del command y el id extraído
  del `Result.Success`; un `handle()` con `Result.Failure` también se registra, pero sin
  `entidadId` (comportamiento real verificado, no asumido).

## Pendientes propios

Ninguno genuino pendiente — BC implementado end-to-end y verificado.

## Handoff para el siguiente agente

BC implementado end-to-end con tests que prueban la intercepción real del aspecto AOP, no
solo que compile.
