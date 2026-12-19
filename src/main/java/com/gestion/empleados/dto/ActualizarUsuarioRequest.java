package com.gestion.empleados.dto;

import com.gestion.empleados.entity.Rol;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record ActualizarUsuarioRequest(
        @Schema(example = "CONSULTA")
        @NotNull(message = "El rol es obligatorio")
        Rol rol,

        @Schema(example = "true")
        @NotNull(message = "Indique si la cuenta está activa")
        Boolean activo
) {
}
