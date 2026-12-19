package com.gestion.empleados.entity;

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
import java.math.BigDecimal;

/** Puesto de un departamento, con la banda salarial que le corresponde. */
@Entity
@Table(name = "cargos")
public class Cargo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "departamento_id", nullable = false)
    private Departamento departamento;

    @Column(name = "salario_minimo", nullable = false, precision = 14, scale = 2)
    private BigDecimal salarioMinimo;

    @Column(name = "salario_maximo", nullable = false, precision = 14, scale = 2)
    private BigDecimal salarioMaximo;

    protected Cargo() {
        // Requerido por JPA
    }

    public Cargo(String nombre, Departamento departamento, BigDecimal salarioMinimo, BigDecimal salarioMaximo) {
        actualizar(nombre, departamento, salarioMinimo, salarioMaximo);
    }

    public final void actualizar(String nombre, Departamento departamento,
                                 BigDecimal salarioMinimo, BigDecimal salarioMaximo) {
        if (salarioMinimo.compareTo(salarioMaximo) > 0) {
            throw new SolicitudInvalidaException("El salario mínimo no puede superar al máximo");
        }
        this.nombre = nombre;
        this.departamento = departamento;
        this.salarioMinimo = salarioMinimo;
        this.salarioMaximo = salarioMaximo;
    }

    public boolean admite(BigDecimal salario) {
        return salario.compareTo(salarioMinimo) >= 0 && salario.compareTo(salarioMaximo) <= 0;
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public Departamento getDepartamento() { return departamento; }
    public BigDecimal getSalarioMinimo() { return salarioMinimo; }
    public BigDecimal getSalarioMaximo() { return salarioMaximo; }
}
