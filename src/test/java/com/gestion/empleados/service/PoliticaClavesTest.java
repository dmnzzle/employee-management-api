package com.gestion.empleados.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gestion.empleados.exception.SolicitudInvalidaException;
import org.junit.jupiter.api.Test;

class PoliticaClavesTest {

    private static final String CORREO = "laura@example.com";
    private static final String NOMBRE = "Laura Gómez";

    @Test
    void aceptaUnaFraseLarga() {
        assertThatCode(() -> PoliticaClaves.validar("Tres gatos en Bogotá 2026", CORREO, NOMBRE))
                .doesNotThrowAnyException();
        assertThatCode(() -> PoliticaClaves.validar("UnaClaveSegura2026", CORREO, NOMBRE))
                .doesNotThrowAnyException();
    }

    @Test
    void rechazaLasClavesCortasLargasORepetitivas() {
        rechaza("Corta2026!", "al menos 12");
        rechaza("ñ".repeat(40), "demasiado larga");
        rechaza("aaaaaaaaaaaa1", "repite");
    }

    @Test
    void rechazaLasClavesComunesAunqueLlevenNumeros() {
        rechaza("Password2026!", "común");
        rechaza("Qwerty123456", "común");
        rechaza("Contraseña2026", "común");
        rechaza("123456789012", "solo números");
    }

    @Test
    void rechazaLasClavesConElNombreOElCorreo() {
        rechaza("LauraClave2026", "nombre");
        rechaza("SoyGomezDe2026", "nombre");
    }

    private static void rechaza(String clave, String motivo) {
        assertThatThrownBy(() -> PoliticaClaves.validar(clave, CORREO, NOMBRE))
                .isInstanceOf(SolicitudInvalidaException.class)
                .hasMessageContaining(motivo);
    }
}
