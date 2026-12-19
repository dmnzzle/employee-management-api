package com.gestion.empleados.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.gestion.empleados.dto.DepartamentoRequest;
import com.gestion.empleados.entity.Departamento;
import com.gestion.empleados.exception.ReglaNegocioException;
import com.gestion.empleados.repository.CargoRepository;
import com.gestion.empleados.repository.DepartamentoRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DepartamentoServiceTest {

    private final DepartamentoRepository departamentos = mock(DepartamentoRepository.class);
    private final CargoRepository cargos = mock(CargoRepository.class);
    private final DepartamentoService servicio = new DepartamentoService(departamentos, cargos);
    private final Departamento ventas = DatosPrueba.departamento(4L, "Ventas");

    @BeforeEach
    void prepararRepositorios() {
        when(departamentos.findById(4L)).thenReturn(Optional.of(ventas));
        when(departamentos.findByNombreIgnoreCase("VENTAS")).thenReturn(Optional.of(ventas));
    }

    @Test
    void rechazaUnNombreRepetidoSinDistinguirMayusculas() {
        assertThatThrownBy(() -> servicio.crear(new DepartamentoRequest(" VENTAS ", null)))
                .isInstanceOf(ReglaNegocioException.class);
        verify(departamentos, never()).save(any());
    }

    @Test
    void unDepartamentoPuedeCambiarLasMayusculasDeSuNombre() {
        assertThat(servicio.actualizar(4L, new DepartamentoRequest("VENTAS", " ")).nombre()).isEqualTo("VENTAS");
        assertThat(ventas.getDescripcion()).isNull();
    }

    @Test
    void noSeEliminaUnDepartamentoConCargos() {
        when(cargos.existsByDepartamentoId(4L)).thenReturn(true);

        assertThatThrownBy(() -> servicio.eliminar(4L)).isInstanceOf(ReglaNegocioException.class);
        verify(departamentos, never()).delete(any());
    }
}
