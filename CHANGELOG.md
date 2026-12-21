# Cambios

## 1.2.0 — Seguridad

### Autenticación

- Política de contraseñas: mínimo 12 caracteres; se rechazan las comunes, las que contienen el nombre o el correo, las de solo números y las repetitivas.
- BCrypt pasa de costo 10 a 12. Las contraseñas existentes se vuelven a cifrar solas al iniciar sesión.
- Tokens de 30 minutos (antes 60) con audiencia, identificador único y vencimiento obligatorio.
- `POST /api/usuarios/yo/cerrar-sesiones` invalida todos los tokens de la cuenta.
- `PUT /api/usuarios/{id}/clave`: el administrador restablece la contraseña de otra cuenta y cierra sus sesiones.
- El cambio de contraseña comparte el límite de intentos del inicio de sesión.

### Auditoría

- Nuevo registro de eventos de seguridad en `GET /api/auditoria` (administrador). PostgreSQL impide modificarlo o borrarlo.
- Los eventos también se escriben en el log `SEGURIDAD`.

### Protección de la API

- Encabezados `Content-Security-Policy`, `Referrer-Policy`, `Permissions-Policy` y de aislamiento entre orígenes.
- Cuerpos de más de 64 KB se rechazan con 413.
- Los campos JSON desconocidos se rechazan con 400.
- Los errores nunca incluyen trazas ni mensajes internos.

### Despliegue

- El perfil `produccion` exige `JWT_SECRET`, rechaza secretos predecibles y oculta Swagger salvo que se active con `DOCUMENTACION_ACTIVA=true`.
- Contenedor de solo lectura, sin capacidades de Linux, sin escalada de privilegios y con usuario de UID fijo.
- Análisis estático con CodeQL en GitHub Actions.
- Nuevo `SECURITY.md` con las medidas, los riesgos que quedan y cómo reportar vulnerabilidades.

### Cambios que afectan a quien ya usa la API

- Los tokens emitidos con versiones anteriores dejan de servir: hay que iniciar sesión de nuevo.
- Las contraseñas nuevas deben cumplir la política. Las actuales siguen funcionando.
- Una solicitud con un campo que la API no conoce ahora recibe 400.
- Las cuentas del perfil demo se llaman ahora "Administración de prueba", "Recursos Humanos de prueba" y "Consulta de prueba". Sus correos y su contraseña no cambian.
- Migración `V3__auditoria_seguridad.sql`, aplicada sola por Flyway.
- 63 pruebas (antes 50).

## 1.1.0

### Seguridad y consistencia

- `PUT /api/empleados/{id}` exige el encabezado `If-Match` con el `ETag` de la última consulta. Si el registro cambió, responde 412; si falta el encabezado, 428. Antes, una edición hecha con datos viejos podía borrar sin aviso los cambios de otra persona.
- El límite de inicio de sesión también cuenta los fallos por dirección IP (30 en 15 minutos), para frenar a quien prueba pocas contraseñas contra muchos correos.
- Nuevo perfil `produccion`, que toma la IP real del cliente detrás de un proxy.

### Funciones nuevas

- Historial de cada empleado en `GET /api/empleados/{id}/historial`: ingreso, cambios de cargo y salario, retiros y anulaciones, con la cuenta que hizo cada cambio.
- Cambio de contraseña en `PUT /api/usuarios/yo/clave`. Exige la contraseña actual y cierra todas las sesiones abiertas.
- Estado del servicio en `GET /actuator/health`.
- Las respuestas de empleados incluyen el campo `version`.

### Mantenimiento

- Java 21 en todo el proyecto (antes el código declaraba 17 y Docker y GitHub Actions usaban 21).
- Dependabot revisa cada semana Maven, la imagen de Docker y las acciones de GitHub.
- La API se reinicia sola en Docker Compose si se detiene.
- 50 pruebas (antes 42).

### Base de datos

- Migración `V2__historial_y_sesiones.sql`: tabla `historial_empleados` y columna `usuarios.sesion`. Flyway la aplica sola al arrancar. Los empleados registrados antes de esta versión no tienen historial previo.
