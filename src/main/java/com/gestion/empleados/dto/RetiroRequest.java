package com.gestion.empleados.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record RetiroRequest(
        @Schema(example = "2026-12-15")
        @NotNull(message = "La fecha de retiro es obligatoria")
        LocalDate fecha
) {
}
