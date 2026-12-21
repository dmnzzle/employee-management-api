package com.gestion.empleados.security;

import com.gestion.empleados.entity.Usuario;
import com.gestion.empleados.repository.UsuarioRepository;
import java.util.List;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.stereotype.Component;

/**
 * Convierte un token válido en el usuario de la solicitud. Consulta la base de datos para que
 * desactivar una cuenta, cambiar su rol o cambiar su contraseña tenga efecto inmediato, sin esperar
 * a que venza el token.
 */
@Component
public class ConvertidorToken implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UsuarioRepository usuarios;

    public ConvertidorToken(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt token) {
        Usuario usuario = usuarios.findById(Long.valueOf(token.getSubject()))
                .filter(Usuario::isActivo)
                .filter(cuenta -> cuenta.getSesion() == sesionDe(token))
                .orElseThrow(() -> new InvalidBearerTokenException(
                        "La cuenta no existe, está inactiva o cambió su contraseña después de emitir el token"));
        return UsernamePasswordAuthenticationToken.authenticated(
                new UsuarioActual(usuario.getId(), usuario.getRol()), token,
                List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol())));
    }

    /** Los tokens emitidos antes de existir el número de sesión equivalen a la sesión 0. */
    private static long sesionDe(Jwt token) {
        return token.getClaims().get(TokenService.SESION) instanceof Number numero ? numero.longValue() : 0;
    }
}
