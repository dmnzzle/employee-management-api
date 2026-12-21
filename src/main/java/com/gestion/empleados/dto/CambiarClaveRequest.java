package com.gestion.empleados.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CambiarClaveRequest(
        @Schema(example = "DemoEmpleados2026")
        @NotBlank(message = "La contraseña actual es obligatoria") @Size(max = 72)
        String claveActual,

        @Schema(example = "MiNuevaClaveSegura2026")
        @NotBlank(message = "La nueva contraseña es obligatoria")
        @Size(min = 12, max = 72, message = "La contraseña debe tener entre 12 y 72 caracteres")
        String claveNueva
) {
}
