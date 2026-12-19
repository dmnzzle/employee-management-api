package com.gestion.empleados.exception;

/** Los datos enviados no son válidos para la operación. Se responde con HTTP 400. */
public class SolicitudInvalidaException extends RuntimeException {

    public SolicitudInvalidaException(String mensaje) {
        super(mensaje);
    }
}
