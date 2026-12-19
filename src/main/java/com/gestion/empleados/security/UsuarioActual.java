package com.gestion.empleados.security;

import com.gestion.empleados.entity.Rol;

/** Persona identificada que realiza la solicitud. */
public record UsuarioActual(Long id, Rol rol) {

    public boolean gestiona() {
        return rol.gestiona();
    }
}
