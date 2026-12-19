package com.gestion.empleados.service;

final class Textos {

    private Textos() {
    }

    /** Un texto opcional vacío se guarda como null. */
    static String opcional(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
