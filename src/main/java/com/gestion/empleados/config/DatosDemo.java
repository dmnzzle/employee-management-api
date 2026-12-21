package com.gestion.empleados.config;

import com.gestion.empleados.dto.CargoRequest;
import com.gestion.empleados.dto.DepartamentoRequest;
import com.gestion.empleados.dto.EmpleadoRequest;
import com.gestion.empleados.dto.EmpleadoResponse;
import com.gestion.empleados.entity.Rol;
import com.gestion.empleados.repository.DepartamentoRepository;
import com.gestion.empleados.repository.UsuarioRepository;
import com.gestion.empleados.security.UsuarioActual;
import com.gestion.empleados.service.CargoService;
import com.gestion.empleados.service.DepartamentoService;
import com.gestion.empleados.service.EmpleadoService;
import com.gestion.empleados.service.UsuarioService;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Cuentas y datos ficticios para probar la API en el equipo local. No usar este perfil en un servidor. */
@Component
@Profile("demo")
public class DatosDemo implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(DatosDemo.class);
    private static final String CLAVE_DEMO = "DemoEmpleados2026";

    private final UsuarioRepository usuarios;
    private final DepartamentoRepository departamentos;
    private final UsuarioService usuarioService;
    private final DepartamentoService departamentoService;
    private final CargoService cargoService;
    private final EmpleadoService empleadoService;
    private final Clock reloj;
    /** Cuenta a la que se atribuyen los cambios de ejemplo en el historial. */
    private UsuarioActual autor;

    public DatosDemo(UsuarioRepository usuarios, DepartamentoRepository departamentos,
                     UsuarioService usuarioService, DepartamentoService departamentoService,
                     CargoService cargoService, EmpleadoService empleadoService, Clock reloj) {
        this.usuarios = usuarios;
        this.departamentos = departamentos;
        this.usuarioService = usuarioService;
        this.departamentoService = departamentoService;
        this.cargoService = cargoService;
        this.empleadoService = empleadoService;
        this.reloj = reloj;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments argumentos) {
        LOG.warn("Perfil demo activo: hay cuentas con una contraseña pública");
        crearCuenta("Administración de prueba", "admin@demo.local", Rol.ADMIN);
        crearCuenta("Recursos Humanos de prueba", "rrhh@demo.local", Rol.RRHH);
        crearCuenta("Consulta de prueba", "consulta@demo.local", Rol.CONSULTA);
        if (departamentos.count() == 0) {
            crearOrganizacion();
        }
    }

    private void crearOrganizacion() {
        autor = usuarios.findByCorreo("rrhh@demo.local")
                .map(cuenta -> new UsuarioActual(cuenta.getId(), cuenta.getRol()))
                .orElseThrow();
        Long tecnologia = departamento("Tecnología", "Desarrollo, infraestructura y soporte");
        Long personas = departamento("Recursos Humanos", "Selección, bienestar y nómina");
        Long ventas = departamento("Ventas", "Atención comercial y cuentas");
        Long finanzas = departamento("Finanzas", "Contabilidad y tesorería");

        Long desarrollador = cargo("Desarrollador backend", tecnologia, 4_500_000, 9_000_000);
        Long soporte = cargo("Analista de soporte", tecnologia, 2_200_000, 4_000_000);
        Long lider = cargo("Líder técnico", tecnologia, 8_000_000, 13_000_000);
        Long generalista = cargo("Analista de personal", personas, 2_800_000, 5_000_000);
        Long asesor = cargo("Asesor comercial", ventas, 1_900_000, 3_800_000);
        Long coordinador = cargo("Coordinador de ventas", ventas, 4_000_000, 6_500_000);
        Long contador = cargo("Contador", finanzas, 4_200_000, 7_500_000);

        empleado(1, "Valentina", "Rojas Mejía", desarrollador, 6_800_000, 26);
        Long samuel = empleado(2, "Samuel", "Castro León", desarrollador, 5_400_000, 8);
        empleado(3, "Isabella", "Moreno Díaz", lider, 10_500_000, 70);
        empleado(4, "Mateo", "Herrera Gil", soporte, 2_900_000, 15);
        empleado(5, "Luciana", "Pardo Ríos", soporte, 2_500_000, 4);
        empleado(6, "Daniela", "Suárez Peña", generalista, 3_900_000, 41);
        empleado(7, "Nicolás", "Vargas Ortiz", asesor, 2_300_000, 11);
        empleado(8, "Gabriela", "Muñoz Arias", asesor, 2_750_000, 30);
        empleado(9, "Emilio", "Salazar Cano", coordinador, 5_200_000, 52);
        empleado(10, "Antonia", "Lozano Vera", contador, 5_900_000, 64);
        Long retirado = empleado(11, "Joaquín", "Nieto Franco", asesor, 2_100_000, 38);
        empleadoService.retirar(retirado, LocalDate.now(reloj).minusMonths(3), autor);

        // Un aumento de salario, para que el historial de ejemplo muestre un cambio.
        EmpleadoResponse actual = empleadoService.obtener(samuel, autor);
        empleadoService.actualizar(samuel, actual.version(), new EmpleadoRequest(actual.documento(),
                actual.nombres(), actual.apellidos(), actual.correo(), actual.telefono(), actual.cargo().id(),
                BigDecimal.valueOf(6_000_000), actual.fechaIngreso()), autor);
    }

    private void crearCuenta(String nombre, String correo, Rol rol) {
        if (!usuarios.existsByCorreo(correo)) {
            usuarioService.crear(nombre, correo, CLAVE_DEMO, rol);
        }
    }

    private Long departamento(String nombre, String descripcion) {
        return departamentoService.crear(new DepartamentoRequest(nombre, descripcion)).id();
    }

    private Long cargo(String nombre, Long departamentoId, long minimo, long maximo) {
        return cargoService.crear(new CargoRequest(nombre, departamentoId,
                BigDecimal.valueOf(minimo), BigDecimal.valueOf(maximo))).id();
    }

    private Long empleado(int numero, String nombres, String apellidos, Long cargoId, long salario, int meses) {
        return empleadoService.registrar(new EmpleadoRequest("DEMO-%04d".formatted(1000 + numero), nombres, apellidos,
                "empleado%02d@example.com".formatted(numero), null, cargoId, BigDecimal.valueOf(salario),
                LocalDate.now(reloj).minusMonths(meses)), autor).id();
    }
}
