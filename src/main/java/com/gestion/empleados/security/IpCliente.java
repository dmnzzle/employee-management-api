package com.gestion.empleados.security;

import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Dirección IP de la solicitud en curso. Detrás de un proxy es la del cliente solo con el perfil
 * produccion, que lee el encabezado X-Forwarded-For.
 */
public final class IpCliente {

    public static final String DESCONOCIDA = "desconocida";

    private IpCliente() {
    }

    public static String actual() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes atributos) {
            return atributos.getRequest().getRemoteAddr();
        }
        return DESCONOCIDA;
    }
}
