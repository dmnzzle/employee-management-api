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
 * desactivar una cuenta o cambiar su rol tenga efecto inmediato, sin esperar a que venza el token.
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
                .orElseThrow(() -> new InvalidBearerTokenException("La cuenta no existe o está inactiva"));
        return UsernamePasswordAuthenticationToken.authenticated(
                new UsuarioActual(usuario.getId(), usuario.getRol()), token,
                List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol())));
    }
}
