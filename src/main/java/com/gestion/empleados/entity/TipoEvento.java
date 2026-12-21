package com.gestion.empleados.entity;

/** Acciones que quedan en el registro de auditoría de seguridad. */
public enum TipoEvento {
    INICIO_SESION,
    INICIO_FALLIDO,
    CIERRE_SESIONES,
    CAMBIO_CLAVE,
    CAMBIO_CLAVE_FALLIDO,
    RESTABLECIMIENTO_CLAVE,
    CUENTA_CREADA,
    CUENTA_MODIFICADA,
    EMPLEADO_ELIMINADO
}
