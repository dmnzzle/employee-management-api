package com.gestion.empleados.entity;

public enum Rol {
    /** Administra las cuentas y elimina registros, además de todo lo que hace RRHH. */
    ADMIN,
    /** Gestiona empleados, departamentos y cargos, y consulta los reportes. */
    RRHH,
    /** Consulta el directorio, sin datos reservados. */
    CONSULTA;

    public boolean gestiona() {
        return this != CONSULTA;
    }
}
