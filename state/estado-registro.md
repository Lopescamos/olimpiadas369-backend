# Estado — Bounded Context: Registro (core domain)

**Estado global:** implementado (4 capas, Fase A y B juntas) en `feature/registro`, mergeado
a `develop` (commit `b835574`). Caso A/B de corrección de clave implementado en
`bugfix/correcciones-criticas-auditoria` (mergeado a `develop`). Tests agregados en
`feature/registro` (19 tests), mergeados a `develop`. Auditado 2026-11-20.

## Alcance

**Fase A (apertura):** `Sede`, `Colegio`, `Apellido_Comun`, `Bloque`, `Clave_Respuestas` +
`Clave_Respuesta_Detalle` + `Clave_Correccion`, `Lote`.

**Fase B (cierre):** `Registro`, `Respuesta_Alumno`. Dependen de `Imagen`, `Colegio` y
`Clave_Respuestas`.

Reglas de negocio ancladas (ver `CLAUDE.md` § "Reglas de negocio críticas"):

- `Sede ≠ Colegio del alumno`. `Bloque = sede + curso + nivel + grado`.
- `Clave_Respuestas` es scope curso+nivel+grado, sin sede.
- Fórmula de puntaje: `correctas × 20 − incorrectas × 1`. En blanco neutral.
- Corrección de clave, dos casos: Caso A recalcula fichas confirmadas en cualquier sede; Caso
  B suma +1 a todos sin tocar la clave. **Implementados y probados (ver tests abajo).**
- Caso Inicial (3-5 años): sin clave, sin cálculo automático.
- Bloqueo desde la **selección** del bloque, no desde la subida de fotos.

## Dependencias

- Upstream: Identidad y acceso.
- Downstream: Imágenes, Visión, Exportación.

## Lo que ya existe

- `domain/`: 9 agregados, value objects, servicios de dominio `PuntajeCalculator` y
  `Normalizador`; evento `RegistroConfirmadoEvent`; métodos de dominio en `Registro` agregados
  junto con el fix: `ajustarPorCorreccionClave(eraCorrecta, esCorrectaAhora)` (Caso A) y
  `aplicarBonificacionPreguntaAnulada(puntos)` (Caso B).
- `infrastructure/`: persistencia JPA completa; `BloqueRepository.findByScope(curso, nivel,
  grado)` (nuevo, agregado para ubicar bloques del scope de una clave en cualquier sede).
- `application/`: command services por agregado; `ClaveRespuestasCommandServiceImpl` ya
  implementa de verdad `recalcularFichas()` (Caso A) y `sumarUnPuntoATodos()` (Caso B) — antes
  eran TODOs que devolvían 0.
- `interfaces/rest/`: `SedesController`, `BloquesController`, `ClavesController`,
  `LotesController`, `RegistrosController`.
- **Tests (19, todos verdes):** `PuntajeCalculatorTest`, `NormalizadorTest`, `BloqueTest`
  (bloqueo desde selección, idempotencia), `RegistroTest` (los tres casos de
  `ajustarPorCorreccionClave` y `aplicarBonificacionPreguntaAnulada`),
  `ClaveRespuestasCommandServiceImplTest` (Caso A recalifica correctamente, respuesta en
  blanco queda neutral, Caso B suma +1 a todas las fichas del scope sin tocar la clave).

## Pendientes propios (genuinos)

- [ ] **No existe la calificación automática inicial contra la clave.** Ni Visión ni Registro
  comparan `opcionMarcada` vs. `ClaveRespuestas` al confirmar una ficha — `correctas`,
  `incorrectas` y `esCorrecta` de cada `RespuestaAlumno` llegan en `0`/`null` desde
  `VisionCommandServiceImpl`. El Caso A/B de corrección de clave ya implementado recalcula
  *sobre* ese estado, pero hoy no hay nada real que recalcular hasta que este paso exista.
  Es el gap de negocio más importante pendiente de este BC — candidato a su propio
  `feature/calificacion-automatica-clave`.
- [ ] No hay liberación automática de una ficha "en revisión" tras ~15 min de inactividad —
  existe `TomarRegistroEnRevisionCommand` pero sin temporizador/scheduler detrás.

- [ ] **El Caso A sobre respuestas sin calificar da puntajes falsos** (`esCorrecta` en `null` se
  trata como incorrecta y resta 1 a `incorrectas`). Se resuelve con la calificación automática.
- [ ] `Lote.registrarFotoRecibida()` no lo llama nadie: el lote nunca pasa de `ABIERTO`.

## Endpoints de claves (2026-12-18, `bugfix/flujo-local-end-to-end`)

| Método | URL | Rol |
|---|---|---|
| GET | `/api/v1/claves?curso=&nivel=&grado=` | TUTOR, ADMIN |
| POST | `/api/v1/claves` (exactamente 20 respuestas A-E; INICIAL se rechaza) | TUTOR, ADMIN |
| PUT | `/api/v1/claves/{id}` (Caso A) | TUTOR, ADMIN |
| POST | `/api/v1/claves/{id}/pregunta-invalida` (Caso B) | TUTOR, ADMIN |
| GET | `/api/v1/claves/{id}/correcciones` | TUTOR, ADMIN |

- Los detalles de la clave se guardaban sin `clave_respuestas_id` (`mappedBy` apuntaba a un `Long`,
  no a una relación). Ahora la relación usa `@JoinColumn`.
- La opción anterior de una corrección sale de la clave guardada, no del cliente. Corregir una
  pregunta inexistente da 404. Quedan registrados `creado_por_id` y `aplicado_por_id`.
- La corrección es transaccional: no puede quedar a medias entre la clave y las fichas.
- `RegistroContextFacade.fetchBloqueIdByLoteId` (nuevo) lo usa Visión.
- Cubierto por `FlujoCompletoPostgresTest`.

## Bug encontrado y arreglado 2026-12-17 (validación de esquema contra Postgres real)

Al levantar la app por primera vez contra Postgres real (no H2) para probar el swap de
Cloudinary (`feature/storage-cloudinary`), Hibernate falló el arranque:
`Schema validation: wrong column type encountered in column [estados_opciones_json] in table
[respuesta_alumnos]; found [jsonb], but expecting [text]`. La migración `V4` crea la columna
como `JSONB`, pero `RespuestaAlumnoPersistenceEntity.estadosOpcionesJson` tenía
`@Column(columnDefinition = "TEXT")` — un mismatch real, invisible hasta ahora porque los
tests corren contra H2 (`ddl-auto=create-drop` genera el esquema desde las entidades, nunca
valida contra las migraciones reales). Arreglado agregando
`@JdbcTypeCode(SqlTypes.JSON)` + `columnDefinition = "jsonb"` (mismo fix que en Audit, ver
`state/estado-audit.md`). Verificado: tests H2 siguen verdes y el arranque contra Postgres
real ya no falla.

## Handoff para el siguiente agente

BC implementado end-to-end con tests, incluido el Caso A/B de corrección de clave. El
siguiente trabajo real de negocio es la calificación automática inicial (arriba) y el
scheduler de liberación por inactividad.
