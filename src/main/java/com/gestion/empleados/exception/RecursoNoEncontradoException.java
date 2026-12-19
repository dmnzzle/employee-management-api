package com.gestion.empleados.exception;

/** El registro no existe o el usuario no puede verlo. Se responde con HTTP 404. */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String recurso, Long id) {
        super("No existe %s con id %d".formatted(recurso, id));
    }
}
