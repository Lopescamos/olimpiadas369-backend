# Estado — Bounded Context: Exportación

**Estado global:** implementado (4 capas) en `feature/exportacion`, mergeado a `develop`
(commit `b46c62d`). Tests agregados en `feature/exportacion` (5 tests), mergeados a
`develop`. Auditado 2026-11-20.

## Alcance

**Sin tablas propias.** Lee `Registro` ya confirmado y genera el Excel con la plantilla
exacta usando Apache POI.

## Dependencias

- Upstream: Registro Fase B (`Registro` confirmado).
- Downstream: ninguno.

## Lo que ya existe

- `domain/`: command `ExportarRegistrosBloqueCommand`.
- `infrastructure/`: `ExcelPorBloqueGenerator` con Apache POI.
- `application/`: `ExportacionCommandService(Impl)`, `ExternalRegistroReader`.
- `interfaces/rest/`: `ExportacionController`.
- **Tests (5, todos verdes):** `ExcelPorBloqueGeneratorTest` (encabezados en fila 1, ranking
  ordenado por puntaje descendente, campos nulos se exportan como vacío/cero),
  `ExportacionCommandServiceImplTest` (falla sin fichas confirmadas, devuelve los bytes del
  XLSX cuando sí hay).

## Pendientes propios (genuinos)

- [ ] Solo existe `ExcelPorBloqueGenerator` (exportación por bloque). `CLAUDE.md` y las user
  stories mencionan también exportación por sede — confirmar si falta ese generador o si "por
  bloque" ya cubre el caso de sede.

## Handoff para el siguiente agente

BC implementado para exportación por bloque, con tests. Antes de cerrarlo, confirmar el
alcance de "por sede".
