package com.gestion.empleados.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.gestion.empleados.entity.HistorialEmpleado;
import com.gestion.empleados.entity.TipoCambio;
import com.gestion.empleados.entity.Usuario;
import java.time.Instant;

public record HistorialResponse(
        Instant fecha,
        TipoCambio tipo,
        @JsonInclude(JsonInclude.Include.NON_NULL) String valorAnterior,
        @JsonInclude(JsonInclude.Include.NON_NULL) String valorNuevo,
        @JsonInclude(JsonInclude.Include.NON_NULL) EmpleadoResponse.Referencia realizadoPor
) {

    public static HistorialResponse desde(HistorialEmpleado cambio) {
        Usuario usuario = cambio.getUsuario();
        return new HistorialResponse(cambio.getFecha(), cambio.getTipo(), cambio.getValorAnterior(),
                cambio.getValorNuevo(),
                usuario == null ? null : new EmpleadoResponse.Referencia(usuario.getId(), usuario.getNombre()));
    }
}
