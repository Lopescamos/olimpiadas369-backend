# Estado — Bounded Context: Visión

**Estado global:** implementado (4 capas) en `feature/vision`, mergeado a `develop`
(commit `dfc8cbc`). Tests agregados en `feature/vision` (6 tests), mergeados a `develop`.
Auditado 2026-11-20.

## Alcance

**Sin tablas propias.** Orquesta la llamada al proveedor de visión multimodal sobre la imagen
ya censurada por Imágenes, aplica las reglas de marca y escribe el resultado en `Registro` +
`Respuesta_Alumno` (del BC Registro, Fase B).

## Dependencias

- Upstream: Imágenes (imagen censurada), Registro Fase A (clave de respuestas, bloque).
- Downstream: Registro Fase B, Exportación.

## Lo que ya existe

- `domain/`: commands `ProcesarImagenCommand`, `ReprocesarRegistroCommand`; servicio de
  dominio `VisionProvider` (puerto), `VisionResult`.
- `infrastructure/`: `GeminiVisionProvider`, `StubVisionProvider`, `VisionSettings`.
- `application/`: `VisionCommandService(Impl)`, ACL `VisionExternalServices`.
- `interfaces/rest/`: `VisionController`.
- **Tests (6, todos verdes):** `StubVisionProviderTest`, `VisionCommandServiceImplTest`
  (falla si la imagen no existe o no hay signed URL censurada; procesar imagen crea el
  `Registro` y persiste las `RespuestaAlumno`; reprocesar falla si el registro no existe y,
  si existe, vuelve a disparar el mismo flujo sobre la misma imagen).

## Pendientes propios (genuinos)

- [ ] **`GeminiVisionProvider` sin calibrar.** TODO explícito en el código: "ajustar endpoint
  exacto + modelo; esto es la forma general del call". Hoy corre sobre `StubVisionProvider`.
- [ ] **`VisionCommandServiceImpl.crearRegistroDesde()` deja `correctas`/`incorrectas` en 0 y
  `esCorrecta` de cada `RespuestaAlumno` en `null` — no compara contra la clave vigente.**
  Esta es la mitad de Visión del gap de "calificación automática" descrito en
  `state/estado-registro.md`: Visión extrae la respuesta marcada pero nunca la califica.
  Mismo candidato a `feature/calificacion-automatica-clave`, visto desde este BC.

## Riesgos / cuidados

- API key del proveedor **solo** en backend.
- Métricas de costo: el objetivo es <USD 1 por sede completa (~800 fichas). El adaptador debe
  loggear tokens/costo por llamada para poder medir — todavía no implementado en
  `GeminiVisionProvider`.

## Handoff para el siguiente agente

BC implementado end-to-end con `StubVisionProvider` funcional y tests. Falta calibrar
`GeminiVisionProvider` contra la API real y resolver la calificación automática (ver
`state/estado-registro.md`, mismo gap visto desde Registro).
