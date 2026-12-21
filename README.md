# Employee Management API

[![Pruebas](https://github.com/dmnzzle/employee-management-api/actions/workflows/pruebas.yml/badge.svg)](https://github.com/dmnzzle/employee-management-api/actions/workflows/pruebas.yml)

API REST para administrar los empleados de una organización, con sus departamentos, cargos y bandas salariales.

El proyecto cuida dos aspectos propios de los datos de personal: que los registros relacionados nunca se contradigan y que la información reservada, como el salario, solo llegue a quien debe verla.

## Funcionalidades

| Función | Comportamiento |
|---|---|
| Registrar empleados | Valida los datos, impide documentos y correos repetidos, y comprueba que el salario esté en la banda del cargo |
| Consultar empleados | Resultados paginados y ordenados por apellido |
| Filtrar | Por departamento, cargo, estado, fecha de ingreso y texto. Los filtros se combinan |
| Actualizar información | Cambia los datos personales, el cargo o el salario, sin pisar cambios que otra persona guardó antes |
| Consultar el historial | Ingreso, cambios de cargo y de salario, retiros y anulaciones, con quién hizo cada uno |
| Registrar retiros | Conserva los datos de quien deja la organización y lo excluye de la nómina |
| Eliminar registros | Borrado definitivo, reservado al administrador |
| Gestionar departamentos | Crear, consultar, actualizar y eliminar los que no tienen cargos |
| Administrar cargos | Cada cargo pertenece a un departamento y define un salario mínimo y uno máximo |
| Consultar reportes | Nómina por departamento, promedio y mediana salarial por cargo, y antigüedad |
| Cambiar la contraseña | Cada persona cambia la suya; las sesiones abiertas con la anterior se cierran |
| Cerrar sesión | Invalida todos los tokens de la cuenta, en cualquier equipo |
| Restablecer contraseñas | El administrador asigna una nueva a quien la olvidó y cierra sus sesiones |
| Auditar la seguridad | Registro inalterable de inicios de sesión, intentos fallidos, cambios de contraseña y de rol, y eliminaciones |

## Tecnologías

| Tecnología | Uso |
|---|---|
| Java 21 y Spring Boot 3.5 | Lógica y servicios REST |
| PostgreSQL 16 | Base de datos |
| Spring Data JPA e Hibernate | Persistencia, relaciones y filtros dinámicos |
| SQL con `JdbcClient` | Reportes agregados |
| Spring Security y JWT | Autenticación y permisos por rol |
| Flyway | Creación y versionado de las tablas |
| Swagger (springdoc-openapi) | Documentación interactiva |
| Spring Boot Actuator | Estado del servicio en `/actuator/health` |
| JUnit 5 y Mockito | Pruebas unitarias y de integración |
| Docker Compose, GitHub Actions y Dependabot | Ejecución local, pruebas automáticas y dependencias al día |

## Puesta en marcha

Solo requiere [Docker Desktop](https://www.docker.com/products/docker-desktop/) abierto. Desde la carpeta del proyecto:

```bash
docker compose up --build
```

Cuando aparezca `Started EmpleadosApplication`, abra <http://localhost:8082>. La primera vez tarda varios minutos, porque descarga las dependencias.

El entorno local crea 4 departamentos, 7 cargos y 11 empleados ficticios, además de tres cuentas con la contraseña `DemoEmpleados2026`:

| Correo | Rol |
|---|---|
| `admin@demo.local` | Administrador |
| `rrhh@demo.local` | Recursos humanos |
| `consulta@demo.local` | Consulta |

Para detener el sistema, presione `Ctrl + C`. Los datos se conservan; `docker compose down -v` los borra.

## Uso desde Swagger

1. Abra `POST /api/auth/login`, pulse **Try it out** y envíe el correo y la contraseña.
2. Copie el valor de `token` de la respuesta, sin las comillas.
3. Pulse **Authorize**, arriba a la derecha, pegue el token y confirme.

El token dura 60 minutos. Para cambiar de cuenta, repita los pasos con otro correo.

### Recorrido de prueba

Los identificadores corresponden a una base recién creada.

1. Con la cuenta **rrhh**, registre una persona en `POST /api/empleados`:

   ```json
   {
     "documento": "DEMO-2001",
     "nombres": "Mariana",
     "apellidos": "Quintero Vélez",
     "correo": "mariana.quintero@example.com",
     "cargoId": 1,
     "salario": 6500000,
     "fechaIngreso": "2026-02-02"
   }
   ```

2. Envíe otra persona con `"salario": 20000000`. La respuesta es 409, porque supera la banda del cargo.
3. Filtre en `GET /api/empleados` con `departamentoId=1` y `cargoId=1`.
4. Consulte a Mariana en `GET /api/empleados/{id}` y anote el encabezado `ETag` de la respuesta, por ejemplo `"0"`.
5. Súbale el salario con `PUT /api/empleados/{id}`, escribiendo ese valor en el campo `If-Match`. Repita la misma solicitud con el mismo `If-Match`: la respuesta es 412, porque el registro ya cambió.
6. Revise `GET /api/empleados/{id}/historial`: aparecen el ingreso y el cambio de salario. El empleado de ejemplo Samuel Castro trae un aumento registrado.
7. Consulte `GET /api/reportes/departamentos`.
8. Cambie a la cuenta **consulta** y repita el paso 3: el salario, el documento y el teléfono ya no aparecen. Los reportes y el historial responden 403.

## Servicios

| Método y ruta | Qué hace | Rol mínimo |
|---|---|---|
| `POST /api/auth/login` | Inicia sesión | Público |
| `GET /api/empleados` | Consulta y filtra | Consulta |
| `GET /api/empleados/{id}` | Consulta un empleado y entrega su versión en `ETag` | Consulta |
| `GET /api/empleados/{id}/historial` | Consulta los cambios del empleado | RRHH |
| `POST /api/empleados` | Registra | RRHH |
| `PUT /api/empleados/{id}` | Actualiza; exige `If-Match` | RRHH |
| `POST /api/empleados/{id}/retiro` | Registra el retiro | RRHH |
| `DELETE /api/empleados/{id}/retiro` | Anula un retiro | RRHH |
| `DELETE /api/empleados/{id}` | Elimina | Administrador |
| `GET /api/departamentos`, `GET /api/cargos` | Consulta la lista o un registro con `/{id}` | Consulta |
| `POST` y `PUT` en departamentos y cargos | Crea y actualiza | RRHH |
| `DELETE` en departamentos y cargos | Elimina si no está en uso | Administrador |
| `GET /api/reportes/departamentos`, `/cargos`, `/antiguedad` | Genera los reportes | RRHH |
| `GET /api/usuarios/yo` | Consulta la cuenta propia | Consulta |
| `PUT /api/usuarios/yo/clave` | Cambia la contraseña propia y cierra sus sesiones | Consulta |
| `POST /api/usuarios/yo/cerrar-sesiones` | Invalida todos los tokens de la cuenta | Consulta |
| `PUT /api/usuarios/{id}/clave` | Restablece la contraseña de otra cuenta | Administrador |
| `GET /api/auditoria` | Consulta los eventos de seguridad; filtra por `tipo` y `cuentaId` | Administrador |
| `GET /actuator/health` | Indica si el servicio y la base de datos responden | Público |
| `GET`, `POST` y `PUT` en `/api/usuarios` | Administra las cuentas | Administrador |

### Filtros de empleados

| Parámetro | Ejemplo | Filtra por |
|---|---|---|
| `departamentoId` | `1` | Departamento del cargo actual |
| `cargoId` | `2` | Cargo |
| `estado` | `ACTIVO` o `RETIRADO` | Situación laboral |
| `ingresoDesde`, `ingresoHasta` | `2024-01-01` | Fecha de ingreso, con ambos días incluidos |
| `texto` | `rojas` | Nombre completo, correo o documento |
| `pagina`, `tamano` | `0`, `20` | Página y cantidad de resultados, hasta 100 |

## Modelo de datos

```mermaid
erDiagram
    DEPARTAMENTOS ||--o{ CARGOS : tiene
    CARGOS ||--o{ EMPLEADOS : ocupan
    DEPARTAMENTOS {
        bigint id PK
        varchar nombre UK
        varchar descripcion
    }
    CARGOS {
        bigint id PK
        bigint departamento_id FK
        varchar nombre
        numeric salario_minimo
        numeric salario_maximo
    }
    EMPLEADOS {
        bigint id PK
        bigint cargo_id FK
        varchar documento UK
        varchar nombres
        varchar apellidos
        varchar correo UK
        numeric salario
        date fecha_ingreso
        date fecha_retiro
    }
    EMPLEADOS ||--o{ HISTORIAL_EMPLEADOS : registra
    HISTORIAL_EMPLEADOS {
        bigint id PK
        bigint empleado_id FK
        bigint usuario_id FK
        timestamptz fecha
        varchar tipo
        varchar valor_anterior
        varchar valor_nuevo
    }
    USUARIOS {
        bigint id PK
        varchar correo UK
        varchar clave_hash
        varchar rol
        boolean activo
        int sesion
    }
```

El empleado se relaciona con un cargo, y el cargo, con un departamento. El departamento no se repite en la tabla de empleados, de modo que nadie puede quedar en Ventas con un cargo de Tecnología. `USUARIOS` contiene las cuentas de acceso y es independiente del personal registrado.

## Consultas SQL

Los reportes se calculan en PostgreSQL, sin traer cada empleado a la aplicación. El de departamentos incluye también los que aún no tienen personal y calcula qué parte de la nómina representa cada uno:

```sql
WITH resumen AS (
    SELECT d.id, d.nombre,
           COUNT(e.id) FILTER (WHERE e.fecha_retiro IS NULL)    AS activos,
           SUM(e.salario) FILTER (WHERE e.fecha_retiro IS NULL) AS nomina
    FROM departamentos d
    LEFT JOIN cargos c ON c.departamento_id = d.id
    LEFT JOIN empleados e ON e.cargo_id = c.id
    GROUP BY d.id, d.nombre
)
SELECT nombre, activos, nomina,
       ROUND(100 * nomina / SUM(nomina) OVER (), 1) AS participacion
FROM resumen
ORDER BY nomina DESC NULLS LAST;
```

Las consultas completas están en [`ReporteService`](src/main/java/com/gestion/empleados/service/ReporteService.java).

## Arquitectura

```text
src/main/java/com/gestion/empleados
├── controller    Rutas, validación de entrada y permisos por rol
├── service       Casos de uso, transacciones, filtros y reportes
├── entity        Modelo y reglas propias de cada registro
├── repository    Acceso a datos con Spring Data JPA
├── security      Tokens, encabezados, límites de intentos y de tamaño, respuestas 401 y 403
├── exception     Errores con el formato Problem Details (RFC 9457)
├── dto           Datos que entran y salen de la API
└── config        Datos de ejemplo, Swagger y zona horaria
```

### Decisiones de diseño

- **Las reglas se protegen dos veces.** El servicio responde con un mensaje claro, y las restricciones de PostgreSQL impiden duplicados y relaciones inválidas aunque dos solicitudes lleguen al mismo tiempo.
- **Retirar no es eliminar.** El retiro guarda la fecha y conserva el registro. El borrado queda para corregir errores.
- **Los datos reservados se filtran en el servidor.** El rol de consulta tampoco puede descubrir un documento usando la búsqueda.
- **Los permisos se revisan en cada solicitud.** Al desactivar una cuenta, su token deja de servir de inmediato.
- **Las consultas evitan el problema N+1.** La lista de empleados trae el cargo y el departamento en la misma consulta.
- **Nadie pisa cambios ajenos sin saberlo.** `GET` entrega la versión del registro en `ETag` y `PUT` la exige en `If-Match`. Si alguien guardó antes, la respuesta es 412 y hay que consultar de nuevo; sin `If-Match`, es 428. Además, `@Version` detecta dos guardados en el mismo instante.
- **Los cambios sensibles quedan registrados.** El historial guarda el ingreso, los cambios de cargo y salario, los retiros y sus anulaciones, con la fecha y la cuenta responsable. Sus filas no se modifican.
- **Cambiar la contraseña cierra las sesiones.** Cada token lleva el número de sesión de la cuenta; al cambiar la contraseña ese número aumenta y los tokens anteriores dejan de servir.
- **El límite de intentos tiene dos niveles.** Cinco fallos bloquean una cuenta desde una dirección, y treinta fallos bloquean la dirección completa, aunque pruebe correos distintos. El cambio de contraseña comparte el mismo límite, para que un token robado no sirva para adivinar la contraseña actual.

Las medidas de seguridad completas, los riesgos que quedan y cómo reportar una vulnerabilidad están en [SECURITY.md](SECURITY.md).

## Pruebas

Son 63: 48 unitarias, que no necesitan base de datos, y 15 de integración, que recorren la API contra PostgreSQL. GitHub Actions las ejecuta todas en cada cambio, y CodeQL analiza el código en busca de vulnerabilidades.

Con Java 21 y Maven instalados:

```bash
mvn test
```

Para incluir las de integración en Linux o macOS:

```bash
docker compose up -d db
PRUEBAS_INTEGRACION=true mvn verify
```

En PowerShell, defina la variable con `$env:PRUEBAS_INTEGRACION="true"` antes de ejecutar `mvn verify`.

## Configuración

Para usar valores propios, copie `.env.example` como `.env`.

| Variable | Uso | Valor inicial |
|---|---|---|
| `PERFIL` | `demo` carga los datos de ejemplo; `produccion`, para un servidor detrás de un proxy; vacío no aplica ninguno | `demo` |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Primer administrador, sin el perfil demo. La contraseña debe cumplir la política | |
| `JWT_SECRET` | Clave de firma: genérela con `openssl rand -base64 48` | Temporal en cada arranque; obligatoria con `produccion` |
| `JWT_DURACION` | Vigencia de cada token | `30m` |
| `DOCUMENTACION_ACTIVA` | Muestra Swagger | `true`; `false` con `produccion` |
| `DB_PASSWORD` | Contraseña de PostgreSQL | `empleados` |
| `API_PORT`, `DB_PORT` | Puertos locales | `8082`, `5434` |

El perfil `demo` usa contraseñas públicas. En un servidor, use `PERFIL=produccion` y defina sus propias credenciales. Ese perfil no arranca sin `JWT_SECRET`, oculta Swagger salvo que `DOCUMENTACION_ACTIVA=true`, y toma la IP del cliente del encabezado `X-Forwarded-For`, que agrega el proxy; sin él, el límite de intentos vería a todos los usuarios como una sola dirección. No lo active si la API recibe conexiones directas, porque ese encabezado se puede falsificar.

## Limitaciones

- El historial registra el cargo, el salario y los retiros, pero no los cambios de datos personales como el teléfono.
- Si alguien olvida su contraseña, no hay recuperación por correo: un administrador debe restablecerla.
- No hay segundo factor de autenticación (2FA).
- El límite de intentos de inicio de sesión se guarda en memoria y no se comparte entre varios servidores.
- Las pruebas de integración necesitan un PostgreSQL ya iniciado con `docker compose up -d db`.

## Autor

Jhony Santiago Cifuentes Barrera, [@dmnzzle](https://github.com/dmnzzle)
