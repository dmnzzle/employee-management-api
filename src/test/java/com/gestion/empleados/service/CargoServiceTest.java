package com.gestion.empleados.service;

import static com.gestion.empleados.service.DatosPrueba.CONSULTA;
import static com.gestion.empleados.service.DatosPrueba.RRHH;
import static com.gestion.empleados.service.DatosPrueba.valor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.gestion.empleados.dto.CargoRequest;
import com.gestion.empleados.entity.Cargo;
import com.gestion.empleados.entity.Departamento;
import com.gestion.empleados.exception.RecursoNoEncontradoException;
import com.gestion.empleados.exception.ReglaNegocioException;
import com.gestion.empleados.exception.SolicitudInvalidaException;
import com.gestion.empleados.repository.CargoRepository;
import com.gestion.empleados.repository.DepartamentoRepository;
import com.gestion.empleados.repository.EmpleadoRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CargoServiceTest {

    private final CargoRepository cargos = mock(CargoRepository.class);
    private final EmpleadoRepository empleados = mock(EmpleadoRepository.class);
    private final DepartamentoRepository departamentos = mock(DepartamentoRepository.class);
    private final CargoService servicio =
            new CargoService(cargos, empleados, new DepartamentoService(departamentos, cargos));

    private final Departamento tecnologia = DatosPrueba.departamento(3L, "Tecnología");
    private final Departamento ventas = DatosPrueba.departamento(4L, "Ventas");
    private final Cargo analista = DatosPrueba.cargo(5L, "Analista", tecnologia);

    @BeforeEach
    void prepararRepositorios() {
        when(departamentos.findById(3L)).thenReturn(Optional.of(tecnologia));
        when(departamentos.findById(4L)).thenReturn(Optional.of(ventas));
        when(cargos.findById(5L)).thenReturn(Optional.of(analista));
        when(cargos.save(any())).thenAnswer(llamada -> llamada.getArgument(0));
    }

    @Test
    void elNombreSeRepiteEntreDepartamentosPeroNoDentroDeUno() {
        when(cargos.findByDepartamentoIdAndNombreIgnoreCase(3L, "ANALISTA")).thenReturn(Optional.of(analista));

        assertThatThrownBy(() -> servicio.crear(new CargoRequest("ANALISTA", 3L, valor(1), valor(2))))
                .isInstanceOf(ReglaNegocioException.class);
        assertThat(servicio.crear(new CargoRequest("ANALISTA", 4L, valor(1), valor(2))).departamento().nombre())
                .isEqualTo("Ventas");
    }

    @Test
    void elMinimoNoSuperaAlMaximo() {
        assertThatThrownBy(() -> servicio.crear(new CargoRequest("Auxiliar", 3L, valor(3), valor(2))))
                .isInstanceOf(SolicitudInvalidaException.class);
        verify(cargos, never()).save(any());
    }

    @Test
    void laBandaNuevaNoPuedeDejarEmpleadosPorFuera() {
        when(empleados.contarActivosFueraDeBanda(5L, valor(1800), valor(2500))).thenReturn(2L);

        assertThatThrownBy(() -> servicio.actualizar(5L, new CargoRequest("Analista", 3L, valor(1800), valor(2500))))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("2 empleado(s)");
        assertThat(analista.getSalarioMinimo()).isEqualByComparingTo(valor(1000));
    }

    @Test
    void unCargoSePuedeMoverDeDepartamento() {
        servicio.actualizar(5L, new CargoRequest("Analista", 4L, valor(1000), valor(2000)));

        assertThat(analista.getDepartamento()).isSameAs(ventas);
    }

    @Test
    void noSeEliminaUnCargoConEmpleados() {
        when(empleados.existsByCargoId(5L)).thenReturn(true);

        assertThatThrownBy(() -> servicio.eliminar(5L)).isInstanceOf(ReglaNegocioException.class);
        verify(cargos, never()).delete(any());
    }

    @Test
    void exigeUnDepartamentoExistente() {
        assertThatThrownBy(() -> servicio.crear(new CargoRequest("Auxiliar", 99L, valor(1), valor(2))))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void laBandaSalarialSoloLaVeQuienGestionaPersonal() {
        assertThat(servicio.obtener(5L, CONSULTA).salarioMaximo()).isNull();
        assertThat(servicio.obtener(5L, RRHH).salarioMaximo()).isEqualByComparingTo(valor(2000));
    }
}
