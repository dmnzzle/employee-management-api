package com.gestion.empleados.controller;

import com.gestion.empleados.dto.EventoResponse;
import com.gestion.empleados.dto.PaginaResponse;
import com.gestion.empleados.entity.TipoEvento;
import com.gestion.empleados.service.AuditoriaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auditoria")
@Tag(name = "7. Auditoría")
@PreAuthorize("hasRole('ADMIN')")
public class AuditoriaController {

    private final AuditoriaService servicio;

    public AuditoriaController(AuditoriaService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    @Operation(summary = "Consultar los eventos de seguridad (administrador)",
            description = "Inicios de sesión, intentos fallidos, cambios de contraseña, de rol y eliminaciones, "
                    + "del más reciente al más antiguo.")
    public PaginaResponse<EventoResponse> consultar(
            @RequestParam(required = false) TipoEvento tipo,
            @RequestParam(required = false) Long cuentaId,
            @RequestParam(defaultValue = "0") @Min(0) int pagina,
            @RequestParam(defaultValue = "50") @Min(1) @Max(200) int tamano) {
        return servicio.consultar(tipo, cuentaId, pagina, tamano);
    }
}
