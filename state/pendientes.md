# Pendientes del proyecto

Este archivo lista lo que falta hacer fuera del flujo normal de un bounded context (ese flujo se
coordina vía `state/estado-<bc>.md`). Se mantiene vivo: cuando algo se cierra, se mueve a su
`estado-<bc>.md` correspondiente o se borra de aquí.

Auditoría completa: 2026-11-20. Los 6 BCs (identidad, registro, imágenes, visión, exportación,
audit) tienen las 4 capas implementadas y tests propios, todos mergeados a `develop` (75/75
tests verdes, `./mvnw verify` limpio). Ver detalle y pendientes genuinos por BC en cada
`estado-<bc>.md`.

## Módulo `shared` (paso cero, antes del primer BC)

- [x] ~~Portar las 9 clases de `references/shared/` a `com.olimpiadas369.backend.shared`~~ —
  hecho en `feature/shared`. Ver [`state/estado-shared.md`](estado-shared.md).

## Documentación transversal

- [x] ~~`docs/guia-arquitectura-por-capas-ddd.md`~~ — existe.
- [x] ~~`docs/user-stories.md`~~ — existe (20 US con criterios de aceptación).
- [ ] **Inconsistencia de nombre entre `docs/olimpiadas369-erd.puml` y `docs/modelo-bd.puml`.**
  Corrección de atribución (una versión anterior de este archivo decía, incorrectamente, que
  era `CLAUDE.md` quien referenciaba `modelo-bd.puml` — **falso**, `CLAUDE.md` solo
  referencia `docs/olimpiadas369-erd.puml` + `docs/modelo-datos.md`, ambos existentes). El
  que sí referencia `modelo-bd.puml` es `docs/modelo-datos.md:3` ("El diagrama ERD visual se
  genera desde `modelo-bd.puml`"), pero ese archivo `.puml` no existe — el que existe es
  `docs/olimpiadas369-erd.puml`. Es un desajuste de nombre entre dos archivos de `docs/`,
  nada más. `docs/` es diseño estable que **no tocan los agentes** (regla de `CLAUDE.md`) —
  queda para que el responsable humano del proyecto decida si renombra el `.puml` existente
  o corrige la referencia en `modelo-datos.md`.

## Decisiones abiertas (ADRs por escribir)

- [ ] **ADR: Identidad y acceso — Firebase Auth vs. JWT propio.** El código ya resolvió esto
  en la práctica (JWT propio: `JwtTokenService`, `jjwt`, `SecurityConfig`,
  `JwtAuthenticationFilter` — sin rastro de Firebase Auth en `identidad/`). Falta solo
  escribir el ADR que lo registre en `docs/adr/` — terreno de `docs/`, no lo escribe un
  agente.
- [ ] **ADR: swap de Firebase Storage a Cloudinary (BC Imágenes).** Hecho en código en
  `feature/storage-cloudinary` (sin mergear) porque Google empezó a exigir plan Blaze
  (tarjeta) para usar Firebase Storage, incluso dentro de su cuota gratis — la premisa de
  `ADR-006` ("5GB gratuitos" sin plan de pago) ya no es cierta. `ADR-006` sigue
  `Estado: Aceptada` sin reflejar esto. Falta que el responsable humano escriba la ADR nueva
  (o edite la 006) y decida si acepta la limitación encontrada: el tier gratis de Cloudinary
  no soporta `auth_token` con expiración, así que las signed URLs ya no son "de corta
  duración" como exigía el diseño original. Detalle completo en
  [`state/estado-imagenes.md`](estado-imagenes.md), sección "Swap Firebase → Cloudinary".

## Build / infra — resuelto

- [x] ~~`springdoc-openapi` en 2.8.14 contra ADR-007 (exige línea 3.x)~~ — corregido a
  `3.1.0` en `bugfix/correcciones-criticas-auditoria` (mergeado a `develop`). Verificado:
  compila y el contexto de Spring arranca sin errores atribuibles a springdoc.
- [x] ~~`BackendApplicationTests` requería Docker corriendo (Testcontainers)~~ — pasado a
  `@ActiveProfiles("test")` con H2 en memoria en `feature/infra-ci-cd` (mergeado a
  `develop`). Verificado: corre limpio sin Docker.
- [x] ~~`Dockerfile` multi-stage~~ — existe (`eclipse-temurin:21-jdk-alpine` →
  `-jre-alpine`), en `feature/infra-ci-cd`. **Sin probar el build de la imagen real** —
  Docker Desktop no estaba corriendo en la máquina donde se escribió; revisado a mano.
- [x] ~~Workflow de GitHub Actions~~ — existe `.github/workflows/ci-cd.yml` (build → test
  `./mvnw verify` perfil test/H2 → deploy a Render vía Deploy Hook, gated a `push` en
  `master`), en `feature/infra-ci-cd`. **Sin probar en un runner real de GitHub** — nunca se
  pusheó a GitHub todavía.
- [x] ~~Dependencias `jjwt`, `spring-boot-starter-mail`, `springdoc-openapi`,
  `firebase-admin`, `poi`/`poi-ooxml`~~ — todas en `pom.xml`.
- [x] ~~`SnakeCaseWithPluralizedTablePhysicalNamingStrategy`~~ — existe y está activa.
- [x] ~~Perfiles Spring (`dev`, `prod`, `test`) y `.env.example`~~ — hechos.

## Bloqueado — falta insumo externo

- [ ] **Calibrar `CoordenadaFijaCensorService` (BC Imágenes) contra la plantilla real de la
  ficha.** Rama: `feature/calibracion-censura-ficha` (abierta, sin mergear). Las coordenadas
  de censura de DNI y celular son placeholder — no hay en el repo ninguna foto, escaneo o
  diseño de la ficha física con medidas reales contra el cual calibrarlas. Inventar
  coordenadas sin verificarlas daría una falsa sensación de seguridad sobre datos personales
  de menores (ver ADR-008). El servicio ya loggea un `WARN` en el arranque mientras esto no
  se resuelva.
  **Qué se necesita para cerrar esto:** una foto o escaneo de una ficha real (o las medidas
  exactas del layout impreso) para medir dónde caen los campos DNI y celular como porcentaje
  del alto/ancho de la imagen.

## Gap de negocio más importante — calificación automática inicial

- [ ] **Ni Visión ni Registro comparan `opcionMarcada` contra `ClaveRespuestas` al confirmar
  una ficha.** `VisionCommandServiceImpl.crearRegistroDesde()` deja `correctas`/`incorrectas`
  en `0` y cada `RespuestaAlumno.esCorrecta` en `null`. El Caso A/B de corrección de clave ya
  implementado (`ClaveRespuestasCommandServiceImpl`, ver `state/estado-registro.md`) recalcula
  *sobre* ese estado, pero hoy no hay nada real que recalcular hasta que este paso exista.
  Candidato a `feature/calificacion-automatica-clave`: comparar cada respuesta extraída
  contra la clave vigente del scope (curso+nivel+grado), detectar 2+ marcas = anulada,
  poblar `correctas`/`incorrectas`/`anuladas`/`blancos`/`esCorrecta` reales.

## Tests — resuelto (2026-11-20)

- [x] ~~Ningún BC de negocio tenía tests propios~~ — los 6 BCs ya tienen tests (75 tests en
  total, todos verdes): identidad (20), registro (19), imágenes (10), visión (6), exportación
  (5), audit (2) + los 13 de `shared`/scaffold previos.

## Pendientes menores por BC (detalle completo en cada `estado-<bc>.md`)

- [ ] Registro: liberación automática de ficha "en revisión" tras ~15 min de inactividad (sin
  scheduler).
- [ ] Visión: `GeminiVisionProvider` sin calibrar contra la API real (corre sobre el stub).
- [ ] Exportación: confirmar si falta un generador explícito "por sede" o si "por bloque" ya
  lo cubre.

## Convenciones de uso

- Cada ítem debe nombrar el archivo o el BC que toca.
- Al cerrar un ítem, moverlo al `estado-<bc>.md` correspondiente (si pertenece a un BC) o
  borrarlo (si es transversal y ya no aplica).
- No duplicar aquí lo que ya está en `CLAUDE.md` — este archivo es solo lo que falta.
- **Verificar contra el código y contra `CLAUDE.md` antes de escribir un ítem** — no copiar
  pendientes de una sesión anterior sin confirmarlos. El ítem de `modelo-bd.puml` de arriba es
  un ejemplo de lo que pasa cuando no se hace esto: atribuía a `CLAUDE.md` algo que decía otro
  archivo.
