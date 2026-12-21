package com.gestion.empleados.controller;

import com.gestion.empleados.dto.ActualizarUsuarioRequest;
import com.gestion.empleados.dto.CambiarClaveRequest;
import com.gestion.empleados.dto.CrearUsuarioRequest;
import com.gestion.empleados.dto.PaginaResponse;
import com.gestion.empleados.dto.RestablecerClaveRequest;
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

    @PutMapping("/yo/clave")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Cambiar mi contraseña",
            description = "Exige la contraseña actual. Cierra todas las sesiones abiertas, incluida la que hace el "
                    + "cambio: inicie sesión de nuevo con la contraseña nueva.")
    public void cambiarClave(@Valid @RequestBody CambiarClaveRequest datos,
                             @AuthenticationPrincipal UsuarioActual actual) {
        servicio.cambiarClave(actual, datos.claveActual(), datos.claveNueva());
    }

    @PostMapping("/yo/cerrar-sesiones")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Cerrar todas mis sesiones",
            description = "Invalida todos los tokens de la cuenta, en cualquier equipo, incluido el que hace la "
                    + "solicitud. Úselo al terminar o si cree que alguien obtuvo uno de sus tokens.")
    public void cerrarSesiones(@AuthenticationPrincipal UsuarioActual actual) {
        servicio.cerrarSesiones(actual);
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

    @PutMapping("/{id}/clave")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Restablecer la contraseña de otra cuenta (administrador)",
            description = "Para quien olvidó su contraseña. Cierra las sesiones abiertas de esa cuenta.")
    public void restablecerClave(@PathVariable Long id, @Valid @RequestBody RestablecerClaveRequest datos,
                                 @AuthenticationPrincipal UsuarioActual actual) {
        servicio.restablecerClave(id, datos.claveNueva(), actual);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Cambiar el rol o el estado de una cuenta (administrador)")
    public UsuarioResponse actualizar(@PathVariable Long id, @Valid @RequestBody ActualizarUsuarioRequest datos,
                                      @AuthenticationPrincipal UsuarioActual actual) {
        return servicio.actualizar(id, datos.rol(), datos.activo(), actual);
    }
}
