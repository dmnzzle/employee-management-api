package com.gestion.empleados.security;

import com.gestion.empleados.entity.Usuario;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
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
    /** Los tokens solo sirven para esta API, aunque otro sistema compartiera la clave por error. */
    static final String AUDIENCIA = "employee-management-api/clientes";
    /** Número de sesión de la cuenta al emitir el token. Cambia con la contraseña. */
    static final String SESION = "ses";

    private final JwtEncoder codificador;
    private final Duration duracion;
    private final Clock reloj;

    public TokenService(JwtEncoder codificador, @Value("${app.jwt.duracion}") Duration duracion, Clock reloj) {
        this.codificador = codificador;
        this.duracion = duracion;
        this.reloj = reloj;
    }

    /** El token identifica a la persona y su sesión; el rol se consulta en cada solicitud. */
    public String generar(Usuario usuario) {
        Instant ahora = reloj.instant();
        JwtClaimsSet datos = JwtClaimsSet.builder()
                .issuer(EMISOR)
                .subject(usuario.getId().toString())
                .audience(List.of(AUDIENCIA))
                .id(UUID.randomUUID().toString())
                .issuedAt(ahora)
                .notBefore(ahora)
                .expiresAt(ahora.plus(duracion))
                .claim(SESION, usuario.getSesion())
                .build();
        JwsHeader cabecera = JwsHeader.with(MacAlgorithm.HS256).build();
        return codificador.encode(JwtEncoderParameters.from(cabecera, datos)).getTokenValue();
    }

    public long getDuracionEnSegundos() {
        return duracion.toSeconds();
    }
}
