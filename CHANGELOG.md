# Changelog

Todos los cambios relevantes de este proyecto se documentan aquí.
El formato sigue [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/)
y el proyecto usa [versionado semántico](https://semver.org/lang/es/).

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

[0.1.0]: https://github.com/HugoDavidRS/turnos-api/releases/tag/v0.1.0
