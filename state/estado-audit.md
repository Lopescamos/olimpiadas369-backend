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

## Bug encontrado y arreglado 2026-12-17 (validación de esquema contra Postgres real)

Primera vez que se levantó la app contra Postgres real (no H2) — probando el swap de
Cloudinary en `feature/storage-cloudinary` — Hibernate falló el arranque: `Schema validation:
wrong column type encountered in column [detalle_json] in table [auditoria_acciones]; found
[jsonb], but expecting [text]`. `V5__audit_schema.sql` crea la columna como `JSONB`, pero
`AuditoriaAccionPersistenceEntity.detalleJson` tenía `@Column(columnDefinition = "TEXT")` —
mismatch real, invisible hasta ahora porque los tests corren contra H2
(`ddl-auto=create-drop` genera el esquema desde las entidades, nunca valida contra las
migraciones reales). Arreglado agregando `@JdbcTypeCode(SqlTypes.JSON)` +
`columnDefinition = "jsonb"`. Mismo bug y mismo fix aplicado en Registro
(`respuesta_alumnos.estados_opciones_json`, ver `state/estado-registro.md`). Verificado:
tests H2 siguen verdes (H2 en modo PostgreSQL acepta `jsonb` como tipo de columna) y el
arranque contra Postgres real ya no falla — hace boot completo, Flyway valida las 5
migraciones y el `health` endpoint responde `UP`.

**Nota metodológica para futuros agentes:** el test suite contra H2 no puede detectar
mismatches de tipo de columna Postgres-específicos (`jsonb` vs `text`, y potencialmente
otros tipos no estándar). Solo se detectan corriendo la app real contra Postgres (`docker
compose up` + perfil `dev`). Vale la pena repetir ese chequeo manual después de tocar
cualquier entidad JPA que tenga una columna con tipo no trivial en su migración.

## Handoff para el siguiente agente

BC implementado end-to-end con tests que prueban la intercepción real del aspecto AOP, no
solo que compile.
