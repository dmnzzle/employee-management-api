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

/** Cuenta para usar la API. Es independiente de los registros de empleados. */
@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, unique = true, length = 150)
    private String correo;

    @Column(name = "clave_hash", nullable = false, length = 100)
    private String claveHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Rol rol;

    @Column(nullable = false)
    private boolean activo = true;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    /** Aumenta al cambiar la contraseña: los tokens con un número anterior dejan de servir. */
    @Column(nullable = false)
    private int sesion;

    protected Usuario() {
        // Requerido por JPA
    }

    public Usuario(String nombre, String correo, String claveHash, Rol rol, Instant creadoEn) {
        this.nombre = nombre;
        this.correo = correo;
        this.claveHash = claveHash;
        this.rol = rol;
        this.creadoEn = creadoEn;
    }

    public void cambiarRol(Rol rol) {
        this.rol = rol;
    }

    public void cambiarActivo(boolean activo) {
        this.activo = activo;
    }

    /** Guarda la nueva contraseña y cierra todas las sesiones abiertas con la anterior. */
    public void cambiarClave(String claveHash) {
        this.claveHash = claveHash;
        cerrarSesiones();
    }

    /** Invalida todos los tokens emitidos hasta ahora para esta cuenta. */
    public void cerrarSesiones() {
        this.sesion++;
    }

    /** Vuelve a cifrar la misma contraseña con parámetros más fuertes; las sesiones siguen abiertas. */
    public void reforzarHash(String claveHash) {
        this.claveHash = claveHash;
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getCorreo() { return correo; }
    public String getClaveHash() { return claveHash; }
    public Rol getRol() { return rol; }
    public boolean isActivo() { return activo; }
    public Instant getCreadoEn() { return creadoEn; }
    public int getSesion() { return sesion; }
}
