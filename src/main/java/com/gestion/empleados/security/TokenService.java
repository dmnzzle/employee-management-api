package com.gestion.empleados.security;

import com.gestion.empleados.entity.Usuario;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
public class TokenService {

    static final String EMISOR = "employee-management-api";

    private final JwtEncoder codificador;
    private final Duration duracion;
    private final Clock reloj;

    public TokenService(JwtEncoder codificador, @Value("${app.jwt.duracion}") Duration duracion, Clock reloj) {
        this.codificador = codificador;
        this.duracion = duracion;
        this.reloj = reloj;
    }

    /** El token solo identifica a la persona; su rol se consulta en cada solicitud. */
    public String generar(Usuario usuario) {
        Instant ahora = reloj.instant();
        JwtClaimsSet datos = JwtClaimsSet.builder()
                .issuer(EMISOR)
                .subject(usuario.getId().toString())
                .issuedAt(ahora)
                .expiresAt(ahora.plus(duracion))
                .build();
        JwsHeader cabecera = JwsHeader.with(MacAlgorithm.HS256).build();
        return codificador.encode(JwtEncoderParameters.from(cabecera, datos)).getTokenValue();
    }

    public long getDuracionEnSegundos() {
        return duracion.toSeconds();
    }
}
