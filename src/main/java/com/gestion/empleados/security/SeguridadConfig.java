package com.gestion.empleados.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import jakarta.servlet.DispatcherType;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.DelegatingRequestMatcherHeaderWriter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.web.header.writers.StaticHeadersWriter;

@Configuration
@EnableMethodSecurity
public class SeguridadConfig {

    private static final Logger LOG = LoggerFactory.getLogger(SeguridadConfig.class);
    private static final int BYTES_MINIMOS = 32;
    private static final int CARACTERES_DISTINTOS_SECRETO = 10;
    /** Costo de BCrypt: cada punto duplica el tiempo de cálculo. 12 tarda unos 250 ms por contraseña. */
    static final int COSTO_BCRYPT = 12;
    /** Las respuestas JSON no ejecutan nada ni se muestran dentro de otra página. */
    private static final String POLITICA_CONTENIDO_API =
            "default-src 'none'; frame-ancestors 'none'; base-uri 'none'; form-action 'none'";

    /** La API no usa cookies ni sesiones, por lo que la protección CSRF no aplica. */
    @Bean
    public SecurityFilterChain reglas(HttpSecurity http, ConvertidorToken convertidor,
                                      RespuestasSeguridad respuestas) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Spring Security ya envía nosniff, X-Frame-Options DENY, Cache-Control no-store y, en HTTPS, HSTS.
                .headers(encabezados -> encabezados
                        .referrerPolicy(politica -> politica
                                .policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER))
                        .addHeaderWriter(new StaticHeadersWriter("Permissions-Policy",
                                "camera=(), microphone=(), geolocation=(), payment=(), usb=()"))
                        .addHeaderWriter(new StaticHeadersWriter("Cross-Origin-Opener-Policy", "same-origin"))
                        .addHeaderWriter(new StaticHeadersWriter("Cross-Origin-Resource-Policy", "same-origin"))
                        // Swagger necesita cargar scripts y estilos; la política estricta se aplica solo a la API.
                        .addHeaderWriter(new DelegatingRequestMatcherHeaderWriter(
                                solicitud -> solicitud.getRequestURI().startsWith("/api/"),
                                new StaticHeadersWriter("Content-Security-Policy", POLITICA_CONTENIDO_API))))
                .authorizeHttpRequests(rutas -> rutas
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/", "/swagger-ui.html", "/swagger-ui/**",
                                "/v3/api-docs", "/v3/api-docs/**", "/actuator/health").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(servidor -> servidor
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(convertidor))
                        .authenticationEntryPoint(respuestas)
                        .accessDeniedHandler(respuestas))
                .exceptionHandling(errores -> errores
                        .authenticationEntryPoint(respuestas)
                        .accessDeniedHandler(respuestas))
                .build();
    }

    @Bean
    public PasswordEncoder codificadorDeClaves() {
        return new BCryptPasswordEncoder(COSTO_BCRYPT);
    }

    @Bean
    public SecretKey claveJwt(@Value("${app.jwt.secreto}") String secreto,
                              @Value("${app.jwt.exigir-secreto:false}") boolean exigirSecreto) {
        byte[] bytes = secreto.getBytes(StandardCharsets.UTF_8);
        if (secreto.isBlank() && exigirSecreto) {
            throw new IllegalStateException("Defina JWT_SECRET: en producción no se usa una clave temporal");
        }
        if (secreto.isBlank()) {
            LOG.warn("JWT_SECRET no está definido: se usará una clave temporal y las sesiones "
                    + "terminarán al reiniciar la aplicación");
            bytes = new byte[BYTES_MINIMOS];
            new SecureRandom().nextBytes(bytes);
        } else if (bytes.length < BYTES_MINIMOS) {
            throw new IllegalStateException("JWT_SECRET debe tener al menos " + BYTES_MINIMOS + " caracteres");
        } else if (secreto.chars().distinct().count() < CARACTERES_DISTINTOS_SECRETO) {
            throw new IllegalStateException("JWT_SECRET es demasiado predecible: genérelo con openssl rand -base64 48");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    public JwtEncoder codificadorJwt(SecretKey claveJwt) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(claveJwt));
    }

    /**
     * Comprueba la firma, el emisor y la audiencia, y exige las fechas de emisión y vencimiento:
     * sin ellas, un token firmado por error no vencería nunca.
     */
    @Bean
    public JwtDecoder decodificadorJwt(SecretKey claveJwt) {
        NimbusJwtDecoder decodificador = NimbusJwtDecoder.withSecretKey(claveJwt)
                .macAlgorithm(MacAlgorithm.HS256).build();
        OAuth2TokenValidator<Jwt> reglas = new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(TokenService.EMISOR),
                new JwtClaimValidator<Instant>(JwtClaimNames.EXP, Objects::nonNull),
                new JwtClaimValidator<Instant>(JwtClaimNames.IAT, Objects::nonNull),
                new JwtClaimValidator<List<String>>(JwtClaimNames.AUD,
                        audiencia -> audiencia != null && audiencia.contains(TokenService.AUDIENCIA)));
        decodificador.setJwtValidator(reglas);
        return decodificador;
    }
}
