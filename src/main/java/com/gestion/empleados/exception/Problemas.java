package com.gestion.empleados.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

/** Crea las respuestas de error con el formato Problem Details (RFC 9457). */
public final class Problemas {

    private Problemas() {
    }

    public static ProblemDetail crear(HttpStatus estado, String titulo, String detalle) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(estado, detalle);
        problema.setTitle(titulo);
        return problema;
    }
}
