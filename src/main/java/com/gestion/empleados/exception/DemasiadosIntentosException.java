package com.gestion.empleados.exception;

/** La cuenta se bloqueó por intentos fallidos. Se responde con HTTP 429. */
public class DemasiadosIntentosException extends RuntimeException {

    private final long segundosDeEspera;

    public DemasiadosIntentosException(long segundosDeEspera) {
        super("Demasiados intentos fallidos. Espere unos minutos antes de intentar de nuevo");
        this.segundosDeEspera = segundosDeEspera;
    }

    public long getSegundosDeEspera() {
        return segundosDeEspera;
    }
}
