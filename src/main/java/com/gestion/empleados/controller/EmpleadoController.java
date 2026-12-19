package com.gestion.empleados.controller;

import com.gestion.empleados.dto.EmpleadoRequest;
import com.gestion.empleados.dto.EmpleadoResponse;
import com.gestion.empleados.dto.FiltroEmpleados;
import com.gestion.empleados.dto.PaginaResponse;
import com.gestion.empleados.dto.RetiroRequest;
import com.gestion.empleados.entity.EstadoEmpleado;
import com.gestion.empleados.security.UsuarioActual;
import com.gestion.empleados.service.EmpleadoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/empleados")
@Tag(name = "2. Empleados")
public class EmpleadoController {

    private final EmpleadoService servicio;

    public EmpleadoController(EmpleadoService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    @Operation(summary = "Consultar y filtrar empleados",
            description = "Los filtros se combinan. Sin filtros, devuelve a todas las personas, activas y retiradas.")
    public PaginaResponse<EmpleadoResponse> consultar(
            @Parameter(description = "Parte del nombre, el correo o el documento")
            @RequestParam(required = false) String texto,
            @RequestParam(required = false) Long departamentoId,
            @RequestParam(required = false) Long cargoId,
            @RequestParam(required = false) EstadoEmpleado estado,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ingresoDesde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ingresoHasta,
            @RequestParam(defaultValue = "0") @Min(0) int pagina,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int tamano,
            @AuthenticationPrincipal UsuarioActual actual) {
        return servicio.consultar(new FiltroEmpleados(texto, departamentoId, cargoId, estado,
                ingresoDesde, ingresoHasta), pagina, tamano, actual);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar un empleado")
    public EmpleadoResponse obtener(@PathVariable Long id, @AuthenticationPrincipal UsuarioActual actual) {
        return servicio.obtener(id, actual);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'RRHH')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar un empleado (RRHH o administrador)")
    public EmpleadoResponse registrar(@Valid @RequestBody EmpleadoRequest datos) {
        return servicio.registrar(datos);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RRHH')")
    @Operation(summary = "Actualizar un empleado (RRHH o administrador)",
            description = "Reemplaza todos los datos: envíe también los que no cambian.")
    public EmpleadoResponse actualizar(@PathVariable Long id, @Valid @RequestBody EmpleadoRequest datos) {
        return servicio.actualizar(id, datos);
    }

    @PostMapping("/{id}/retiro")
    @PreAuthorize("hasAnyRole('ADMIN', 'RRHH')")
    @Operation(summary = "Registrar el retiro de un empleado (RRHH o administrador)",
            description = "Conserva sus datos y lo excluye de la nómina.")
    public EmpleadoResponse retirar(@PathVariable Long id, @Valid @RequestBody RetiroRequest datos) {
        return servicio.retirar(id, datos.fecha());
    }

    @DeleteMapping("/{id}/retiro")
    @PreAuthorize("hasAnyRole('ADMIN', 'RRHH')")
    @Operation(summary = "Anular un retiro registrado por error (RRHH o administrador)")
    public EmpleadoResponse anularRetiro(@PathVariable Long id) {
        return servicio.anularRetiro(id);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar un registro de forma definitiva (administrador)")
    public void eliminar(@PathVariable Long id) {
        servicio.eliminar(id);
    }
}
