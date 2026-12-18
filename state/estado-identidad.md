# Estado — Bounded Context: Identidad y acceso

**Estado global:** implementado (4 capas) en `feature/identidad`, mergeado a `develop`
(commit `e7b0e0b`). Tests agregados en `feature/identidad` (20 tests), mergeados a `develop`.
Auditado 2026-11-20.

## Alcance

Tablas: `Usuario`, `Usuario_Sede`.

Reglas de negocio ancladas:

- JWT propio con `jjwt` — **ya resuelto en código**, no Firebase Auth (ver sección "Decisiones"
  abajo).
- Invitación por correo con credenciales autogeneradas (envío por SMTP, el adaptador vive en
  `infrastructure/`).
- Ciclo activo/inactivo de usuarios entre eventos: se desactivan solos al cerrar el evento y se
  reactivan para el siguiente sin perder historial.
- `Usuario_Sede` es historial de participación (M:N), no se sobrescribe al reactivar. Ver
  ADR-005: no se mezcla con auditoría de acciones.

## Dependencias

- Upstream: ninguno.
- Downstream: Registro, Imágenes, Visión, Exportación y Audit dependen de este BC (todos
  arrastran el `usuario` que crea/asigna/modifica).

## Lo que ya existe

- `domain/`: aggregates `Usuario`, `UsuarioSede`; value objects `Correo`, `EstadoUsuario`,
  `Rol`; commands, events, queries, repos; servicios de dominio `PasswordHasher`,
  `TemporaryPasswordGenerator`.
- `infrastructure/`: `BcryptPasswordHasher`; `SmtpInvitationMailSender` +
  `LoggingInvitationMailSender`; persistencia JPA completa; seguridad: `SecurityConfig`,
  `JwtAuthenticationFilter`, `AuthenticatedUserPrincipal`, `JwtTokenService`, `JwtSettings`.
- `application/`: `UsuarioCommandService(Impl)`, `AuthCommandService(Impl)`,
  `UsuarioQueryService(Impl)`, `InvitationEmailComposer`, ACL `IdentidadContextFacadeImpl`.
- `interfaces/rest/`: `AuthController`, `UsuariosController`.
- **Tests (20, todos verdes):** `UsuarioTest` (ciclo activo/inactivo/reactivado, idempotencia
  de `deactivate()`, evento `UsuarioCreatedEvent`), `CorreoTest` (normalización, formato
  inválido), `BcryptPasswordHasherTest`, `UsuarioCommandServiceImplTest` (alta + invitación,
  conflicto por correo duplicado, 404 al desactivar inexistente, `AssignUsuarioToSedeCommand`
  reactiva el vínculo en vez de duplicar), `AuthCommandServiceImplTest` (login éxito/fallas).

## Pendientes propios

- [ ] **ADR que documente la decisión JWT vs. Firebase Auth.** El código ya decidió JWT propio
  en la práctica — no hay ambigüedad funcional, solo falta el papel. `docs/adr/` es terreno de
  `docs/` (los agentes no lo tocan por regla de `CLAUDE.md`), así que este ítem lo escribe el
  responsable humano del proyecto, no un agente.

- [ ] Sin token la API responde 403 en vez del 401 que pide `docs/contrato-api.md` (no hay
  `AuthenticationEntryPoint` configurado).

## Administrador inicial y CORS (2026-12-18, `bugfix/flujo-local-end-to-end`)

- `SeedAdminInicialCommand` + `infrastructure/startup/AdminInicialStartup`: al arrancar, si no hay
  ningún usuario, crea un ADMIN con `ADMIN_CORREO`/`ADMIN_PASSWORD` (mínimo 8 caracteres), sin
  enviar correo. Si ya hay usuarios no hace nada; si falta `ADMIN_CORREO`, deja un `WARN`.
- `SecurityConfig` expone un `CorsConfigurationSource` con `app.cors.allowed-origins`, que antes
  estaba en la configuración pero no se usaba.
- Tests: 2 casos nuevos en `UsuarioCommandServiceImplTest` (22 en el BC) y CORS + login del admin
  en `FlujoCompletoPostgresTest`.

## Decisiones abiertas que bloquean al BC

Ninguna. La decisión JWT ya está tomada en la práctica; solo falta el ADR retroactivo (ítem
de arriba, fuera del alcance de un agente).

## Handoff para el siguiente agente

BC implementado end-to-end con tests. Faltan el ADR retroactivo (humano, no agente) y el
401 sin token.
