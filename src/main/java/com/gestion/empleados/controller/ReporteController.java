package com.gestion.empleados.controller;

import com.gestion.empleados.dto.RangoAntiguedad;
import com.gestion.empleados.dto.ResumenCargo;
import com.gestion.empleados.dto.ResumenDepartamento;
import com.gestion.empleados.service.ReporteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reportes")
@PreAuthorize("hasAnyRole('ADMIN', 'RRHH')")
@Tag(name = "5. Reportes")
public class ReporteController {

    private final ReporteService servicio;

    public ReporteController(ReporteService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/departamentos")
    @Operation(summary = "Personas y nómina por departamento (RRHH o administrador)")
    public List<ResumenDepartamento> porDepartamento() {
        return servicio.porDepartamento();
    }

    @GetMapping("/cargos")
    @Operation(summary = "Salario promedio y mediana por cargo (RRHH o administrador)")
    public List<ResumenCargo> porCargo() {
        return servicio.porCargo();
    }

    @GetMapping("/antiguedad")
    @Operation(summary = "Empleados activos por rango de antigüedad (RRHH o administrador)")
    public List<RangoAntiguedad> antiguedad() {
        return servicio.antiguedad();
    }
}
