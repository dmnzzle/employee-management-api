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
| Actualizar información | Cambia los datos personales, el cargo o el salario |
| Registrar retiros | Conserva los datos de quien deja la organización y lo excluye de la nómina |
| Eliminar registros | Borrado definitivo, reservado al administrador |
| Gestionar departamentos | Crear, consultar, actualizar y eliminar los que no tienen cargos |
| Administrar cargos | Cada cargo pertenece a un departamento y define un salario mínimo y uno máximo |
| Consultar reportes | Nómina por departamento, promedio y mediana salarial por cargo, y antigüedad |

## Tecnologías

| Tecnología | Uso |
|---|---|
| Java 17 y Spring Boot 3.5 | Lógica y servicios REST |
| PostgreSQL 16 | Base de datos |
| Spring Data JPA e Hibernate | Persistencia, relaciones y filtros dinámicos |
| SQL con `JdbcClient` | Reportes agregados |
| Spring Security y JWT | Autenticación y permisos por rol |
| Flyway | Creación y versionado de las tablas |
| Swagger (springdoc-openapi) | Documentación interactiva |
| JUnit 5 y Mockito | Pruebas unitarias y de integración |
| Docker Compose y GitHub Actions | Ejecución local y pruebas automáticas |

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
4. Consulte `GET /api/reportes/departamentos`.
5. Cambie a la cuenta **consulta** y repita el paso 3: el salario, el documento y el teléfono ya no aparecen. Los reportes responden 403.

## Servicios

| Método y ruta | Qué hace | Rol mínimo |
|---|---|---|
| `POST /api/auth/login` | Inicia sesión | Público |
| `GET /api/empleados` | Consulta y filtra | Consulta |
| `GET /api/empleados/{id}` | Consulta un empleado | Consulta |
| `POST /api/empleados` | Registra | RRHH |
| `PUT /api/empleados/{id}` | Actualiza | RRHH |
| `POST /api/empleados/{id}/retiro` | Registra el retiro | RRHH |
| `DELETE /api/empleados/{id}/retiro` | Anula un retiro | RRHH |
| `DELETE /api/empleados/{id}` | Elimina | Administrador |
| `GET /api/departamentos`, `GET /api/cargos` | Consulta la lista o un registro con `/{id}` | Consulta |
| `POST` y `PUT` en departamentos y cargos | Crea y actualiza | RRHH |
| `DELETE` en departamentos y cargos | Elimina si no está en uso | Administrador |
| `GET /api/reportes/departamentos`, `/cargos`, `/antiguedad` | Genera los reportes | RRHH |
| `GET /api/usuarios/yo` | Consulta la cuenta propia | Consulta |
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
    USUARIOS {
        bigint id PK
        varchar correo UK
        varchar clave_hash
        varchar rol
        boolean activo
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
├── security      Tokens, límite de intentos y respuestas 401 y 403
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
- **Las ediciones simultáneas se detectan.** `@Version` evita que una modificación sobrescriba otra realizada al mismo tiempo.

## Pruebas

Son 42: 33 unitarias, que no necesitan base de datos, y 9 de integración, que recorren la API contra PostgreSQL. GitHub Actions las ejecuta todas en cada cambio.

Con Java 17 o superior y Maven instalados:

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
| `PERFIL` | `demo` carga los datos de ejemplo; vacío los omite | `demo` |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Primer administrador, sin el perfil demo | |
| `JWT_SECRET` | Clave de firma, mínimo 32 caracteres | Temporal en cada arranque |
| `DB_PASSWORD` | Contraseña de PostgreSQL | `empleados` |
| `API_PORT`, `DB_PORT` | Puertos locales | `8082`, `5434` |

El perfil `demo` usa contraseñas públicas. En un servidor, déjelo vacío y defina sus propias credenciales.

## Limitaciones

- No guarda el historial de cambios de cargo o salario.
- Las personas no pueden cambiar la contraseña de su cuenta; la define el administrador al crearla.
- El límite de intentos de inicio de sesión se guarda en memoria y no se comparte entre varios servidores.

## Autor

Jhony Santiago Cifuentes Barrera, [@dmnzzle](https://github.com/dmnzzle)
