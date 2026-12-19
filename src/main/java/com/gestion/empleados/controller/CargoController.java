package com.gestion.empleados.controller;

import com.gestion.empleados.dto.CargoRequest;
import com.gestion.empleados.dto.CargoResponse;
import com.gestion.empleados.security.UsuarioActual;
import com.gestion.empleados.service.CargoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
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
@RequestMapping("/api/cargos")
@Tag(name = "4. Cargos")
public class CargoController {

    private final CargoService servicio;

    public CargoController(CargoService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    @Operation(summary = "Consultar cargos, de todos los departamentos o de uno")
    public List<CargoResponse> consultar(@RequestParam(required = false) Long departamentoId,
                                         @AuthenticationPrincipal UsuarioActual actual) {
        return servicio.consultar(departamentoId, actual);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar un cargo")
    public CargoResponse obtener(@PathVariable Long id, @AuthenticationPrincipal UsuarioActual actual) {
        return servicio.obtener(id, actual);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'RRHH')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear un cargo con su banda salarial (RRHH o administrador)")
    public CargoResponse crear(@Valid @RequestBody CargoRequest datos) {
        return servicio.crear(datos);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RRHH')")
    @Operation(summary = "Actualizar un cargo (RRHH o administrador)",
            description = "La banda debe incluir los salarios de los empleados activos del cargo.")
    public CargoResponse actualizar(@PathVariable Long id, @Valid @RequestBody CargoRequest datos) {
        return servicio.actualizar(id, datos);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar un cargo sin empleados (administrador)")
    public void eliminar(@PathVariable Long id) {
        servicio.eliminar(id);
    }
}
