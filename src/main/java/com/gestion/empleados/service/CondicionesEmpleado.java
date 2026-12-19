package com.gestion.empleados.service;

import com.gestion.empleados.dto.FiltroEmpleados;
import com.gestion.empleados.entity.Empleado;
import com.gestion.empleados.entity.EstadoEmpleado;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/** Arma el WHERE de la consulta de empleados solo con los filtros recibidos. */
final class CondicionesEmpleado {

    private static final char ESCAPE = '\\';

    private CondicionesEmpleado() {
    }

    static Specification<Empleado> segun(FiltroEmpleados filtro, boolean conReservados) {
        return (empleado, consulta, cb) -> {
            List<Predicate> lista = new ArrayList<>();
            if (filtro.texto() != null && !filtro.texto().isBlank()) {
                lista.add(contieneTexto(empleado, cb, filtro.texto(), conReservados));
            }
            if (filtro.departamentoId() != null) {
                lista.add(cb.equal(empleado.get("cargo").get("departamento").get("id"), filtro.departamentoId()));
            }
            if (filtro.cargoId() != null) {
                lista.add(cb.equal(empleado.get("cargo").get("id"), filtro.cargoId()));
            }
            if (filtro.estado() != null) {
                lista.add(filtro.estado() == EstadoEmpleado.ACTIVO
                        ? cb.isNull(empleado.get("fechaRetiro")) : cb.isNotNull(empleado.get("fechaRetiro")));
            }
            Expression<LocalDate> ingreso = empleado.get("fechaIngreso");
            if (filtro.ingresoDesde() != null) {
                lista.add(cb.greaterThanOrEqualTo(ingreso, filtro.ingresoDesde()));
            }
            if (filtro.ingresoHasta() != null) {
                lista.add(cb.lessThanOrEqualTo(ingreso, filtro.ingresoHasta()));
            }
            return cb.and(lista.toArray(Predicate[]::new));
        };
    }

    /** El documento solo participa si quien busca puede verlo: de lo contrario, la búsqueda lo revelaría. */
    private static Predicate contieneTexto(Root<Empleado> empleado, CriteriaBuilder cb, String texto,
                                           boolean conReservados) {
        String patron = patron(texto);
        Expression<String> nombreCompleto = cb.concat(
                cb.concat(empleado.<String>get("nombres"), " "), empleado.<String>get("apellidos"));
        List<Predicate> opciones = new ArrayList<>();
        opciones.add(cb.like(cb.lower(nombreCompleto), patron, ESCAPE));
        opciones.add(cb.like(empleado.<String>get("correo"), patron, ESCAPE));
        if (conReservados) {
            opciones.add(cb.like(cb.lower(empleado.<String>get("documento")), patron, ESCAPE));
        }
        return cb.or(opciones.toArray(Predicate[]::new));
    }

    /** Escapa los comodines de LIKE para que "%" y "_" se busquen como texto. */
    static String patron(String texto) {
        String limpio = texto.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + limpio + "%";
    }
}
