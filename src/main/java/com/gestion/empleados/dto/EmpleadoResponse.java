package com.gestion.empleados.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.gestion.empleados.entity.Empleado;
import com.gestion.empleados.entity.EstadoEmpleado;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * El documento, el teléfono y el salario se omiten para quien no gestiona personal.
 * La versión se envía de vuelta en el encabezado If-Match al actualizar.
 */
public record EmpleadoResponse(
        Long id,
        @JsonInclude(JsonInclude.Include.NON_NULL) String documento,
        String nombres,
        String apellidos,
        String correo,
        @JsonInclude(JsonInclude.Include.NON_NULL) String telefono,
        Referencia cargo,
        Referencia departamento,
        @JsonInclude(JsonInclude.Include.NON_NULL) BigDecimal salario,
        LocalDate fechaIngreso,
        @JsonInclude(JsonInclude.Include.NON_NULL) LocalDate fechaRetiro,
        EstadoEmpleado estado,
        long version
) {

    public record Referencia(Long id, String nombre) {
    }

    public static EmpleadoResponse desde(Empleado empleado, boolean conReservados) {
        var cargo = empleado.getCargo();
        var departamento = cargo.getDepartamento();
        return new EmpleadoResponse(
                empleado.getId(),
                conReservados ? empleado.getDocumento() : null,
                empleado.getNombres(),
                empleado.getApellidos(),
                empleado.getCorreo(),
                conReservados ? empleado.getTelefono() : null,
                new Referencia(cargo.getId(), cargo.getNombre()),
                new Referencia(departamento.getId(), departamento.getNombre()),
                conReservados ? empleado.getSalario() : null,
                empleado.getFechaIngreso(),
                empleado.getFechaRetiro(),
                empleado.getEstado(),
                empleado.getVersion());
    }
}
