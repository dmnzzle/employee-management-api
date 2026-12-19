package com.gestion.empleados.service;

import static com.gestion.empleados.service.DatosPrueba.CONSULTA;
import static com.gestion.empleados.service.DatosPrueba.HOY;
import static com.gestion.empleados.service.DatosPrueba.INGRESO;
import static com.gestion.empleados.service.DatosPrueba.RRHH;
import static com.gestion.empleados.service.DatosPrueba.solicitud;
import static com.gestion.empleados.service.DatosPrueba.valor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.gestion.empleados.dto.EmpleadoResponse;
import com.gestion.empleados.dto.FiltroEmpleados;
import com.gestion.empleados.entity.Cargo;
import com.gestion.empleados.entity.Empleado;
import com.gestion.empleados.entity.EstadoEmpleado;
import com.gestion.empleados.exception.RecursoNoEncontradoException;
import com.gestion.empleados.exception.ReglaNegocioException;
import com.gestion.empleados.exception.SolicitudInvalidaException;
import com.gestion.empleados.repository.CargoRepository;
import com.gestion.empleados.repository.DepartamentoRepository;
import com.gestion.empleados.repository.EmpleadoRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class EmpleadoServiceTest {

    private final EmpleadoRepository empleados = mock(EmpleadoRepository.class);
    private final CargoRepository cargos = mock(CargoRepository.class);
    private final CargoService cargoService = new CargoService(cargos, empleados,
            new DepartamentoService(mock(DepartamentoRepository.class), cargos));
    private final EmpleadoService servicio = new EmpleadoService(empleados, cargoService, DatosPrueba.RELOJ);

    private final Cargo cargo = DatosPrueba.cargo(5L, "Analista", DatosPrueba.departamento(3L, "Tecnología"));
    private final Empleado ana = DatosPrueba.empleado(10L, cargo);

    @BeforeEach
    void prepararRepositorios() {
        when(cargos.findById(5L)).thenReturn(Optional.of(cargo));
        when(empleados.findById(10L)).thenReturn(Optional.of(ana));
        when(empleados.save(any())).thenAnswer(llamada -> llamada.getArgument(0));
    }

    @Test
    void registraConDatosNormalizados() {
        EmpleadoResponse respuesta = servicio.registrar(solicitud("doc-77", " Ana@Example.COM ", 5L, 1200));

        ArgumentCaptor<Empleado> guardado = ArgumentCaptor.forClass(Empleado.class);
        verify(empleados).save(guardado.capture());
        assertThat(guardado.getValue().getDocumento()).isEqualTo("DOC-77");
        assertThat(guardado.getValue().getCorreo()).isEqualTo("ana@example.com");
        assertThat(guardado.getValue().getNombres()).isEqualTo("Ana");
        assertThat(guardado.getValue().getTelefono()).isNull();
        assertThat(respuesta.departamento().nombre()).isEqualTo("Tecnología");
        assertThat(respuesta.estado()).isEqualTo(EstadoEmpleado.ACTIVO);
    }

    @Test
    void rechazaDocumentoOCorreoRepetidos() {
        when(empleados.findByDocumento("DOC-10")).thenReturn(Optional.of(ana));
        when(empleados.findByCorreo("ana10@example.com")).thenReturn(Optional.of(ana));

        assertThatThrownBy(() -> servicio.registrar(solicitud("DOC-10", "otra@example.com", 5L, 1200)))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("documento");
        assertThatThrownBy(() -> servicio.registrar(solicitud("DOC-99", "ana10@example.com", 5L, 1200)))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("correo");
        verify(empleados, never()).save(any());
    }

    @Test
    void unEmpleadoConservaSuPropioDocumentoAlActualizarse() {
        when(empleados.findByDocumento("DOC-10")).thenReturn(Optional.of(ana));
        when(empleados.findByCorreo("ana10@example.com")).thenReturn(Optional.of(ana));

        EmpleadoResponse respuesta =
                servicio.actualizar(10L, solicitud("DOC-10", "ana10@example.com", 5L, 1900));

        assertThat(respuesta.salario()).isEqualByComparingTo(valor(1900));
    }

    @Test
    void elSalarioDebeEstarEnLaBandaDelCargoIncluidosSusLimites() {
        assertThat(servicio.registrar(solicitud("DOC-1", "a@example.com", 5L, 1000)).salario())
                .isEqualByComparingTo(valor(1000));
        assertThat(servicio.registrar(solicitud("DOC-2", "b@example.com", 5L, 2000)).salario())
                .isEqualByComparingTo(valor(2000));
        assertThatThrownBy(() -> servicio.registrar(solicitud("DOC-3", "c@example.com", 5L, 2001)))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("1000 a 2000");
        assertThatThrownBy(() -> servicio.registrar(solicitud("DOC-4", "d@example.com", 5L, 999)))
                .isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    void noRegistraEnUnCargoInexistente() {
        assertThatThrownBy(() -> servicio.registrar(solicitud("DOC-1", "a@example.com", 99L, 1200)))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void elRetiroConservaElRegistroYSePuedeAnular() {
        assertThat(servicio.retirar(10L, HOY).estado()).isEqualTo(EstadoEmpleado.RETIRADO);
        assertThat(ana.getFechaRetiro()).isEqualTo(HOY);
        assertThatThrownBy(() -> servicio.retirar(10L, HOY)).isInstanceOf(ReglaNegocioException.class);
        assertThatThrownBy(() -> servicio.actualizar(10L, solicitud("DOC-10", "ana10@example.com", 5L, 1600)))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("retirado");

        assertThat(servicio.anularRetiro(10L).estado()).isEqualTo(EstadoEmpleado.ACTIVO);
        assertThatThrownBy(() -> servicio.anularRetiro(10L)).isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    void laFechaDeRetiroVaDelIngresoAHoy() {
        assertThatThrownBy(() -> servicio.retirar(10L, INGRESO.minusDays(1)))
                .isInstanceOf(SolicitudInvalidaException.class);
        assertThatThrownBy(() -> servicio.retirar(10L, HOY.plusDays(1)))
                .isInstanceOf(SolicitudInvalidaException.class);
        assertThat(ana.getEstado()).isEqualTo(EstadoEmpleado.ACTIVO);
    }

    @Test
    void noSeAnulaElRetiroSiLaBandaYaNoIncluyeElSalario() {
        servicio.retirar(10L, HOY);
        cargo.actualizar("Analista", cargo.getDepartamento(), valor(1800), valor(2500));

        assertThatThrownBy(() -> servicio.anularRetiro(10L))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("banda");
    }

    @Test
    void elRolDeConsultaNoRecibeDatosReservados() {
        EmpleadoResponse reducida = servicio.obtener(10L, CONSULTA);
        assertThat(reducida.nombres()).isEqualTo("Ana");
        assertThat(reducida.documento()).isNull();
        assertThat(reducida.telefono()).isNull();
        assertThat(reducida.salario()).isNull();

        EmpleadoResponse completa = servicio.obtener(10L, RRHH);
        assertThat(completa.documento()).isEqualTo("DOC-10");
        assertThat(completa.salario()).isEqualByComparingTo(valor(1500));
    }

    @Test
    void rechazaUnRangoDeFechasInvertido() {
        FiltroEmpleados filtro = new FiltroEmpleados(null, null, null, null, HOY, INGRESO);

        assertThatThrownBy(() -> servicio.consultar(filtro, 0, 20, RRHH))
                .isInstanceOf(SolicitudInvalidaException.class);
    }

    @Test
    void losComodinesDeLaBusquedaSeTratanComoTexto() {
        assertThat(CondicionesEmpleado.patron(" Ana_100% ")).isEqualTo("%ana\\_100\\%%");
    }

    @Test
    void eliminaSoloRegistrosExistentes() {
        servicio.eliminar(10L);

        verify(empleados).delete(ana);
        assertThatThrownBy(() -> servicio.eliminar(99L)).isInstanceOf(RecursoNoEncontradoException.class);
    }
}
