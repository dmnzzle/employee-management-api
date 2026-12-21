package com.gestion.empleados.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.gestion.empleados.entity.EventoSeguridad;
import com.gestion.empleados.entity.TipoEvento;
import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record EventoResponse(
        Long id,
        Instant fecha,
        TipoEvento tipo,
        Long actorId,
        Long cuentaId,
        String ip,
        String detalle
) {

    public static EventoResponse desde(EventoSeguridad evento) {
        return new EventoResponse(evento.getId(), evento.getFecha(), evento.getTipo(), evento.getActorId(),
                evento.getCuentaId(), evento.getIp(), evento.getDetalle());
    }
}
