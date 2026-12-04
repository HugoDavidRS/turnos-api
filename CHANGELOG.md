# Changelog

Todos los cambios relevantes de este proyecto se documentan aquí.
El formato sigue [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/)
y el proyecto usa [versionado semántico](https://semver.org/lang/es/).

## [1.0.1] - 2026-12-04

### Corregido
- Dos o más reservas simultáneas del mismo hueco podían terminar en `500` por un deadlock de
  PostgreSQL (40P01). Ahora las reservas de un profesional se serializan con
  `pg_advisory_xact_lock` y quien pierde recibe `409 horario-ocupado`.
- Cualquier fallo por candado de la base se responde como `409 conflicto-concurrente`.

## [1.0.0] - 2026-12-04

### Agregado
- `Dockerfile` multi-etapa (JRE 21 Alpine, usuario sin privilegios, capas de Spring Boot,
  `HEALTHCHECK`) y `docker-compose.yml` con PostgreSQL 17.
- Publicación de la imagen en GHCR y del jar en cada release; la CI construye la imagen en
  cada PR.
- Swagger UI agrupado por áreas con resúmenes en español y respuestas de error documentadas.
- README con capturas, diagrama de concurrencia y `requests.http`.

### Cambiado
- Los datos de ejemplo pasan a ser una migración repetible e idempotente
  (`R__datos_demo.sql`) para no bloquear migraciones futuras.

## [0.3.0] - 2026-12-04

### Agregado
- Reserva de citas sobre los huecos de `/availability`, con la hora en cualquier desfase.
- Consulta de citas propias (paginada, filtro por estado) y detalle de una cita.
- Cancelación con reglas por rol (pacientes con 12 h de anticipación) y registro de
  asistencia (`COMPLETED` / `NO_SHOW`).
- Agenda diaria del profesional.
- OpenAPI 3.1 en `/v3/api-docs` y Swagger UI en `/swagger-ui.html`.
- Catálogo de errores en `docs/errores.md`.

### Pruebas
- `ConcurrentBookingTest`: 8 reservas simultáneas del mismo hueco, solo una gana.

## [0.2.0] - 2026-12-04

### Agregado
- Registro de pacientes, inicio de sesión y `GET /api/v1/auth/me` con JWT (HS256).
- Roles `PATIENT`, `PROFESSIONAL` y `ADMIN` con reglas por endpoint y por método.
- Alta de profesionales con su cuenta, edición de horario semanal y desactivación.
- Respuestas 401/403 en formato ProblemDetail.
- Integración continua con GitHub Actions, cobertura mínima de 80 % con JaCoCo
  y Dependabot.

### Seguridad
- El login no revela si un correo está registrado.
- La aplicación no arranca si `JWT_SECRET` mide menos de 32 bytes.

## [0.1.0] - 2026-12-04

### Agregado
- Esquema PostgreSQL con Flyway: usuarios, profesionales, horario semanal y citas.
- Restricciones `EXCLUDE` (btree_gist + `tstzrange`) que impiden citas empalmadas
  por profesional y por paciente directamente en la base de datos.
- Cálculo de huecos libres por día respetando zona horaria, anticipación mínima
  y citas ocupadas.
- `GET /api/v1/professionals`, `GET /api/v1/professionals/{id}` y
  `GET /api/v1/professionals/{id}/availability`.
- Errores en formato RFC 9457 (`application/problem+json`) con un `code` estable.
- Perfil `demo` con profesionales y cuentas de ejemplo.
- Pruebas con PostgreSQL real vía Testcontainers.

[1.0.1]: https://github.com/HugoDavidRS/turnos-api/releases/tag/v1.0.1
[1.0.0]: https://github.com/HugoDavidRS/turnos-api/releases/tag/v1.0.0
[0.3.0]: https://github.com/HugoDavidRS/turnos-api/releases/tag/v0.3.0
[0.2.0]: https://github.com/HugoDavidRS/turnos-api/releases/tag/v0.2.0
[0.1.0]: https://github.com/HugoDavidRS/turnos-api/releases/tag/v0.1.0
