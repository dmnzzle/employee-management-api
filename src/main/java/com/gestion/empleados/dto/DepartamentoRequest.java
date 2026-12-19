package com.gestion.empleados.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DepartamentoRequest(
        @Schema(example = "Logística")
        @NotBlank(message = "El nombre es obligatorio") @Size(max = 100)
        String nombre,

        @Schema(example = "Almacenamiento y distribución", nullable = true)
        @Size(max = 300)
        String descripcion
) {
}
