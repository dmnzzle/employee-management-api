package com.gestion.empleados.dto;

import com.gestion.empleados.entity.Rol;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CrearUsuarioRequest(
        @Schema(example = "Andrés Ruiz")
        @NotBlank(message = "El nombre es obligatorio") @Size(max = 100)
        String nombre,

        @Schema(example = "andres@example.com")
        @NotBlank(message = "El correo es obligatorio") @Email(message = "El correo no es válido") @Size(max = 150)
        String correo,

        @Schema(example = "UnaClaveSegura2026")
        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 12, max = 72, message = "La contraseña debe tener entre 12 y 72 caracteres")
        String clave,

        @Schema(example = "RRHH")
        @NotNull(message = "El rol es obligatorio")
        Rol rol
) {
}
