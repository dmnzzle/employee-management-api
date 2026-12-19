package com.gestion.empleados.controller;

import com.gestion.empleados.dto.LoginRequest;
import com.gestion.empleados.dto.TokenResponse;
import com.gestion.empleados.service.AutenticacionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "1. Autenticación")
@SecurityRequirements
public class AutenticacionController {

    private final AutenticacionService servicio;

    public AutenticacionController(AutenticacionService servicio) {
        this.servicio = servicio;
    }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión y obtener el token",
            description = "Tras cinco intentos fallidos, hay que esperar 15 minutos.")
    public TokenResponse iniciarSesion(@Valid @RequestBody LoginRequest datos, HttpServletRequest solicitud) {
        return servicio.iniciarSesion(datos, solicitud.getRemoteAddr());
    }
}
