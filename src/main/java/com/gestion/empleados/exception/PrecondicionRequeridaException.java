package com.gestion.empleados.exception;

/** Falta el encabezado If-Match con la versión que se quiere modificar. Se responde con HTTP 428. */
public class PrecondicionRequeridaException extends RuntimeException {

    public PrecondicionRequeridaException() {
        super("Envíe el encabezado If-Match con el ETag que obtuvo al consultar el registro");
    }
}
