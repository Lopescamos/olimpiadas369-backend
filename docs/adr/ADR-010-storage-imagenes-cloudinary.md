# ADR-010: Imágenes en Cloudinary en vez de Firebase Storage

- Estado: Aceptada
- Fecha: 2026-12-17
- Supera a: ADR-006 (en la parte de almacenamiento de imágenes; la decisión de Postgres en
  Supabase de esa ADR sigue vigente, no se toca acá)

## Contexto

`ADR-006` eligió Firebase Storage para las imágenes de las fichas asumiendo "5 GB gratuitos"
sin plan de pago de por medio, como parte del objetivo explícito de esa ADR: "cero costo
mensual fijo". Esa premisa dejó de ser cierta: Google Firebase ahora exige pasar el proyecto
al plan **Blaze** (pago por uso, con tarjeta de crédito registrada) para poder usar Storage en
absoluto — incluso para quedarse dentro de la misma cuota gratuita de 5 GB que `ADR-006` daba
por sentada. Blaze no tiene techo duro de gasto (solo cobra lo que excede la cuota gratis, que
a la escala de este proyecto en desarrollo es ~$0 reales), pero exige la tarjeta registrada de
todos modos, y eso es justo lo que el objetivo original de la ADR-006 quería evitar.

## Decisión

Imágenes en **Cloudinary** en vez de Firebase Storage, en `dev` y `prod` por igual. Cloudinary
tiene un tier gratuito real (~25 créditos/mes de storage + bandwidth + transformaciones) que no
pide tarjeta en ningún momento, lo cual encaja mejor con el objetivo original de "cero costo
mensual fijo" que el propio `ADR-006` usó para descartar AWS S3.

El puerto `FileStorageService` (declarado en
`imagenes/application/internal/outboundservices/storage/`) ya existía como interfaz, así que el
swap fue solo de adapter: `CloudinaryFileStorageService` + `CloudinarySettings` nuevos en
`imagenes/infrastructure/filestorage/cloudinary/`, sin tocar `domain` ni `application`.
`FirebaseFileStorageService` + `FirebaseAppConfig` **no se borraron** — quedan dormidos bajo el
perfil Spring `firebase-legacy` (que no se activa solo con `dev`/`prod`/`test`) por si se
decide revertir el cambio. Detalle de implementación en
[`state/estado-imagenes.md`](../../state/estado-imagenes.md), sección "Swap Firebase →
Cloudinary".

## Alternativas consideradas

- **Blaze + cuota gratuita de Firebase:** en la práctica también hubiera costado $0 a esta
  escala, y es el swap con menos cambio de código (ninguno). Se descartó porque exige tarjeta
  registrada sin excepción, justo lo que `ADR-006` buscaba evitar desde el principio.
- **Firebase Storage Emulator solo para desarrollo local:** gratis, sin tarjeta, pero el
  emulador no reproduce el comportamiento real de `signUrl(...).withV4Signature()` — hubiera
  significado debuggear contra un entorno que se comporta distinto del real, y no resuelve nada
  para `prod`.
- **Adapter de disco local propio para `dev`/`prod`:** ya existe `LocalFileStorageService`,
  pero está acotado a perfil `test` (fallback de tests, no simula un storage real con URLs
  firmadas ni persistencia fuera del contenedor). Extenderlo a `dev`/`prod` hubiera significado
  mantener una tercera implementación divergente del comportamiento real de producción.
- **AWS S3:** ya descartada en `ADR-006` por no cumplir "cero costo mensual fijo"; sigue
  aplicando el mismo motivo acá, no se revisó de nuevo.

## Consecuencias

Se gana: se recupera el objetivo de costo $0 sin tarjeta registrada; el swap fue barato gracias
al puerto `FileStorageService` ya existente (ningún cambio en `domain`/`application`, solo en
`infrastructure`); Firebase queda disponible para revertir sin reescribir nada, solo
reactivando su perfil.

Se acepta perder: el tier gratuito de Cloudinary **no soporta `auth_token` con expiración**
(confirmado contra el código fuente del SDK Java) — las signed URLs que genera
`CloudinaryFileStorageService.signedReadUrl(...)` ya no son "de corta duración" como las que
daba Firebase con `signUrl(...).withV4Signature()`; el parámetro `expirationSeconds` del puerto
se ignora en este adapter. Esto reduce la garantía de privacidad sobre las imágenes (datos
personales de menores, ver `ADR-008`/`ADR-009`) frente al diseño original: una URL firmada
generada hoy sigue siendo válida indefinidamente si alguien la retiene. Mitigación parcial ya
en el código: el backend genera la URL on-demand en cada pedido en vez de persistirla, pero eso
no impide que quien la reciba la reusara más tarde. Revertir esta aceptación requeriría pasar a
un plan pago de Cloudinary con token-based auth habilitado, o volver a Firebase con Blaze.

Se acepta además: dos proveedores de storage con código en el repo a la vez (uno dormido), y un
proveedor externo más para gestionar credenciales (`CLOUDINARY_API_KEY`/`CLOUDINARY_API_SECRET`
en `.env`, nunca en Flutter ni Angular — misma regla que ya aplicaba a Firebase).
