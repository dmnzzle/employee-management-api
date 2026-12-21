package com.gestion.empleados.service;

import com.gestion.empleados.dto.EmpleadoRequest;
import com.gestion.empleados.dto.EmpleadoResponse;
import com.gestion.empleados.dto.FiltroEmpleados;
import com.gestion.empleados.dto.HistorialResponse;
import com.gestion.empleados.dto.PaginaResponse;
import com.gestion.empleados.entity.Cargo;
import com.gestion.empleados.entity.Empleado;
import com.gestion.empleados.entity.HistorialEmpleado;
import com.gestion.empleados.entity.TipoCambio;
import com.gestion.empleados.entity.TipoEvento;
import com.gestion.empleados.exception.RecursoNoEncontradoException;
import com.gestion.empleados.exception.ReglaNegocioException;
import com.gestion.empleados.exception.SolicitudInvalidaException;
import com.gestion.empleados.exception.VersionDesactualizadaException;
import com.gestion.empleados.repository.EmpleadoRepository;
import com.gestion.empleados.repository.HistorialEmpleadoRepository;
import com.gestion.empleados.repository.UsuarioRepository;
import com.gestion.empleados.security.UsuarioActual;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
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
    private final HistorialEmpleadoRepository historial;
    private final UsuarioRepository usuarios;
    private final AuditoriaService auditoria;
    private final Clock reloj;

    public EmpleadoService(EmpleadoRepository empleados, CargoService cargos, HistorialEmpleadoRepository historial,
                           UsuarioRepository usuarios, AuditoriaService auditoria, Clock reloj) {
        this.empleados = empleados;
        this.cargos = cargos;
        this.historial = historial;
        this.usuarios = usuarios;
        this.auditoria = auditoria;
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

    @Transactional(readOnly = true)
    public List<HistorialResponse> historial(Long id) {
        buscar(id);
        return historial.findByEmpleadoIdOrderByFechaAscIdAsc(id).stream().map(HistorialResponse::desde).toList();
    }

    @Transactional
    public EmpleadoResponse registrar(EmpleadoRequest datos, UsuarioActual actual) {
        Cargo cargo = cargos.buscar(datos.cargoId());
        String documento = normalizarDocumento(datos.documento());
        String correo = UsuarioService.normalizar(datos.correo());
        exigirDatosUnicos(documento, correo, null);
        Instant ahora = reloj.instant();
        Empleado empleado = empleados.save(new Empleado(documento, datos.nombres().trim(),
                datos.apellidos().trim(), correo, Textos.opcional(datos.telefono()), cargo, datos.salario(),
                datos.fechaIngreso(), ahora));
        anotar(empleado, TipoCambio.INGRESO, null,
                "Cargo: %s; salario: %s".formatted(cargo.getNombre(), monto(datos.salario())), actual, ahora);
        return EmpleadoResponse.desde(empleado, true);
    }

    /**
     * Solo actualiza si el cliente conoce la versión vigente del registro. Así, quien editó con datos
     * viejos no borra sin saberlo lo que otra persona guardó entre su consulta y su modificación.
     */
    @Transactional
    public EmpleadoResponse actualizar(Long id, long versionEsperada, EmpleadoRequest datos, UsuarioActual actual) {
        Empleado empleado = buscar(id);
        if (empleado.getVersion() != versionEsperada) {
            throw new VersionDesactualizadaException();
        }
        Cargo cargo = cargos.buscar(datos.cargoId());
        String documento = normalizarDocumento(datos.documento());
        String correo = UsuarioService.normalizar(datos.correo());
        exigirDatosUnicos(documento, correo, id);

        Cargo cargoAnterior = empleado.getCargo();
        BigDecimal salarioAnterior = empleado.getSalario();
        Instant ahora = reloj.instant();
        empleado.actualizar(documento, datos.nombres().trim(), datos.apellidos().trim(), correo,
                Textos.opcional(datos.telefono()), cargo, datos.salario(), datos.fechaIngreso(), ahora);

        if (!cargoAnterior.getId().equals(cargo.getId())) {
            anotar(empleado, TipoCambio.CAMBIO_CARGO, cargoAnterior.getNombre(), cargo.getNombre(), actual, ahora);
        }
        if (salarioAnterior.compareTo(datos.salario()) != 0) {
            anotar(empleado, TipoCambio.CAMBIO_SALARIO, monto(salarioAnterior), monto(datos.salario()), actual, ahora);
        }
        return conVersionActual(empleado);
    }

    /** Conserva el registro de quien deja la organización. */
    @Transactional
    public EmpleadoResponse retirar(Long id, LocalDate fecha, UsuarioActual actual) {
        Empleado empleado = buscar(id);
        Instant ahora = reloj.instant();
        empleado.retirar(fecha, LocalDate.now(reloj), ahora);
        anotar(empleado, TipoCambio.RETIRO, null, fecha.toString(), actual, ahora);
        return conVersionActual(empleado);
    }

    @Transactional
    public EmpleadoResponse anularRetiro(Long id, UsuarioActual actual) {
        Empleado empleado = buscar(id);
        LocalDate fechaAnulada = empleado.getFechaRetiro();
        Instant ahora = reloj.instant();
        empleado.anularRetiro(ahora);
        anotar(empleado, TipoCambio.ANULACION_RETIRO, String.valueOf(fechaAnulada), null, actual, ahora);
        return conVersionActual(empleado);
    }

    /** Borra el registro y su historial de forma definitiva. Para quien deja la organización se usa el retiro. */
    @Transactional
    public void eliminar(Long id) {
        Empleado empleado = buscar(id);
        historial.deleteByEmpleadoId(id);
        empleados.delete(empleado);
        auditoria.registrar(TipoEvento.EMPLEADO_ELIMINADO, null,
                "Empleado %d: %s %s".formatted(id, empleado.getNombres(), empleado.getApellidos()));
    }

    private Empleado buscar(Long id) {
        return empleados.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("un empleado", id));
    }

    private void anotar(Empleado empleado, TipoCambio tipo, String anterior, String nuevo, UsuarioActual actual,
                        Instant ahora) {
        historial.save(new HistorialEmpleado(empleado, tipo, anterior, nuevo,
                usuarios.getReferenceById(actual.id()), ahora));
    }

    /** Escribe los cambios para que la respuesta lleve la versión nueva, la que el cliente usará después. */
    private EmpleadoResponse conVersionActual(Empleado empleado) {
        empleados.flush();
        return EmpleadoResponse.desde(empleado, true);
    }

    /** "3000.00" y "3000" se escriben igual en el historial. */
    private static String monto(BigDecimal valor) {
        return valor.stripTrailingZeros().toPlainString();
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
