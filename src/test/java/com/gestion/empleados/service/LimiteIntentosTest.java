package com.gestion.empleados.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.gestion.empleados.exception.DemasiadosIntentosException;
import com.gestion.empleados.security.LimiteIntentos;
import java.time.Clock;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LimiteIntentosTest {

    private static final String CORREO = "sara@example.com";
    private static final String IP = "10.0.0.1";

    private final Clock reloj = mock(Clock.class);
    private final LimiteIntentos limite = new LimiteIntentos(reloj);

    @BeforeEach
    void fijarHora() {
        when(reloj.instant()).thenReturn(DatosPrueba.AHORA);
    }

    @Test
    void bloqueaDespuesDeCincoFallos() {
        fallar(4);
        assertThatCode(() -> limite.comprobar(CORREO, IP)).doesNotThrowAnyException();

        fallar(1);
        assertThatThrownBy(() -> limite.comprobar(CORREO, IP)).isInstanceOf(DemasiadosIntentosException.class);
    }

    @Test
    void elBloqueoNoAfectaAOtraDireccion() {
        fallar(5);

        assertThatCode(() -> limite.comprobar(CORREO, "10.0.0.2")).doesNotThrowAnyException();
    }

    @Test
    void bloqueaUnaDireccionQuePruebaMuchosCorreos() {
        for (int i = 0; i < 29; i++) {
            limite.registrarFallo("persona" + i + "@example.com", IP);
        }
        assertThatCode(() -> limite.comprobar("otra@example.com", IP)).doesNotThrowAnyException();

        limite.registrarFallo("persona29@example.com", IP);
        assertThatThrownBy(() -> limite.comprobar("otra@example.com", IP))
                .isInstanceOf(DemasiadosIntentosException.class);
        assertThatCode(() -> limite.comprobar("otra@example.com", "10.0.0.2")).doesNotThrowAnyException();
    }

    @Test
    void unInicioCorrectoNoBorraLosFallosDeLaDireccion() {
        for (int i = 0; i < 30; i++) {
            limite.registrarFallo("persona" + i + "@example.com", IP);
        }
        limite.olvidar(CORREO, IP);

        assertThatThrownBy(() -> limite.comprobar(CORREO, IP)).isInstanceOf(DemasiadosIntentosException.class);
    }

    @Test
    void elBloqueoTerminaALosQuinceMinutos() {
        fallar(5);
        when(reloj.instant()).thenReturn(DatosPrueba.AHORA.plus(Duration.ofMinutes(15)));

        assertThatCode(() -> limite.comprobar(CORREO, IP)).doesNotThrowAnyException();
    }

    @Test
    void unInicioCorrectoReiniciaElConteo() {
        fallar(4);
        limite.olvidar(CORREO, IP);
        fallar(4);

        assertThatCode(() -> limite.comprobar(CORREO, IP)).doesNotThrowAnyException();
    }

    private void fallar(int veces) {
        for (int i = 0; i < veces; i++) {
            limite.registrarFallo(CORREO, IP);
        }
    }
}
