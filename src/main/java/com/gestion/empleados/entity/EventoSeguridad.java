package com.gestion.empleados.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Registro inmutable de una acción sensible. Guarda identificadores y no datos personales:
 * nunca contraseñas, tokens ni el correo escrito en un intento fallido.
 */
@Entity
@Table(name = "eventos_seguridad")
public class EventoSeguridad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private Instant fecha;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30, updatable = false)
    private TipoEvento tipo;

    /** Cuenta que hizo la acción; vacía en los inicios de sesión fallidos y en los procesos internos. */
    @Column(name = "actor_id", updatable = false)
    private Long actorId;

    /** Cuenta sobre la que recae la acción, si la hay. */
    @Column(name = "cuenta_id", updatable = false)
    private Long cuentaId;

    @Column(nullable = false, length = 45, updatable = false)
    private String ip;

    @Column(length = 200, updatable = false)
    private String detalle;

    protected EventoSeguridad() {
        // Requerido por JPA
    }

    public EventoSeguridad(Instant fecha, TipoEvento tipo, Long actorId, Long cuentaId, String ip, String detalle) {
        this.fecha = fecha;
        this.tipo = tipo;
        this.actorId = actorId;
        this.cuentaId = cuentaId;
        this.ip = ip;
        this.detalle = detalle;
    }

    public Long getId() { return id; }
    public Instant getFecha() { return fecha; }
    public TipoEvento getTipo() { return tipo; }
    public Long getActorId() { return actorId; }
    public Long getCuentaId() { return cuentaId; }
    public String getIp() { return ip; }
    public String getDetalle() { return detalle; }
}
