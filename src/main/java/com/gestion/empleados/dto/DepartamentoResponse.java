package com.gestion.empleados.dto;

import com.gestion.empleados.entity.Departamento;

public record DepartamentoResponse(Long id, String nombre, String descripcion) {

    public static DepartamentoResponse desde(Departamento departamento) {
        return new DepartamentoResponse(departamento.getId(), departamento.getNombre(),
                departamento.getDescripcion());
    }
}
