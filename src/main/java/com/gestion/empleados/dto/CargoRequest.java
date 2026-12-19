package com.gestion.empleados.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record CargoRequest(
        @Schema(example = "Arquitecto de software")
        @NotBlank(message = "El nombre es obligatorio") @Size(max = 100)
        String nombre,

        @Schema(example = "1")
        @NotNull(message = "El departamento es obligatorio")
        Long departamentoId,

        @Schema(example = "9000000")
        @NotNull(message = "El salario mínimo es obligatorio")
        @Positive(message = "El salario mínimo debe ser mayor que cero")
        @Digits(integer = 12, fraction = 2, message = "El salario mínimo no es válido")
        BigDecimal salarioMinimo,

        @Schema(example = "14000000")
        @NotNull(message = "El salario máximo es obligatorio")
        @Positive(message = "El salario máximo debe ser mayor que cero")
        @Digits(integer = 12, fraction = 2, message = "El salario máximo no es válido")
        BigDecimal salarioMaximo
) {
}
