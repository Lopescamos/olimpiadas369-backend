# Estado — Bounded Context: Imágenes

**Estado global:** implementado (4 capas) en `feature/imagenes`, mergeado a `develop`
(commit `10f4934`). Auditado 2026-11-12.

## Alcance

Tabla: `Imagen`.

Responsabilidades:

- Subida a Firebase Storage con signed URLs de corta duración.
- Compresión antes de persistir.
- **Censura por recorte físico de coordenadas fijas** (DNI, celular) antes de enviar a Visión.
  Ver ADR-008. El DNI nunca se persiste.
- Detección de duplicados por orden de captura + marca de última foto tomada (no por DNI).
- Retención: no se borran al confirmar ni al exportar — se limpian recién cuando han pasado al
  menos dos eventos posteriores. Ver ADR-009.

## Dependencias

- Upstream: Registro Fase A (`Lote`).
- Downstream: Visión (consume la imagen ya censurada).

## Lo que ya existe

- `domain/`: aggregate `Imagen`; commands `UploadImagenCommand`, `ReplaceImagenCommand`;
  evento `ImagenSubidaEvent`; servicio de dominio `CensorService`.
- `infrastructure/`: `CoordenadaFijaCensorService` (censura), `FirebaseFileStorageService` +
  `FirebaseAppConfig` + `FirebaseSettings`, `LocalFileStorageService` (adaptador local/dev),
  persistencia JPA completa.
- `application/`: `ImagenCommandService(Impl)`, `ImagenQueryService(Impl)`, ACL
  `ImagenesContextFacadeImpl`, `ExternalRegistroService`, puerto `FileStorageService`.
- `interfaces/rest/`: `ImagenesController`.

## Pendientes propios (genuinos — verificados en el código, 2026-11-13)

- [ ] **Bloqueado — calibrar `CoordenadaFijaCensorService` contra la plantilla real.** No hay
  en el repo ninguna foto/escaneo/diseño de la ficha física con medidas reales. Sin ese
  insumo no se puede fijar coordenadas reales de censura de DNI/celular; inventar valores
  sin verificarlos contra la ficha real daría una falsa sensación de seguridad. Se agregó un
  `log.warn` en el arranque del servicio para que quede visible en runtime que la censura
  sigue sin calibrar. Ver rama `feature/calibracion-censura-ficha` — abierta para rastrear
  este bloqueo hasta que alguien aporte el insumo (foto/escaneo de una ficha real o las
  medidas exactas del layout).
- [ ] No existe ningún job de limpieza/retención (política de "recién se limpian cuando han
  pasado al menos dos eventos posteriores", ADR-009) — ningún rastro en el código.
- [ ] Tests, incluyendo el que verifica que la imagen que sale hacia Visión está censurada —
  ninguno existe todavía.

## Riesgos / cuidados

- API key de Firebase Admin **solo** en backend. Nunca se expone a Flutter ni a Angular.
- La imagen que llega a Visión debe estar censurada antes de salir del backend — es un
  invariante de seguridad (datos personales de menores). **Hoy esto no está garantizado**
  porque las coordenadas de censura son placeholder sin calibrar (ver pendiente arriba).

## Handoff para el siguiente agente

BC implementado end-to-end. Antes de darlo por cerrado hace falta: (1) el insumo de la
plantilla real para calibrar la censura — bloqueante de seguridad, rastreado en
`feature/calibracion-censura-ficha`; (2) el job de retención de dos-eventos; (3) tests.
