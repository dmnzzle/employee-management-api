package com.gestion.empleados.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/** Registro inmutable de un cambio importante en la vida laboral de un empleado. */
@Entity
@Table(name = "historial_empleados")
public class HistorialEmpleado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empleado_id", nullable = false, updatable = false)
    private Empleado empleado;

    @Column(nullable = false, updatable = false)
    private Instant fecha;

    /** Cuenta que hizo el cambio. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", updatable = false)
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30, updatable = false)
    private TipoCambio tipo;

    @Column(name = "valor_anterior", length = 150, updatable = false)
    private String valorAnterior;

    @Column(name = "valor_nuevo", length = 150, updatable = false)
    private String valorNuevo;

    protected HistorialEmpleado() {
        // Requerido por JPA
    }

    public HistorialEmpleado(Empleado empleado, TipoCambio tipo, String valorAnterior, String valorNuevo,
                             Usuario usuario, Instant fecha) {
        this.empleado = empleado;
        this.tipo = tipo;
        this.valorAnterior = valorAnterior;
        this.valorNuevo = valorNuevo;
        this.usuario = usuario;
        this.fecha = fecha;
    }

    public Long getId() { return id; }
    public Empleado getEmpleado() { return empleado; }
    public Instant getFecha() { return fecha; }
    public Usuario getUsuario() { return usuario; }
    public TipoCambio getTipo() { return tipo; }
    public String getValorAnterior() { return valorAnterior; }
    public String getValorNuevo() { return valorNuevo; }
}
