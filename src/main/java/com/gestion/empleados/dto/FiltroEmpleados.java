package com.gestion.empleados.dto;

import com.gestion.empleados.entity.EstadoEmpleado;
import java.time.LocalDate;

/** Los filtros en null no se aplican. Los demás se combinan entre sí. */
public record FiltroEmpleados(
        String texto,
        Long departamentoId,
        Long cargoId,
        EstadoEmpleado estado,
        LocalDate ingresoDesde,
        LocalDate ingresoHasta
) {
}
