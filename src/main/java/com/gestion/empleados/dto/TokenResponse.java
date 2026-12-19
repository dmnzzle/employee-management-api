package com.gestion.empleados.dto;

public record TokenResponse(String token, String tipo, long expiraEnSegundos, UsuarioResponse usuario) {
}
