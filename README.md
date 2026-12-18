# Olimpiadas369 — Backend

Backend del sistema de digitalización de fichas del examen interescolar **Olimpiadas 369**:
captura por foto (app Flutter), extracción de identificación y respuestas por visión
multimodal, cálculo de puntaje contra una clave de respuestas, revisión asistida (web Angular)
y exportación a Excel.

Proyecto personal, un solo desarrollador. Documentación completa en `docs/` y estado vivo del
desarrollo en `state/`.

> Para contexto de negocio ver [`docs/olimpiadas369-one-pager.md`](docs/olimpiadas369-one-pager.md).
> Para contexto técnico y reglas de arquitectura ver [`.claude/CLAUDE.md`](.claude/CLAUDE.md).

## Stack

- **Java 21**, **Spring Boot 4.1.2**, Maven.
- **PostgreSQL** (Supabase en prod, Docker Compose en dev, H2 en test).
- **Apache POI** 5.4.0 para generación del Excel final.
- **Cloudinary** para Storage (imágenes de las fichas, ver ADR-010).
- **jjwt** 0.12.6 para autenticación.
- **springdoc-openapi** 3.x para OpenAPI/Swagger UI.

Deploy objetivo: **Render** (backend) + **Firebase Hosting** (Angular) + **Supabase** (DB) +
**Cloudinary** (imágenes).

## Módulo `shared` (paso cero)

Kernel técnico reutilizado por todos los BCs: `AbstractDomainAggregateRoot`, `Result<T, E>`,
`ApplicationError`, `GlobalExceptionHandler`, resources y assemblers REST, configuración i18n.
No es un bounded context — se implementa **antes** del primer BC. Ver
[`state/estado-shared.md`](state/estado-shared.md).

## Bounded Contexts

Monolito modular, DDD por capas. Orden de implementación (manda la dependencia entre tablas):

1. **Identidad y acceso** — `Usuario`, `Usuario_Sede`.
2. **Registro (core domain, Fase A)** — `Sede`, `Colegio`, `Apellido_Comun`, `Bloque`,
   `Clave_Respuestas` (+ detalle + corrección), `Lote`.
3. **Imágenes** — `Imagen`. Cloudinary + censura por recorte físico.
4. **Visión** — sin tablas; API de visión multimodal (Gemini / Claude Haiku).
5. **Registro (cierre, Fase B)** — `Registro`, `Respuesta_Alumno`.
6. **Exportación** — sin tablas; Apache POI.
7. **Audit** — `Auditoria_Accion`, Spring AOP transversal.

Estado de cada uno: `state/estado-<bc>.md`. Pendientes transversales: `state/pendientes.md`.

## Estructura del repositorio

```
.
├── .claude/              # Instrucciones para Claude Code y agentes por capa
│   ├── CLAUDE.md
│   └── agents/           # domain, infrastructure, application, interfaces, tests
├── docs/                 # Diseño estable (no lo tocan los agentes)
│   ├── adr/              # Architecture Decision Records
│   ├── arquitectura-c4.md
│   ├── contrato-api.md
│   ├── epicas.md
│   ├── modelo-datos.md
│   ├── olimpiadas369-erd.puml
│   ├── olimpiadas369-one-pager.md
│   ├── olimpiadas369-structurizr.dsl
│   └── requisitos.md
├── state/                # Estado vivo (los agentes leen y escriben aquí)
│   ├── pendientes.md
│   └── estado-<bc>.md    # uno por bounded context
├── src/                  # Código Java
├── compose.yaml          # Postgres local y, con el perfil `app`, también el backend
└── pom.xml
```

## Cómo correr en local

Requisitos: Docker y, para la opción B, Java 21.

1. Copia `.env.example` a `.env` (nunca commiteado) y rellena los valores. Para poder entrar la
   primera vez define `ADMIN_CORREO` y `ADMIN_PASSWORD` (mínimo 8 caracteres): si la BD no tiene
   ningún ADMIN, al arrancar se crea ese administrador. Las `CLOUDINARY_*` son obligatorias para
   subir y procesar fotos.
2. Deja `VISION_API_KEY` vacía mientras la censura no esté calibrada: así no se llama a Gemini y
   cada ficha se crea sin datos extraídos.
3. Levanta el sistema con **una** de estas opciones (las dos usan el mismo puerto):

```bash
# A) Todo en Docker
docker compose --profile app up -d --build

# B) Postgres en Docker y el backend con Maven
docker compose up -d
./mvnw spring-boot:run
```

Swagger queda en <http://localhost:8080/swagger-ui.html>. `/actuator/health` incluye el SMTP: sin
credenciales de correo válidas responde `503` aunque la API funcione.

### Datos de prueba

Con el perfil `dev` se cargan solos la primera vez (`src/main/resources/db/datos-prueba`); `prod`
no los incluye. Son ficticios: 3 sedes, 9 bloques en distintos estados, 22 claves, 46 fichas con
sus respuestas, colegios, apellidos y auditoría.

- Tutores: `tutor1@demo.test` a `tutor4@demo.test`, contraseña `Tutor369!` (`tutor5` está inactivo).
- `CIENCIA` no tiene claves, para poder probar el alta.
- Las fotos de estas fichas no existen en Cloudinary: su URL firmada da 404.

Si el puerto 8080 está ocupado, cambia `SERVER_PORT` en `.env`.

Orden mínimo para probar desde cero: login → sede → clave (20 respuestas) → bloque → lote → imagen →
`vision/procesar-imagen` → confirmar → Excel.

```bash
./mvnw verify    # tests: H2 en memoria, más el flujo completo en Postgres si hay Docker
```

## Convenciones

- **Gitflow**: `master`, `develop`, `feature/<nombre>`, `bugfix/<nombre>`, `hotfix/<nombre>`,
  `release/<version>`.
- **Conventional Commits**: `feat`, `fix`, `docs`, `refactor`, `test`, `chore`.
- **Arquitectura por capas DDD** (`domain` → `infrastructure` → `application` →
  `interfaces/rest`). Detalle completo en `docs/guia-arquitectura-por-capas-ddd.md`.
- Tablas en plural y snake_case. URLs REST en minúscula y plural
  (`/api/v1/bloques`, `/api/v1/registros`).

## Seguridad

- **DNI y celular nunca persisten y nunca salen del backend.** Se censuran por recorte físico
  sobre la imagen antes de llamar a la API de visión (ADR-008).
- **Todavía no uses fichas reales:** las coordenadas de censura no están calibradas contra la
  plantilla (ver `state/estado-imagenes.md`).
- API key del proveedor de visión y credenciales de Cloudinary **solo** en backend. Nunca en
  Flutter ni en Angular.
- `.env` nunca se commitea.

## Licencia

Ver [`LICENSE`](LICENSE).
