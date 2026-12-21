package com.gestion.empleados.exception;

/** El registro cambió después de que el cliente lo consultó. Se responde con HTTP 412. */
public class VersionDesactualizadaException extends RuntimeException {

    public VersionDesactualizadaException() {
        super("El registro cambió desde que lo consultó. Consúltelo de nuevo y repita la modificación");
    }
}
