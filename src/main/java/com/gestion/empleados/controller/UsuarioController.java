package com.gestion.empleados.controller;

import com.gestion.empleados.dto.ActualizarUsuarioRequest;
import com.gestion.empleados.dto.CrearUsuarioRequest;
import com.gestion.empleados.dto.PaginaResponse;
import com.gestion.empleados.dto.UsuarioResponse;
import com.gestion.empleados.security.UsuarioActual;
import com.gestion.empleados.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
@RequestMapping("/api/usuarios")
@Tag(name = "6. Usuarios")
public class UsuarioController {

    private final UsuarioService servicio;

    public UsuarioController(UsuarioService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/yo")
    @Operation(summary = "Consultar mi cuenta")
    public UsuarioResponse yo(@AuthenticationPrincipal UsuarioActual actual) {
        return servicio.obtener(actual.id());
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Consultar las cuentas (administrador)")
    public PaginaResponse<UsuarioResponse> consultar(
            @RequestParam(defaultValue = "0") @Min(0) int pagina,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int tamano) {
        return servicio.consultar(pagina, tamano);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear una cuenta (administrador)")
    public UsuarioResponse crear(@Valid @RequestBody CrearUsuarioRequest datos) {
        return servicio.crear(datos.nombre(), datos.correo(), datos.clave(), datos.rol());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Cambiar el rol o el estado de una cuenta (administrador)")
    public UsuarioResponse actualizar(@PathVariable Long id, @Valid @RequestBody ActualizarUsuarioRequest datos,
                                      @AuthenticationPrincipal UsuarioActual actual) {
        return servicio.actualizar(id, datos.rol(), datos.activo(), actual);
    }
}
