package com.gestion.empleados.integracion;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gestion.empleados.entity.Rol;
import com.gestion.empleados.service.UsuarioService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/**
 * Recorre la API completa, incluidas la seguridad y las consultas SQL, contra PostgreSQL.
 * Requiere una base de datos disponible: se activa con PRUEBAS_INTEGRACION=true.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@EnabledIfEnvironmentVariable(named = "PRUEBAS_INTEGRACION", matches = "true")
class ApiIntegracionTest {

    private static final String CLAVE = "UnaClaveSegura2026";

    @Autowired
    private MockMvc api;
    @Autowired
    private ObjectMapper json;
    @Autowired
    private UsuarioService usuarios;
    @Autowired
    private EntityManager entidades;

    private String admin;
    private String rrhh;
    private String consulta;
    private Long consultaId;
    private long tecnologia;
    private long ventas;
    private long desarrollador;
    private long asesor;

    @BeforeEach
    void prepararOrganizacion() throws Exception {
        usuarios.crear("Ana", "ana@prueba.local", CLAVE, Rol.ADMIN);
        usuarios.crear("Rosa", "rosa@prueba.local", CLAVE, Rol.RRHH);
        consultaId = usuarios.crear("Carlos", "carlos@prueba.local", CLAVE, Rol.CONSULTA).id();
        admin = entrar("ana@prueba.local");
        rrhh = entrar("rosa@prueba.local");
        consulta = entrar("carlos@prueba.local");
        tecnologia = crear("/api/departamentos", "{\"nombre\": \"Tecnología de prueba\"}");
        ventas = crear("/api/departamentos", "{\"nombre\": \"Ventas de prueba\"}");
        desarrollador = crearCargo("Desarrollador", tecnologia);
        asesor = crearCargo("Asesor", ventas);
    }

    @Test
    void recorreElCicloDeUnEmpleado() throws Exception {
        long id = crearEmpleado(1, "Laura", "Gómez", desarrollador, 3000, "2024-01-15");
        String ruta = "/api/empleados/" + id;

        enviar(put(ruta), rrhh, empleado(1, "Laura", "Gómez Paz", asesor, 4000, "2024-01-15"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.apellidos").value("Gómez Paz"))
                .andExpect(jsonPath("$.departamento.nombre").value("Ventas de prueba"));
        enviar(post(ruta + "/retiro"), rrhh, "{\"fecha\": \"2024-06-30\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("RETIRADO"));
        enviar(put(ruta), rrhh, empleado(1, "Laura", "Gómez", asesor, 4000, "2024-01-15"))
                .andExpect(status().isConflict());
        borrar(ruta + "/retiro", rrhh).andExpect(status().isOk()).andExpect(jsonPath("$.fechaRetiro").doesNotExist());

        borrar(ruta, rrhh).andExpect(status().isForbidden());
        borrar(ruta, admin).andExpect(status().isNoContent());
        consultar(ruta, rrhh).andExpect(status().isNotFound());
    }

    @Test
    void filtraYCombinaCriterios() throws Exception {
        crearEmpleado(1, "Laura", "Gómez", desarrollador, 3000, "2020-01-15");
        crearEmpleado(2, "Luis", "Gómez", asesor, 3000, "2023-05-10");
        long retirado = crearEmpleado(3, "Marta", "Díaz", asesor, 3000, "2021-03-01");
        enviar(post("/api/empleados/" + retirado + "/retiro"), rrhh, "{\"fecha\": \"2022-03-01\"}")
                .andExpect(status().isOk());

        esperarTotal("departamentoId=" + tecnologia, 1);
        esperarTotal("departamentoId=" + ventas, 2);
        esperarTotal("cargoId=" + asesor + "&estado=ACTIVO", 1);
        esperarTotal("departamentoId=" + ventas + "&cargoId=" + desarrollador, 0);
        esperarTotal("departamentoId=" + ventas + "&estado=RETIRADO", 1);
        esperarTotal("departamentoId=" + ventas + "&ingresoDesde=2023-05-10&ingresoHasta=2023-05-10", 1);
        esperarTotal("texto=LUIS GÓMEZ&cargoId=" + asesor, 1);
        esperarTotal("texto=prueba-0003", 1);
        esperarTotal("texto=%&cargoId=" + asesor, 0);

        consultar("/api/empleados?departamentoId=" + ventas + "&tamano=1", rrhh)
                .andExpect(jsonPath("$.contenido", hasSize(1)))
                .andExpect(jsonPath("$.contenido[0].apellidos").value("Díaz"))
                .andExpect(jsonPath("$.totalPaginas").value(2));
    }

    @Test
    void elRolDeConsultaNoVeNiBuscaDatosReservados() throws Exception {
        long id = crearEmpleado(1, "Laura", "Gómez", desarrollador, 3000, "2020-01-15");

        consultar("/api/empleados/" + id, consulta)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombres").value("Laura"))
                .andExpect(jsonPath("$.salario").doesNotExist())
                .andExpect(jsonPath("$.documento").doesNotExist());
        consultar("/api/empleados?texto=PRUEBA-0001", consulta).andExpect(jsonPath("$.totalElementos").value(0));
        consultar("/api/cargos/" + desarrollador, consulta).andExpect(jsonPath("$.salarioMaximo").doesNotExist());
        consultar("/api/reportes/departamentos", consulta)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").value("Permiso insuficiente"));
        enviar(post("/api/empleados"), consulta, empleado(2, "X", "Y", desarrollador, 3000, "2020-01-15"))
                .andExpect(status().isForbidden());
        consultar("/api/usuarios", rrhh).andExpect(status().isForbidden());
    }

    @Test
    void protegeLasRelacionesEntreRegistros() throws Exception {
        crearEmpleado(1, "Laura", "Gómez", desarrollador, 3000, "2020-01-15");

        borrar("/api/departamentos/" + tecnologia, admin).andExpect(status().isConflict());
        borrar("/api/cargos/" + desarrollador, admin).andExpect(status().isConflict());
        enviar(put("/api/cargos/" + desarrollador), rrhh, cargo("Desarrollador", tecnologia, 3500, 5000))
                .andExpect(status().isConflict());
        borrar("/api/cargos/" + asesor, admin).andExpect(status().isNoContent());
        borrar("/api/departamentos/" + ventas, admin).andExpect(status().isNoContent());
    }

    @Test
    void rechazaDatosInvalidosORepetidos() throws Exception {
        crearEmpleado(1, "Laura", "Gómez", desarrollador, 3000, "2020-01-15");

        enviar(post("/api/empleados"), rrhh, empleado(1, "Otra", "Persona", asesor, 3000, "2020-01-15"))
                .andExpect(status().isConflict());
        enviar(post("/api/empleados"), rrhh, empleado(2, "Otra", "Persona", asesor, 9000, "2020-01-15"))
                .andExpect(status().isConflict());
        enviar(post("/api/empleados"), rrhh, "{\"nombres\": \" \", \"correo\": \"no-es-correo\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombres").exists())
                .andExpect(jsonPath("$.errores.correo").exists())
                .andExpect(jsonPath("$.errores.cargoId").exists());
        enviar(post("/api/departamentos"), rrhh, "{\"nombre\": \"VENTAS de prueba\"}")
                .andExpect(status().isConflict());
        consultar("/api/empleados?estado=OTRO", rrhh)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Solicitud inválida"));
        consultar("/api/empleados?tamano=500", rrhh).andExpect(status().isBadRequest());
    }

    @Test
    void calculaLosReportesSoloConEmpleadosActivos() throws Exception {
        crearEmpleado(1, "Laura", "Gómez", desarrollador, 2000, "2010-01-15");
        crearEmpleado(2, "Luis", "Rey", desarrollador, 2500, "2010-01-15");
        crearEmpleado(3, "Marta", "Díaz", desarrollador, 4500, "2010-01-15");
        long retirado = crearEmpleado(4, "Pedro", "Sanz", desarrollador, 5000, "2010-01-15");
        enviar(post("/api/empleados/" + retirado + "/retiro"), rrhh, "{\"fecha\": \"2012-01-01\"}")
                .andExpect(status().isOk());
        entidades.flush();

        String departamento = "$[?(@.departamentoId == " + tecnologia + ")]";
        consultar("/api/reportes/departamentos", rrhh)
                .andExpect(status().isOk())
                .andExpect(jsonPath(departamento + ".activos").value(3))
                .andExpect(jsonPath(departamento + ".retirados").value(1))
                .andExpect(jsonPath(departamento + ".nominaMensual").value(9000.0))
                .andExpect(jsonPath(departamento + ".salarioPromedio").value(3000.0));
        consultar("/api/reportes/cargos", rrhh)
                .andExpect(jsonPath("$[?(@.cargoId == " + desarrollador + ")].salarioMediana").value(2500.0));
        consultar("/api/reportes/antiguedad", rrhh).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(4)));
    }

    @Test
    void exigeUnaSesionVigente() throws Exception {
        api.perform(get("/api/empleados"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("No autenticado"));
        consultar("/api/usuarios/yo", consulta).andExpect(status().isOk());
        enviar(put("/api/usuarios/" + consultaId), admin, "{\"rol\": \"CONSULTA\", \"activo\": false}")
                .andExpect(status().isOk());
        consultar("/api/usuarios/yo", consulta).andExpect(status().isUnauthorized());
    }

    @Test
    void bloqueaElInicioDeSesionTrasCincoFallos() throws Exception {
        String credenciales = "{\"correo\": \"bloqueo@prueba.local\", \"clave\": \"incorrecta\"}";
        for (int intento = 0; intento < 5; intento++) {
            enviar(post("/api/auth/login"), null, credenciales).andExpect(status().isUnauthorized());
        }
        enviar(post("/api/auth/login"), null, credenciales)
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));
    }

    @Test
    void publicaLaDocumentacionSinIniciarSesion() throws Exception {
        api.perform(get("/")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/swagger-ui.html"));
        api.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/empleados'].get").exists());
    }

    private void esperarTotal(String filtros, int total) throws Exception {
        MockHttpServletRequestBuilder solicitud = get("/api/empleados").header("Authorization", "Bearer " + rrhh);
        for (String filtro : filtros.split("&")) {
            String[] partes = filtro.split("=", 2);
            solicitud.param(partes[0], partes[1]);
        }
        api.perform(solicitud).andExpect(status().isOk()).andExpect(jsonPath("$.totalElementos").value(total));
    }

    private long crearCargo(String nombre, long departamentoId) throws Exception {
        return crear("/api/cargos", cargo(nombre, departamentoId, 2000, 5000));
    }

    private long crearEmpleado(int numero, String nombres, String apellidos, long cargoId, int salario,
                               String ingreso) throws Exception {
        return crear("/api/empleados", empleado(numero, nombres, apellidos, cargoId, salario, ingreso));
    }

    private long crear(String ruta, String cuerpo) throws Exception {
        String respuesta = enviar(post(ruta), rrhh, cuerpo).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(respuesta).get("id").asLong();
    }

    private static String cargo(String nombre, long departamentoId, int minimo, int maximo) {
        return """
                {"nombre": "%s", "departamentoId": %d, "salarioMinimo": %d, "salarioMaximo": %d}
                """.formatted(nombre, departamentoId, minimo, maximo);
    }

    private static String empleado(int numero, String nombres, String apellidos, long cargoId, int salario,
                                   String ingreso) {
        return """
                {"documento": "PRUEBA-%04d", "nombres": "%s", "apellidos": "%s", "correo": "persona%d@prueba.local",
                 "cargoId": %d, "salario": %d, "fechaIngreso": "%s"}
                """.formatted(numero, nombres, apellidos, numero, cargoId, salario, ingreso);
    }

    private String entrar(String correo) throws Exception {
        String respuesta = enviar(post("/api/auth/login"), null,
                "{\"correo\": \"" + correo + "\", \"clave\": \"" + CLAVE + "\"}")
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(respuesta).get("token").asText();
    }

    private ResultActions consultar(String ruta, String token) throws Exception {
        return api.perform(get(ruta).header("Authorization", "Bearer " + token));
    }

    private ResultActions borrar(String ruta, String token) throws Exception {
        return api.perform(delete(ruta).header("Authorization", "Bearer " + token));
    }

    private ResultActions enviar(MockHttpServletRequestBuilder solicitud, String token, String cuerpo) throws Exception {
        if (token != null) {
            solicitud.header("Authorization", "Bearer " + token);
        }
        return api.perform(solicitud.contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }
}
