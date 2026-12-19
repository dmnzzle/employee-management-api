package com.gestion.empleados.config;

import com.gestion.empleados.entity.Rol;
import com.gestion.empleados.repository.UsuarioRepository;
import com.gestion.empleados.service.UsuarioService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/** No hay registro público: la primera cuenta se define al desplegar y las demás las crea un administrador. */
@Configuration
@Profile("!demo")
public class DatosIniciales {

    private static final Logger LOG = LoggerFactory.getLogger(DatosIniciales.class);

    @Bean
    public ApplicationRunner primerAdministrador(UsuarioRepository usuarios, UsuarioService servicio,
                                                 @Value("${app.administrador.correo}") String correo,
                                                 @Value("${app.administrador.clave}") String clave) {
        return argumentos -> {
            if (usuarios.existsByRol(Rol.ADMIN)) {
                return;
            }
            if (correo.isBlank() || clave.isBlank()) {
                LOG.warn("No hay administradores: defina ADMIN_EMAIL y ADMIN_PASSWORD para crear el primero");
                return;
            }
            servicio.crear("Administrador", correo, clave, Rol.ADMIN);
            LOG.info("Se creó el primer administrador");
        };
    }
}
