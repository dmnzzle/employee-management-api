package com.gestion.empleados.dto;

import com.gestion.empleados.entity.Rol;
import com.gestion.empleados.entity.Usuario;

public record UsuarioResponse(Long id, String nombre, String correo, Rol rol, boolean activo) {

    public static UsuarioResponse desde(Usuario usuario) {
        return new UsuarioResponse(usuario.getId(), usuario.getNombre(), usuario.getCorreo(),
                usuario.getRol(), usuario.isActivo());
    }
}
