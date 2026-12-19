package com.gestion.empleados.service;

import com.gestion.empleados.dto.EmpleadoRequest;
import com.gestion.empleados.dto.EmpleadoResponse;
import com.gestion.empleados.dto.FiltroEmpleados;
import com.gestion.empleados.dto.PaginaResponse;
import com.gestion.empleados.entity.Cargo;
import com.gestion.empleados.entity.Empleado;
import com.gestion.empleados.exception.RecursoNoEncontradoException;
import com.gestion.empleados.exception.ReglaNegocioException;
import com.gestion.empleados.exception.SolicitudInvalidaException;
import com.gestion.empleados.repository.EmpleadoRepository;
import com.gestion.empleados.security.UsuarioActual;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmpleadoService {

    private final EmpleadoRepository empleados;
    private final CargoService cargos;
    private final Clock reloj;

    public EmpleadoService(EmpleadoRepository empleados, CargoService cargos, Clock reloj) {
        this.empleados = empleados;
        this.cargos = cargos;
        this.reloj = reloj;
    }

    @Transactional(readOnly = true)
    public PaginaResponse<EmpleadoResponse> consultar(FiltroEmpleados filtro, int pagina, int tamano,
                                                      UsuarioActual actual) {
        if (filtro.ingresoDesde() != null && filtro.ingresoHasta() != null
                && filtro.ingresoDesde().isAfter(filtro.ingresoHasta())) {
            throw new SolicitudInvalidaException("La fecha inicial no puede ser posterior a la final");
        }
        PageRequest orden = PageRequest.of(pagina, tamano, Sort.by("apellidos", "nombres", "id"));
        return PaginaResponse.desde(
                empleados.findAll(CondicionesEmpleado.segun(filtro, actual.gestiona()), orden)
                        .map(empleado -> EmpleadoResponse.desde(empleado, actual.gestiona())));
    }

    @Transactional(readOnly = true)
    public EmpleadoResponse obtener(Long id, UsuarioActual actual) {
        return EmpleadoResponse.desde(buscar(id), actual.gestiona());
    }

    @Transactional
    public EmpleadoResponse registrar(EmpleadoRequest datos) {
        Cargo cargo = cargos.buscar(datos.cargoId());
        String documento = normalizarDocumento(datos.documento());
        String correo = UsuarioService.normalizar(datos.correo());
        exigirDatosUnicos(documento, correo, null);
        return EmpleadoResponse.desde(empleados.save(new Empleado(documento, datos.nombres().trim(),
                datos.apellidos().trim(), correo, Textos.opcional(datos.telefono()), cargo, datos.salario(),
                datos.fechaIngreso(), reloj.instant())), true);
    }

    @Transactional
    public EmpleadoResponse actualizar(Long id, EmpleadoRequest datos) {
        Empleado empleado = buscar(id);
        Cargo cargo = cargos.buscar(datos.cargoId());
        String documento = normalizarDocumento(datos.documento());
        String correo = UsuarioService.normalizar(datos.correo());
        exigirDatosUnicos(documento, correo, id);
        empleado.actualizar(documento, datos.nombres().trim(), datos.apellidos().trim(), correo,
                Textos.opcional(datos.telefono()), cargo, datos.salario(), datos.fechaIngreso(), reloj.instant());
        return EmpleadoResponse.desde(empleado, true);
    }

    /** Conserva el registro de quien deja la organización. */
    @Transactional
    public EmpleadoResponse retirar(Long id, LocalDate fecha) {
        Empleado empleado = buscar(id);
        empleado.retirar(fecha, LocalDate.now(reloj), reloj.instant());
        return EmpleadoResponse.desde(empleado, true);
    }

    @Transactional
    public EmpleadoResponse anularRetiro(Long id) {
        Empleado empleado = buscar(id);
        empleado.anularRetiro(reloj.instant());
        return EmpleadoResponse.desde(empleado, true);
    }

    /** Borra el registro de forma definitiva. Para quien deja la organización se usa el retiro. */
    @Transactional
    public void eliminar(Long id) {
        empleados.delete(buscar(id));
    }

    private Empleado buscar(Long id) {
        return empleados.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("un empleado", id));
    }

    private void exigirDatosUnicos(String documento, String correo, Long idPropio) {
        if (esDeOtro(empleados.findByDocumento(documento), idPropio)) {
            throw new ReglaNegocioException("Ya existe un empleado con ese documento");
        }
        if (esDeOtro(empleados.findByCorreo(correo), idPropio)) {
            throw new ReglaNegocioException("Ya existe un empleado con ese correo");
        }
    }

    private static boolean esDeOtro(Optional<Empleado> encontrado, Long idPropio) {
        return encontrado.filter(empleado -> !empleado.getId().equals(idPropio)).isPresent();
    }

    private static String normalizarDocumento(String documento) {
        return documento.toUpperCase(Locale.ROOT);
    }
}
