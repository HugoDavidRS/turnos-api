# turnos-api

[![CI](https://github.com/HugoDavidRS/turnos-api/actions/workflows/ci.yml/badge.svg)](https://github.com/HugoDavidRS/turnos-api/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot 4.2](https://img.shields.io/badge/Spring%20Boot-4.2-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL 17](https://img.shields.io/badge/PostgreSQL-17-4169E1?logo=postgresql&logoColor=white)
![Cobertura 97 %](https://img.shields.io/badge/cobertura-97%25-brightgreen)
[![Licencia MIT](https://img.shields.io/badge/licencia-MIT-blue)](LICENSE)

API REST para agendar citas con profesionales (nutriólogos, psicólogos, fisioterapeutas,
asesores…) **sin que dos personas puedan quedarse con el mismo horario**, ni siquiera si
reservan en el mismo milisegundo.

![Swagger UI de turnos-api](docs/img/swagger.png)

## Qué resuelve

| Para | Puede |
|---|---|
| Pacientes | registrarse, ver huecos libres por día, reservar, ver y cancelar sus citas |
| Profesionales | editar su horario semanal, ver su agenda del día y marcar asistencia |
| Administración | dar de alta profesionales con su cuenta y desactivarlos |

### La parte interesante: reservas simultáneas

Comprobar "¿está libre?" y luego guardar deja una ventana en la que dos peticiones
pueden ver el hueco libre al mismo tiempo. En lugar de un candado en memoria (que no sirve
con varias instancias), la regla vive en PostgreSQL:

```sql
CONSTRAINT appointments_professional_no_overlap EXCLUDE USING gist (
    professional_id WITH =,
    tstzrange(starts_at, ends_at, '[)') WITH &&
) WHERE (status <> 'CANCELLED')
```

```mermaid
sequenceDiagram
    participant A as Paciente A
    participant B as Paciente B
    participant API as turnos-api
    participant DB as PostgreSQL
    A->>API: POST /appointments 09:00
    B->>API: POST /appointments 09:00
    API->>DB: ¿09:00 libre? (A) → sí
    API->>DB: ¿09:00 libre? (B) → sí
    API->>DB: INSERT cita A
    DB-->>API: OK
    API->>DB: INSERT cita B
    DB-->>API: viola appointments_professional_no_overlap
    API-->>A: 201 Created
    API-->>B: 409 horario-ocupado
```

`ConcurrentBookingTest` lanza 8 reservas del mismo hueco a la vez contra un PostgreSQL real
(Testcontainers) y comprueba que exactamente una gana. Hay otra restricción igual por
paciente, y el intervalo semiabierto `[inicio, fin)` permite citas contiguas (9:00–9:30 y
9:30–10:00).

Quien pierde recibe un error con un `code` estable que el cliente puede interpretar:

![Respuesta 409 en Swagger UI](docs/img/swagger-409.png)

## Inicio rápido

Requiere Docker Desktop.

```powershell
git clone https://github.com/HugoDavidRS/turnos-api.git
cd turnos-api
copy .env.example .env      # y cambia DB_PASSWORD y JWT_SECRET
docker compose up --build
```

- Swagger UI: <http://localhost:8080/swagger-ui.html>
- Salud: <http://localhost:8080/actuator/health>

El perfil `demo` (activo por defecto en compose) crea tres profesionales con horarios y
estas cuentas, todas con la contraseña de prueba `demo1234`:

| Correo | Rol |
|---|---|
| `sofia@ejemplo.com`, `diego@ejemplo.com` | PATIENT |
| `ana.torres@ejemplo.com` (Nutrición) | PROFESSIONAL |
| `admin@ejemplo.com` | ADMIN |

[`requests.http`](requests.http) tiene el flujo completo listo para el cliente HTTP de
IntelliJ o la extensión REST Client de VS Code.

## Endpoints

| Método | Ruta | Quién |
|---|---|---|
| `POST` | `/api/v1/auth/register` · `/api/v1/auth/login` | público |
| `GET` | `/api/v1/auth/me` | con token |
| `GET` | `/api/v1/professionals?specialty=` | público |
| `GET` | `/api/v1/professionals/{id}` | público |
| `GET` | `/api/v1/professionals/{id}/availability?date=AAAA-MM-DD` | público |
| `POST` · `DELETE` | `/api/v1/professionals` · `/api/v1/professionals/{id}` | ADMIN |
| `PUT` | `/api/v1/professionals/{id}/working-hours` | ADMIN o el propio profesional |
| `GET` | `/api/v1/professionals/{id}/agenda?date=` | ADMIN o el propio profesional |
| `POST` | `/api/v1/appointments` | PATIENT |
| `GET` | `/api/v1/appointments/mine` · `/api/v1/appointments/{id}` | participantes de la cita |
| `POST` | `/api/v1/appointments/{id}/cancel` | paciente (≥ 12 h antes), profesional o ADMIN |
| `POST` | `/api/v1/appointments/{id}/attendance` | profesional o ADMIN |

Los errores siguen RFC 9457 (`application/problem+json`); el catálogo completo está en
[docs/errores.md](docs/errores.md).

## Reglas de negocio

- Los horarios se guardan en hora local y se convierten con la zona del consultorio
  (`America/Mexico_City` por defecto), así que un cambio de horario de verano no crea ni
  duplica huecos.
- No se ofrecen huecos con menos de 1 h de anticipación ni a más de 60 días.
- Un paciente cancela hasta 12 h antes; después, solo el profesional o la administración.
- La cita de otra persona responde 404, no 403, para no confirmar que existe.
- El login responde igual si el correo no existe o la contraseña es incorrecta.

Todo es configurable en `application.yml` (`turnos.*`).

## Desarrollo

Requiere JDK 21 y Docker (las pruebas levantan PostgreSQL con Testcontainers).

```powershell
.\mvnw.cmd verify        # 71 pruebas + cobertura mínima de 80 %
```

![Pruebas en PowerShell](docs/img/pruebas.png)

Para correr la API desde el IDE con una base local:

```powershell
docker compose up -d db
$env:DB_PASSWORD = "<la de tu .env>"
$env:JWT_SECRET = "<al menos 32 caracteres>"
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"
```

### Estructura

```
src/main/java/io/github/hugodavidrs/turnos
├── auth/           JWT, registro, login, seguridad
├── professional/   profesionales, horario semanal, administración
├── availability/   SlotCalculator (función pura) y servicio de huecos
├── appointment/    reservas, cancelación, asistencia, agenda
└── common/         errores ProblemDetail, paginación, OpenAPI, configuración
src/main/resources/db
├── migration/      V1__esquema_inicial.sql (Flyway)
└── demo/           R__datos_demo.sql (solo con el perfil demo)
```

### Stack

Java 21 · Spring Boot 4.2 (Web MVC, Security como resource server, Data JPA, Validation,
Actuator) · Hibernate 7 · PostgreSQL 17 + Flyway · springdoc-openapi 3 · JUnit 6, AssertJ,
MockMvcTester, Testcontainers 2 · JaCoCo · Docker · GitHub Actions.

## Despliegue

Cada release publica la imagen `ghcr.io/hugodavidrs/turnos-api` y adjunta el jar. Funciona
en cualquier servicio que ejecute contenedores con un PostgreSQL administrado; solo
necesita `DB_URL`, `DB_USER`, `DB_PASSWORD` y `JWT_SECRET`.

## Licencia

[MIT](LICENSE) © 2026 Hugo David Rosas Labra
