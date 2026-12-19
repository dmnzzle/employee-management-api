package com.gestion.empleados.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @Schema(example = "admin@demo.local")
        @NotBlank(message = "El correo es obligatorio") @Size(max = 150)
        String correo,

        @Schema(example = "DemoEmpleados2026")
        @NotBlank(message = "La contraseña es obligatoria") @Size(max = 72)
        String clave
) {
}
