package com.gestion.empleados.entity;

import com.gestion.empleados.exception.ReglaNegocioException;
import com.gestion.empleados.exception.SolicitudInvalidaException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** El departamento no se guarda aquí: se obtiene del cargo, para que nunca se contradigan. */
@Entity
@Table(name = "empleados")
public class Empleado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String documento;

    @Column(nullable = false, length = 80)
    private String nombres;

    @Column(nullable = false, length = 80)
    private String apellidos;

    @Column(nullable = false, unique = true, length = 150)
    private String correo;

    @Column(length = 20)
    private String telefono;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cargo_id", nullable = false)
    private Cargo cargo;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal salario;

    @Column(name = "fecha_ingreso", nullable = false)
    private LocalDate fechaIngreso;

    /** Vacía mientras la persona trabaja en la organización. */
    @Column(name = "fecha_retiro")
    private LocalDate fechaRetiro;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    @Column(name = "actualizado_en", nullable = false)
    private Instant actualizadoEn;

    /** Impide que dos ediciones simultáneas se sobrescriban. */
    @Version
    @Column(nullable = false)
    private long version;

    protected Empleado() {
        // Requerido por JPA
    }

    public Empleado(String documento, String nombres, String apellidos, String correo, String telefono,
                    Cargo cargo, BigDecimal salario, LocalDate fechaIngreso, Instant ahora) {
        this.creadoEn = ahora;
        actualizar(documento, nombres, apellidos, correo, telefono, cargo, salario, fechaIngreso, ahora);
    }

    public final void actualizar(String documento, String nombres, String apellidos, String correo, String telefono,
                                 Cargo cargo, BigDecimal salario, LocalDate fechaIngreso, Instant ahora) {
        if (fechaRetiro != null) {
            throw new ReglaNegocioException("El empleado está retirado. Anule el retiro para actualizar sus datos");
        }
        if (!cargo.admite(salario)) {
            throw new ReglaNegocioException("El salario está fuera de la banda del cargo: de %s a %s".formatted(
                    cargo.getSalarioMinimo().toPlainString(), cargo.getSalarioMaximo().toPlainString()));
        }
        this.documento = documento;
        this.nombres = nombres;
        this.apellidos = apellidos;
        this.correo = correo;
        this.telefono = telefono;
        this.cargo = cargo;
        this.salario = salario;
        this.fechaIngreso = fechaIngreso;
        this.actualizadoEn = ahora;
    }

    public void retirar(LocalDate fecha, LocalDate hoy, Instant ahora) {
        if (fechaRetiro != null) {
            throw new ReglaNegocioException("El empleado ya está retirado");
        }
        if (fecha.isBefore(fechaIngreso) || fecha.isAfter(hoy)) {
            throw new SolicitudInvalidaException("La fecha de retiro debe estar entre el ingreso y hoy");
        }
        this.fechaRetiro = fecha;
        this.actualizadoEn = ahora;
    }

    public void anularRetiro(Instant ahora) {
        if (fechaRetiro == null) {
            throw new ReglaNegocioException("El empleado no está retirado");
        }
        if (!cargo.admite(salario)) {
            throw new ReglaNegocioException(
                    "La banda salarial del cargo cambió y ya no incluye el salario de este empleado");
        }
        this.fechaRetiro = null;
        this.actualizadoEn = ahora;
    }

    public EstadoEmpleado getEstado() {
        return fechaRetiro == null ? EstadoEmpleado.ACTIVO : EstadoEmpleado.RETIRADO;
    }

    public Long getId() { return id; }
    public String getDocumento() { return documento; }
    public String getNombres() { return nombres; }
    public String getApellidos() { return apellidos; }
    public String getCorreo() { return correo; }
    public String getTelefono() { return telefono; }
    public Cargo getCargo() { return cargo; }
    public BigDecimal getSalario() { return salario; }
    public LocalDate getFechaIngreso() { return fechaIngreso; }
    public LocalDate getFechaRetiro() { return fechaRetiro; }
    public Instant getCreadoEn() { return creadoEn; }
    public Instant getActualizadoEn() { return actualizadoEn; }
    public long getVersion() { return version; }
}
