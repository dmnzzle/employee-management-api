package com.gestion.empleados.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.gestion.empleados.dto.LoginRequest;
import com.gestion.empleados.dto.TokenResponse;
import com.gestion.empleados.entity.Rol;
import com.gestion.empleados.entity.TipoEvento;
import com.gestion.empleados.entity.Usuario;
import com.gestion.empleados.exception.CredencialesInvalidasException;
import com.gestion.empleados.repository.UsuarioRepository;
import com.gestion.empleados.security.LimiteIntentos;
import com.gestion.empleados.security.TokenService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

class AutenticacionServiceTest {

    private static final String IP = "10.0.0.1";

    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final PasswordEncoder codificador = mock(PasswordEncoder.class);
    private final TokenService tokens = mock(TokenService.class);
    private final LimiteIntentos limite = mock(LimiteIntentos.class);
    private final AuditoriaService auditoria = mock(AuditoriaService.class);
    private AutenticacionService servicio;

    private final Usuario usuario = DatosPrueba.usuario(4L, "Sara", Rol.CONSULTA);

    @BeforeEach
    void prepararServicio() {
        when(codificador.encode(any())).thenReturn("hash-de-referencia");
        when(codificador.matches("correcta", "hash")).thenReturn(true);
        when(usuarios.findByCorreo("sara@example.com")).thenReturn(Optional.of(usuario));
        when(tokens.generar(usuario)).thenReturn("token-firmado");
        servicio = new AutenticacionService(usuarios, codificador, tokens, limite, auditoria);
    }

    @Test
    void entregaUnTokenConCredencialesCorrectas() {
        TokenResponse respuesta = servicio.iniciarSesion(new LoginRequest("Sara@Example.com", "correcta"), IP);

        assertThat(respuesta.token()).isEqualTo("token-firmado");
        assertThat(respuesta.usuario().id()).isEqualTo(usuario.getId());
        verify(limite).olvidar("sara@example.com", IP);
    }

    @Test
    void rechazaUnaClaveIncorrecta() {
        assertThatThrownBy(() -> servicio.iniciarSesion(new LoginRequest("sara@example.com", "otra"), IP))
                .isInstanceOf(CredencialesInvalidasException.class);
        verify(tokens, never()).generar(any());
        verify(limite).registrarFallo("sara@example.com", IP);
    }

    @Test
    void comparaUnHashAunqueElCorreoNoExista() {
        when(usuarios.findByCorreo("nadie@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.iniciarSesion(new LoginRequest("nadie@example.com", "correcta"), IP))
                .isInstanceOf(CredencialesInvalidasException.class);
        verify(codificador).matches("correcta", "hash-de-referencia");
    }

    @Test
    void rechazaUnaCuentaInactiva() {
        usuario.cambiarActivo(false);

        assertThatThrownBy(() -> servicio.iniciarSesion(new LoginRequest("sara@example.com", "correcta"), IP))
                .isInstanceOf(CredencialesInvalidasException.class);
    }

    @Test
    void registraLosIntentosSinGuardarElCorreoEscrito() {
        when(usuarios.findByCorreo("nadie@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.iniciarSesion(new LoginRequest("nadie@example.com", "x"), IP))
                .isInstanceOf(CredencialesInvalidasException.class);
        assertThatThrownBy(() -> servicio.iniciarSesion(new LoginRequest("sara@example.com", "otra"), IP))
                .isInstanceOf(CredencialesInvalidasException.class);

        verify(auditoria).registrarComo(null, TipoEvento.INICIO_FALLIDO, null, "Correo no registrado");
        verify(auditoria).registrarComo(null, TipoEvento.INICIO_FALLIDO, 4L, "Contraseña incorrecta");
    }

    @Test
    void refuerzaLosHashesAntiguosAlEntrar() {
        when(codificador.upgradeEncoding("hash")).thenReturn(true);
        when(codificador.encode("correcta")).thenReturn("hash-fuerte");

        servicio.iniciarSesion(new LoginRequest("sara@example.com", "correcta"), IP);

        assertThat(usuario.getClaveHash()).isEqualTo("hash-fuerte");
        assertThat(usuario.getSesion()).isZero();
        verify(auditoria).registrarComo(4L, TipoEvento.INICIO_SESION, 4L, null);
    }
}
