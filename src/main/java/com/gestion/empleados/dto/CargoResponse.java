package com.gestion.empleados.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.gestion.empleados.entity.Cargo;
import java.math.BigDecimal;

/** La banda salarial se omite para quien no gestiona personal. */
public record CargoResponse(
        Long id,
        String nombre,
        DepartamentoResponse departamento,
        @JsonInclude(JsonInclude.Include.NON_NULL) BigDecimal salarioMinimo,
        @JsonInclude(JsonInclude.Include.NON_NULL) BigDecimal salarioMaximo
) {

    public static CargoResponse desde(Cargo cargo, boolean conReservados) {
        return new CargoResponse(cargo.getId(), cargo.getNombre(),
                DepartamentoResponse.desde(cargo.getDepartamento()),
                conReservados ? cargo.getSalarioMinimo() : null,
                conReservados ? cargo.getSalarioMaximo() : null);
    }
}
