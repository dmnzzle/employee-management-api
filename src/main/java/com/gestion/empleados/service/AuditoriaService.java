package com.gestion.empleados.service;

import com.gestion.empleados.dto.EventoResponse;
import com.gestion.empleados.dto.PaginaResponse;
import com.gestion.empleados.entity.EventoSeguridad;
import com.gestion.empleados.entity.TipoEvento;
import com.gestion.empleados.repository.EventoSeguridadRepository;
import com.gestion.empleados.security.IpCliente;
import com.gestion.empleados.security.UsuarioActual;
import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Guarda las acciones sensibles en la tabla eventos_seguridad y las escribe en el log "SEGURIDAD",
 * para que un sistema de monitoreo pueda alertar sobre ellas.
 */
@Service
public class AuditoriaService {

    private static final Logger LOG = LoggerFactory.getLogger("SEGURIDAD");
    private static final int LONGITUD_DETALLE = 200;

    private final EventoSeguridadRepository eventos;
    private final Clock reloj;

    public AuditoriaService(EventoSeguridadRepository eventos, Clock reloj) {
        this.eventos = eventos;
        this.reloj = reloj;
    }

    /** Registra una acción de la persona que hace la solicitud en curso. */
    @Transactional
    public void registrar(TipoEvento tipo, Long cuentaId, String detalle) {
        registrarComo(actorActual(), tipo, cuentaId, detalle);
    }

    /** Registra una acción indicando quién la hizo; se usa al iniciar sesión, cuando aún no hay token. */
    @Transactional
    public void registrarComo(Long actorId, TipoEvento tipo, Long cuentaId, String detalle) {
        String ip = IpCliente.actual();
        String texto = detalle == null ? null : recortar(detalle);
        eventos.save(new EventoSeguridad(reloj.instant(), tipo, actorId, cuentaId, ip, texto));
        LOG.info("evento={} actor={} cuenta={} ip={} detalle={}", tipo, actorId, cuentaId, ip, texto);
    }

    @Transactional(readOnly = true)
    public PaginaResponse<EventoResponse> consultar(TipoEvento tipo, Long cuentaId, int pagina, int tamano) {
        PageRequest orden = PageRequest.of(pagina, tamano, Sort.by(Sort.Direction.DESC, "fecha", "id"));
        Page<EventoSeguridad> resultado;
        if (tipo != null && cuentaId != null) {
            resultado = eventos.findByTipoAndCuentaId(tipo, cuentaId, orden);
        } else if (tipo != null) {
            resultado = eventos.findByTipo(tipo, orden);
        } else if (cuentaId != null) {
            resultado = eventos.findByCuentaId(cuentaId, orden);
        } else {
            resultado = eventos.findAll(orden);
        }
        return PaginaResponse.desde(resultado.map(EventoResponse::desde));
    }

    private static Long actorActual() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        return autenticacion != null && autenticacion.getPrincipal() instanceof UsuarioActual actual
                ? actual.id() : null;
    }

    /** Quita saltos de línea, para que nadie pueda inventar líneas falsas en el log, y limita el largo. */
    private static String recortar(String detalle) {
        String limpio = detalle.replaceAll("[\\r\\n\\t]", " ");
        return limpio.length() <= LONGITUD_DETALLE ? limpio : limpio.substring(0, LONGITUD_DETALLE);
    }
}
