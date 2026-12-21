# Seguridad

## Reportar una vulnerabilidad

No abra un issue público. Use **Security → Report a vulnerability** en este repositorio de GitHub (aviso privado) e incluya los pasos para reproducir el problema. La respuesta llegará en un plazo máximo de 7 días.

## Medidas aplicadas

Organizadas según el [OWASP API Security Top 10 (2023)](https://owasp.org/API-Security/editions/2023/en/0x11-t10/).

### API1 y API5 — Autorización por objeto y por función

- Tres roles (`ADMIN`, `RRHH`, `CONSULTA`) comprobados en cada endpoint con `@PreAuthorize`. Todo lo que no es público exige token.
- El rol y el estado de la cuenta se leen de la base de datos en cada solicitud: quitar un rol o desactivar una cuenta tiene efecto inmediato.
- El rol de consulta no recibe el documento, el teléfono ni el salario, y tampoco puede descubrirlos con la búsqueda por texto.
- Nadie cambia el rol, el estado ni restablece la contraseña de su propia cuenta.

### API2 — Autenticación

- Contraseñas guardadas con **BCrypt de costo 12**. Los hashes antiguos, de menor costo, se refuerzan solos al iniciar sesión.
- **Política de contraseñas** según NIST SP 800-63B: mínimo 12 caracteres; se rechazan las contraseñas comunes aunque lleven números ("Password2026!"), las que contienen el nombre o el correo, las de solo números y las muy repetitivas.
- El inicio de sesión tarda lo mismo exista o no el correo, y responde con el mismo mensaje en ambos casos.
- **Límite de intentos**: 5 fallos por cuenta y dirección IP, y 30 por dirección IP, bloquean durante 15 minutos. El cambio de contraseña comparte ese límite.
- **Tokens JWT** firmados con HS256 y válidos por 30 minutos. Se comprueban la firma, el emisor, la audiencia y las fechas, y se exige que traigan vencimiento. Cada token lleva un identificador único (`jti`).
- **Revocación**: cada token lleva el número de sesión de la cuenta. Cambiar o restablecer la contraseña, o cerrar sesión, aumenta ese número y todos los tokens anteriores dejan de servir.
- En producción la aplicación no arranca sin `JWT_SECRET`, y rechaza secretos cortos o predecibles.

### API3 — Propiedades de los objetos

- La API recibe DTO con solo los campos permitidos y **rechaza los campos desconocidos**: enviar `"rol"`, `"activo"` o `"id"` donde no corresponde devuelve 400.
- Las respuestas nunca incluyen hashes ni datos internos.

### API4 — Consumo de recursos

- Cuerpos de solicitud de máximo **64 KB**; los más grandes reciben 413 antes de leerse.
- Paginación obligatoria con un máximo de 100 resultados (200 en la auditoría).

### API8 — Configuración

- **Encabezados**: `Content-Security-Policy` estricta en `/api/**`, `X-Content-Type-Options`, `X-Frame-Options: DENY`, `Referrer-Policy: no-referrer`, `Permissions-Policy`, `Cross-Origin-Opener-Policy`, `Cross-Origin-Resource-Policy`, `Cache-Control: no-store` y, en HTTPS, `Strict-Transport-Security`.
- Los errores siguen RFC 9457 y nunca incluyen trazas ni mensajes internos.
- Sin sesiones de servidor ni cookies, por lo que CSRF no aplica.
- Actuator expone solo `/actuator/health`, sin detalles.
- En producción Swagger está apagado salvo que se active con `DOCUMENTACION_ACTIVA=true`.
- **Contenedor endurecido**: usuario sin privilegios (UID 10001), sistema de archivos de solo lectura, sin capacidades de Linux (`cap_drop: ALL`) y `no-new-privileges`. La base de datos y la API solo escuchan en `127.0.0.1`.

### API9 — Inventario

- La documentación OpenAPI describe todos los endpoints y sus permisos.

### API10 y otros — Datos e integridad

- Consultas con JPA Criteria y parámetros: sin SQL concatenado. Los comodines `%` y `_` de la búsqueda se escapan.
- Restricciones en PostgreSQL (únicos, claves foráneas, `CHECK`) como segunda barrera.
- Control de concurrencia con `ETag` / `If-Match`.

## Auditoría

`GET /api/auditoria` (administrador) muestra los inicios de sesión, los intentos fallidos, los cierres de sesión, los cambios y restablecimientos de contraseña, la creación y modificación de cuentas y las eliminaciones de empleados, con la fecha, la cuenta y la dirección IP.

- Un disparador de PostgreSQL impide **modificar o borrar** estos registros, incluso desde la propia aplicación.
- Nunca se guardan contraseñas ni tokens. Si alguien intenta entrar con un correo que no existe, ese correo no se guarda, porque a veces se escribe la contraseña en ese campo.
- Cada evento también se escribe en el log `SEGURIDAD`, sin saltos de línea que permitan falsificar entradas, para enviarlo a un sistema de monitoreo.

## Análisis automático

- **CodeQL** revisa el código en cada cambio y cada semana, con el conjunto de reglas `security-extended`.
- **Dependabot** propone cada semana las actualizaciones de dependencias, de la imagen de Docker y de las acciones de GitHub.

## Riesgos que quedan

Ningún sistema es invulnerable. Estos son los límites conocidos y cómo cubrirlos al desplegar:

| Riesgo | Mitigación recomendada |
|---|---|
| No hay segundo factor (2FA) | Agregar TOTP para las cuentas de administrador y RRHH |
| El límite de intentos vive en memoria | Con varios servidores, moverlo a Redis o a la base de datos, o limitar en el proxy |
| Un token robado sirve hasta 30 minutos | La persona puede cerrar todas sus sesiones; usar siempre HTTPS |
| La API no cifra el tráfico por sí misma | Publicarla detrás de un proxy con HTTPS (Render, Railway y Nginx lo hacen) |
| Los datos no se cifran dentro de la base | Usar un proveedor de PostgreSQL con cifrado en reposo y respaldos cifrados |
| El usuario de la base de datos es dueño del esquema | En producción, separar el usuario de migraciones del de la aplicación y quitarle a este los permisos `UPDATE`/`DELETE` sobre `eventos_seguridad` |
| Sin límite general de solicitudes por minuto | Configurar el límite en el proxy o en un WAF |
