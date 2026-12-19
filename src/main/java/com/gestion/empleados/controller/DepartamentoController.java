package com.gestion.empleados.controller;

import com.gestion.empleados.dto.DepartamentoRequest;
import com.gestion.empleados.dto.DepartamentoResponse;
import com.gestion.empleados.service.DepartamentoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/departamentos")
@Tag(name = "3. Departamentos")
public class DepartamentoController {

    private final DepartamentoService servicio;

    public DepartamentoController(DepartamentoService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    @Operation(summary = "Consultar departamentos")
    public List<DepartamentoResponse> consultar() {
        return servicio.consultar();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar un departamento")
    public DepartamentoResponse obtener(@PathVariable Long id) {
        return servicio.obtener(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'RRHH')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear un departamento (RRHH o administrador)")
    public DepartamentoResponse crear(@Valid @RequestBody DepartamentoRequest datos) {
        return servicio.crear(datos);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RRHH')")
    @Operation(summary = "Actualizar un departamento (RRHH o administrador)")
    public DepartamentoResponse actualizar(@PathVariable Long id, @Valid @RequestBody DepartamentoRequest datos) {
        return servicio.actualizar(id, datos);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar un departamento sin cargos (administrador)")
    public void eliminar(@PathVariable Long id) {
        servicio.eliminar(id);
    }
}
