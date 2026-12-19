package com.gestion.empleados.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record EmpleadoRequest(
        @Schema(example = "DEMO-2001")
        @NotBlank(message = "El documento es obligatorio")
        @Pattern(regexp = "[A-Za-z0-9-]{4,20}",
                message = "El documento admite de 4 a 20 letras, números o guiones")
        String documento,

        @Schema(example = "Mariana")
        @NotBlank(message = "Los nombres son obligatorios") @Size(max = 80)
        String nombres,

        @Schema(example = "Quintero Vélez")
        @NotBlank(message = "Los apellidos son obligatorios") @Size(max = 80)
        String apellidos,

        @Schema(example = "mariana.quintero@example.com")
        @NotBlank(message = "El correo es obligatorio") @Email(message = "El correo no es válido") @Size(max = 150)
        String correo,

        @Schema(example = "601 555 0100", nullable = true)
        @Pattern(regexp = "[0-9+() -]{7,20}", message = "El teléfono no es válido")
        String telefono,

        @Schema(example = "1")
        @NotNull(message = "El cargo es obligatorio")
        Long cargoId,

        @Schema(example = "6500000")
        @NotNull(message = "El salario es obligatorio")
        @Positive(message = "El salario debe ser mayor que cero")
        @Digits(integer = 12, fraction = 2, message = "El salario no es válido")
        BigDecimal salario,

        @Schema(example = "2026-02-02")
        @NotNull(message = "La fecha de ingreso es obligatoria")
        LocalDate fechaIngreso
) {
}
