# Errores de la API

Todas las respuestas de error usan [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457)
(`Content-Type: application/problem+json`). Además de los campos estándar, cada error
trae un `code` estable para que el cliente decida qué hacer sin leer el texto.

```json
{
  "type": "https://github.com/HugoDavidRS/turnos-api/blob/main/docs/errores.md#horario-ocupado",
  "title": "Conflicto",
  "status": 409,
  "detail": "Ese horario ya está reservado",
  "instance": "/api/v1/appointments",
  "code": "horario-ocupado"
}
```

| `code` | HTTP | Cuándo ocurre | Qué hacer |
|---|---|---|---|
| <a id="no-autenticado"></a>`no-autenticado` | 401 | Falta el token, está alterado o expiró. | Iniciar sesión otra vez. |
| <a id="credenciales-invalidas"></a>`credenciales-invalidas` | 401 | Correo o contraseña incorrectos (no se dice cuál). | Revisar los datos. |
| <a id="sin-permiso"></a>`sin-permiso` | 403 | El rol no permite la operación (p. ej. un paciente da de alta profesionales). | — |
| <a id="no-encontrado"></a>`no-encontrado` | 404 | El recurso no existe o pertenece a otra persona. | — |
| <a id="correo-registrado"></a>`correo-registrado` | 409 | Ya hay una cuenta con ese correo (sin importar mayúsculas). | Iniciar sesión. |
| <a id="horario-ocupado"></a>`horario-ocupado` | 409 | Otra persona reservó ese hueco antes, incluso por milisegundos. | Consultar `/availability` y elegir otro. |
| <a id="paciente-ocupado"></a>`paciente-ocupado` | 409 | El paciente ya tiene otra cita que se cruza. | Cancelar la otra o elegir otra hora. |
| <a id="cita-no-activa"></a>`cita-no-activa` | 409 | La cita ya fue cancelada o atendida. | — |
| <a id="modificacion-concurrente"></a>`modificacion-concurrente` | 409 | Dos personas modificaron la misma cita a la vez. | Volver a consultarla y reintentar. |
| <a id="conflicto-concurrente"></a>`conflicto-concurrente` | 409 | La base abortó la operación por un candado (por ejemplo, un deadlock entre peticiones simultáneas). | Reintentar. |
| <a id="conflicto-de-datos"></a>`conflicto-de-datos` | 409 | Otra restricción de la base de datos. | Reportarlo si se repite. |
| <a id="fecha-pasada"></a>`fecha-pasada` | 422 | Se pidió disponibilidad de un día que ya pasó. | — |
| <a id="fecha-lejana"></a>`fecha-lejana` | 422 | La fecha supera `turnos.max-days-ahead` (60 días). | — |
| <a id="hueco-invalido"></a>`hueco-invalido` | 422 | La hora no coincide con un hueco del horario del profesional. | Usar una hora de `/availability`. |
| <a id="anticipacion-insuficiente"></a>`anticipacion-insuficiente` | 422 | El hueco empieza antes de `turnos.min-notice` (1 h). | Elegir uno más tarde. |
| <a id="cancelacion-tardia"></a>`cancelacion-tardia` | 422 | Un paciente cancela con menos de `turnos.cancel-notice` (12 h). | Llamar al consultorio. |
| <a id="cita-iniciada"></a>`cita-iniciada` | 422 | Se intenta cancelar una cita que ya empezó. | — |
| <a id="cita-no-iniciada"></a>`cita-no-iniciada` | 422 | Se registra asistencia antes de la hora de la cita. | Esperar a que empiece. |
| <a id="horario-invalido"></a>`horario-invalido` | 422 | Un bloque de horario termina antes de empezar. | — |
| <a id="horario-empalmado"></a>`horario-empalmado` | 422 | Dos bloques del mismo día se cruzan. | — |

Los errores de validación del cuerpo (campos vacíos, correo mal formado) y de parámetros
(fecha que no es `AAAA-MM-DD`) responden **400** con el mismo formato.
