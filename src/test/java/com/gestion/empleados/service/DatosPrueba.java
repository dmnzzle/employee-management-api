package com.gestion.empleados.service;

import com.gestion.empleados.dto.EmpleadoRequest;
import com.gestion.empleados.entity.Cargo;
import com.gestion.empleados.entity.Departamento;
import com.gestion.empleados.entity.Empleado;
import com.gestion.empleados.entity.Rol;
import com.gestion.empleados.entity.Usuario;
import com.gestion.empleados.security.UsuarioActual;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

final class DatosPrueba {

    /** 15 de junio de 2026, 10:00 a. m. en Bogotá. */
    static final Instant AHORA = Instant.parse("2026-06-15T15:00:00Z");
    static final Clock RELOJ = Clock.fixed(AHORA, ZoneId.of("America/Bogota"));
    static final LocalDate HOY = LocalDate.of(2026, 6, 15);
    static final LocalDate INGRESO = LocalDate.of(2024, 3, 1);
    static final UsuarioActual RRHH = new UsuarioActual(1L, Rol.RRHH);
    static final UsuarioActual CONSULTA = new UsuarioActual(2L, Rol.CONSULTA);

    private DatosPrueba() {
    }

    static Departamento departamento(Long id, String nombre) {
        return conId(new Departamento(nombre, null), id);
    }

    /** Banda salarial de 1000 a 2000. */
    static Cargo cargo(Long id, String nombre, Departamento departamento) {
        return conId(new Cargo(nombre, departamento, valor(1000), valor(2000)), id);
    }

    static Empleado empleado(Long id, Cargo cargo) {
        return conId(new Empleado("DOC-" + id, "Ana", "Ruiz", "ana" + id + "@example.com", "6015550100",
                cargo, valor(1500), INGRESO, RELOJ.instant()), id);
    }

    static Usuario usuario(Long id, String nombre, Rol rol) {
        return conId(new Usuario(nombre, nombre.toLowerCase() + "@example.com", "hash", rol, RELOJ.instant()), id);
    }

    static EmpleadoRequest solicitud(String documento, String correo, Long cargoId, long salario) {
        return new EmpleadoRequest(documento, " Ana ", "Ruiz", correo, " ", cargoId, valor(salario), INGRESO);
    }

    static BigDecimal valor(long numero) {
        return BigDecimal.valueOf(numero);
    }

    /** La base de datos asigna el id; en las pruebas se asigna por reflexión. */
    static <T> T conId(T entidad, Long id) {
        try {
            Field campo = entidad.getClass().getDeclaredField("id");
            campo.setAccessible(true);
            campo.set(entidad, id);
            return entidad;
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
