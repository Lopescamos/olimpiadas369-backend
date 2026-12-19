# Pendientes del proyecto

Este archivo lista lo que falta hacer fuera del flujo normal de un bounded context (ese flujo se
coordina vía `state/estado-<bc>.md`). Se mantiene vivo: cuando algo se cierra, se mueve a su
`estado-<bc>.md` correspondiente o se borra de aquí.

Última revisión: 2026-12-18. Los 6 BCs (identidad, registro, imágenes, visión, exportación,
audit) tienen las 4 capas implementadas y tests propios (82/82 verdes, `./mvnw verify` limpio).
Ver detalle y pendientes genuinos por BC en cada `estado-<bc>.md`.

## Flujo local de punta a punta — resuelto (2026-12-18, `bugfix/flujo-local-end-to-end`)

La app arrancaba, pero el flujo principal no se podía completar. Los tests no lo veían porque
mockeaban los repositorios. Corregido y cubierto por `FlujoCompletoPostgresTest` (Testcontainers,
migraciones reales, de la clave al Excel):

- [x] ~~`procesar-imagen` daba 500: el `Registro` se guardaba sin `bloque_id`~~ (Visión).
- [x] ~~No existía `/api/v1/claves`, así que no se podía abrir ningún bloque con clave~~ (Registro).
- [x] ~~Guardar una clave dejaba sus detalles sin `clave_respuestas_id`~~ (Registro).
- [x] ~~Docker Desktop mezclaba este proyecto con otro de carpeta `backend`~~ — `compose.yaml` fija
  `name: olimpiadas369`.
- [x] ~~No había datos de prueba~~ — `db/datos-prueba/R__datos_de_prueba.sql`, solo en el perfil
  `dev`. Si una migración futura cambia estas tablas, actualizarlo: en una BD nueva corre al final.
- [x] ~~En una BD vacía no había forma de crear el primer ADMIN~~ (Identidad, `ADMIN_*` en `.env`).
- [x] ~~`CORS_ALLOWED_ORIGINS` no se usaba y el navegador bloqueaba a Angular~~ (Identidad).
- [x] ~~El CI fallaba con `./mvnw: Permission denied`~~ — `mvnw` ahora es ejecutable en git.
- [x] ~~`./mvnw spring-boot:run` podía levantar un segundo backend en el mismo puerto~~ — el
  servicio `backend` de `compose.yaml` quedó tras el perfil `app`.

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

- [ ] **`docs/contrato-api.md` no coincide con la API real.** Documenta endpoints que no existen
  (`/auth/refresh`, `/auth/logout`, `/auth/me`, `/usuarios/invitado-en-sitio`, `/empleados`,
  `/bloques/{id}/liberar`, `/bloques/{id}/ranking`, `/lotes/{id}/finalizar`, edición de
  `/registros/{id}` y sus respuestas, `/sugerencias/*`, Excel por sede) y otros con distinta ruta
  (`/exportaciones/bloque/{id}.xlsx` es `/exportacion/bloques/{id}.xlsx`; `/lotes/{id}/imagenes`
  es `/imagenes?loteId=`; `/usuarios/invitar` es `POST /usuarios`). Decidir, endpoint por
  endpoint, si se implementa o se corrige el contrato.

## Decisiones abiertas (ADRs por escribir)

- [ ] **ADR: Identidad y acceso — Firebase Auth vs. JWT propio.** El código ya resolvió esto
  en la práctica (JWT propio: `JwtTokenService`, `jjwt`, `SecurityConfig`,
  `JwtAuthenticationFilter` — sin rastro de Firebase Auth en `identidad/`). Falta solo
  escribir el ADR que lo registre en `docs/adr/` — terreno de `docs/`, no lo escribe un
  agente.
- [x] ~~ADR: swap de Firebase Storage a Cloudinary (BC Imágenes)~~ — escrita
  `docs/adr/ADR-010-storage-imagenes-cloudinary.md` (2026-12-17), a pedido explícito del
  responsable humano del proyecto. `ADR-006` quedó anotada como superada en esa parte. La
  limitación de fondo (signed URLs de Cloudinary sin expiración en el tier gratis) quedó
  aceptada por escrito en la ADR-010, no es ya un pendiente — ver esa ADR si hace falta
  revisarla a futuro (ej. si se pasa a un plan pago con token-based auth).

## Build / infra — resuelto

- [x] ~~`springdoc-openapi` en 2.8.14 contra ADR-007 (exige línea 3.x)~~ — corregido a
  `3.1.0` en `bugfix/correcciones-criticas-auditoria` (mergeado a `develop`). Verificado:
  compila y el contexto de Spring arranca sin errores atribuibles a springdoc.
- [x] ~~`BackendApplicationTests` requería Docker corriendo (Testcontainers)~~ — pasado a
  `@ActiveProfiles("test")` con H2 en memoria en `feature/infra-ci-cd` (mergeado a
  `develop`). Verificado: corre limpio sin Docker.
- [x] ~~`Dockerfile` multi-stage~~ — existe (`eclipse-temurin:21-jdk-alpine` →
  `-jre-alpine`). Imagen construida y arrancada contra Postgres real el 2026-12-18.
- [x] ~~Workflow de GitHub Actions~~ — existe `.github/workflows/ci-cd.yml` (build → test
  `./mvnw verify` perfil test/H2 → deploy a Render vía Deploy Hook, gated a `push` en
  `master`). Primera ejecución real el 2026-12-18: falló por el permiso de `mvnw`, corregido en
  `bugfix/flujo-local-end-to-end`. El paso de deploy sigue sin probarse (`master` solo tiene el
  commit inicial).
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
  **Hacerlo antes de usar el Caso A con fichas reales:** sobre una respuesta sin calificar
  (`esCorrecta` en `null`) la corrección la trata como incorrecta y resta 1 a `incorrectas`, que
  puede quedar en -1 y dar un puntaje falso.

## Tests — resuelto

- [x] ~~Ningún BC de negocio tenía tests propios~~ — 82 tests en total, todos verdes: identidad
  (22), registro (19), imágenes (10), visión (6), exportación (5), audit (2), `shared` (12),
  arranque del contexto (1), flujo completo en Postgres (2) y datos de prueba (3).

## Pendientes menores por BC (detalle completo en cada `estado-<bc>.md`)

- [ ] Registro: liberación automática de ficha "en revisión" tras ~15 min de inactividad (sin
  scheduler).
- [ ] Visión: `GeminiVisionProvider` es el que corre en `dev`/`prod` (el stub es solo del perfil
  `test`), pero descarta la respuesta de Gemini y devuelve siempre una ficha vacía.
- [ ] Visión: `reprocesar-registro` crea un `Registro` nuevo en vez de actualizar el existente.
- [ ] Imágenes/Registro: subir una foto no actualiza `lotes.total_fotos_recibidas` ni su estado
  (`Lote.registrarFotoRecibida()` no lo llama nadie).
- [ ] Identidad: sin token la API responde 403; `docs/contrato-api.md` pide 401.
- [ ] Registro: el código crea las sedes en estado `PROGRAMADA`; `docs/modelo-datos.md` lo llama
  `PLANIFICADA`.
- [ ] Infra: `postgres` en `compose.yaml` no tiene volumen con nombre (`docker compose down`
  desconecta los datos) y usa `postgres:latest` sin versión fija. Al cambiarlo, migrar antes los
  datos locales existentes.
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
