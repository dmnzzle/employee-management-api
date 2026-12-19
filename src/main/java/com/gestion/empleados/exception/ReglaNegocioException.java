package com.gestion.empleados.exception;

/** La solicitud es válida, pero incumple una regla del proceso. Se responde con HTTP 409. */
public class ReglaNegocioException extends RuntimeException {

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
