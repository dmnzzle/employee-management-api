package com.gestion.empleados.dto;

import java.math.BigDecimal;

/** La mediana indica el salario central del cargo y no se distorsiona con un valor extremo. */
public record ResumenCargo(
        Long cargoId,
        String cargo,
        String departamento,
        long activos,
        BigDecimal salarioMinimo,
        BigDecimal salarioMaximo,
        BigDecimal salarioPromedio,
        BigDecimal salarioMediana
) {
}
