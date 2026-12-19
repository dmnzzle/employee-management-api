package com.gestion.empleados.dto;

import java.math.BigDecimal;

/** Los salarios son null cuando el departamento no tiene empleados activos. */
public record ResumenDepartamento(
        Long departamentoId,
        String departamento,
        long cargos,
        long activos,
        long retirados,
        BigDecimal nominaMensual,
        BigDecimal salarioPromedio,
        BigDecimal participacionNomina
) {
}
