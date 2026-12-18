# Estado — Bounded Context: Imágenes

**Estado global:** implementado (4 capas) en `feature/imagenes`, mergeado a `develop`
(commit `10f4934`). Tests agregados en `feature/imagenes` (10 tests), mergeados a `develop`.
Auditado 2026-11-20. **Swap de proveedor de storage 2026-12-17** (`feature/storage-cloudinary`,
mergeado a `develop`): ver sección "Swap Firebase → Cloudinary" más abajo.

## Alcance

Tabla: `Imagen`.

Responsabilidades:

- Subida a Cloudinary (proveedor activo desde 2026-12-17) con signed URLs de tipo
  `authenticated`. **Sin expiración real** — ver limitación abajo, esto ya no es "corta
  duración" como pedía el diseño original con Firebase.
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
- `infrastructure/`: `CoordenadaFijaCensorService` (censura), `CloudinaryFileStorageService` +
  `CloudinarySettings` (proveedor activo, perfiles `dev`/`prod`), `FirebaseFileStorageService` +
  `FirebaseAppConfig` + `FirebaseSettings` (dormidos, perfil `firebase-legacy` que nunca se
  activa solo — no se borraron, ver sección de swap abajo), `LocalFileStorageService`
  (adaptador local/test), persistencia JPA completa.
- `application/`: `ImagenCommandService(Impl)`, `ImagenQueryService(Impl)`, ACL
  `ImagenesContextFacadeImpl`, `ExternalRegistroService`, puerto `FileStorageService`.
- `interfaces/rest/`: `ImagenesController`.
- **Tests (10, todos verdes):** `ImagenTest`, `CoordenadaFijaCensorServiceTest` (no valida
  que las coordenadas sean las reales de la ficha — sigue bloqueado, ver abajo — valida el
  invariante exigible hoy: que el servicio efectivamente modifica la imagen, preserva
  dimensiones, y no rompe con contenido no-imagen), `ImagenCommandServiceImplTest`.

## Pendientes propios (genuinos)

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

- [ ] Subir una foto no avisa a Registro: `lotes.total_fotos_recibidas` y el estado del lote no
  cambian.

## Swap Firebase → Cloudinary (2026-12-17)

Motivo: Google cambió la política de Firebase Storage — ahora exige plan Blaze (tarjeta de
crédito registrada) para poder usarlo, incluso para quedarse dentro de la cuota gratuita de
5GB que `docs/adr/ADR-006-supabase-firebase-storage.md` asumía como alcanzable sin tarjeta.
Cloudinary sí tiene un tier gratis real (~25 créditos/mes) sin pedir tarjeta, así que encaja
mejor con el objetivo "cero costo mensual fijo" que la propia ADR-006 usó para descartar S3.

Qué se hizo (rama `feature/storage-cloudinary`, mergeada a `develop`):

- `CloudinaryFileStorageService` + `CloudinarySettings` nuevos en
  `imagenes/infrastructure/filestorage/cloudinary/`, perfiles `dev`/`prod` (mismo puerto
  `FileStorageService`, cero cambios en `application`/`domain`).
- `FirebaseFileStorageService` + `FirebaseAppConfig`: **no se borraron**, solo se les cambió
  `@Profile` a `"firebase-legacy"` (nunca se activa solo). Quedan como referencia y por si se
  decide revertir.
- `pom.xml`: se agregó `com.cloudinary:cloudinary-http5:2.4.0`. `firebase-admin` se dejó igual
  (lo siguen necesitando las clases dormidas para compilar).
- `.env.example` y `application.properties`: nuevas vars `CLOUDINARY_CLOUD_NAME`,
  `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET`, `CLOUDINARY_FOLDER`. Las `FIREBASE_*` se
  dejaron (comentadas como dormidas), no hace falta llenarlas salvo que se reactive ese perfil.

**Limitación importante, no resuelta:** el plan gratuito de Cloudinary no soporta `auth_token`
con expiración (confirmado contra el código fuente del SDK — `Url.signed(true)` sin
`authToken(...)` genera una firma `s--...--` que valida contra manipulación pero **no expira
sola**). O sea, `signedReadUrl(path, expirationSeconds)` hoy ignora `expirationSeconds`: la URL
firmada que devuelve es válida indefinidamente mientras el asset exista, no "de corta
duración" como pedía el diseño original con Firebase (`signUrl(...).withV4Signature()` sí
expiraba). Hay un `log.warn` en el arranque de `CloudinaryFileStorageService` para que esto
quede visible. Mitigar esto en serio requeriría o (a) plan pago de Cloudinary con token-based
auth habilitado, o (b) no persistir la URL firmada en ningún lado y regenerarla on-demand cada
vez que se necesite mostrar la imagen (ya es lo que hace el código hoy, pero no evita que la
URL generada siga funcionando si alguien la guarda).

**Resuelto 2026-12-17:** se escribió `docs/adr/ADR-010-storage-imagenes-cloudinary.md` (a
pedido explícito del responsable humano), que registra el cambio de proveedor y acepta por
escrito la limitación de signed URLs sin expiración en el tier gratis de Cloudinary.
`ADR-006` quedó anotada como superada en esa parte (Postgres en Supabase sigue igual).

## Riesgos / cuidados

- API key/secret de Cloudinary y credenciales de Firebase (dormidas) **solo** en backend.
  Nunca se exponen a Flutter ni a Angular.
- La imagen que llega a Visión debe estar censurada antes de salir del backend — es un
  invariante de seguridad (datos personales de menores). **Hoy esto no está garantizado**
  porque las coordenadas de censura son placeholder sin calibrar (ver pendiente arriba).

## Handoff para el siguiente agente

BC implementado end-to-end con tests. Antes de darlo por cerrado hace falta: (1) el insumo
de la plantilla real para calibrar la censura — bloqueante de seguridad, rastreado en
`feature/calibracion-censura-ficha`; (2) el job de retención de dos-eventos.
