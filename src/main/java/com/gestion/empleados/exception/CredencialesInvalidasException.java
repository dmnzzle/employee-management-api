package com.gestion.empleados.exception;

/** No indica si falló el correo o la contraseña. Se responde con HTTP 401. */
public class CredencialesInvalidasException extends RuntimeException {

    public CredencialesInvalidasException(String mensaje) {
        super(mensaje);
    }
}
