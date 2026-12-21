package com.gestion.empleados.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.gestion.empleados.entity.Rol;
import com.gestion.empleados.entity.TipoEvento;
import com.gestion.empleados.entity.Usuario;
import com.gestion.empleados.exception.ReglaNegocioException;
import com.gestion.empleados.exception.SolicitudInvalidaException;
import com.gestion.empleados.repository.UsuarioRepository;
import com.gestion.empleados.security.IpCliente;
import com.gestion.empleados.security.LimiteIntentos;
import com.gestion.empleados.security.UsuarioActual;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

class UsuarioServiceTest {

    private static final String CLAVE = "UnaClaveSegura2026";

    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final PasswordEncoder codificador = mock(PasswordEncoder.class);
    private final LimiteIntentos limite = mock(LimiteIntentos.class);
    private final AuditoriaService auditoria = mock(AuditoriaService.class);
    private final UsuarioService servicio = new UsuarioService(usuarios, codificador, limite, auditoria,
            DatosPrueba.RELOJ);

    @Test
    void guardaElHashDeLaClaveYElCorreoNormalizado() {
        when(codificador.encode(CLAVE)).thenReturn("hash-seguro");
        when(usuarios.save(any())).thenAnswer(llamada -> llamada.getArgument(0));

        servicio.crear(" Laura ", " Laura@Example.COM ", CLAVE, Rol.RRHH);

        ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).save(guardado.capture());
        assertThat(guardado.getValue().getClaveHash()).isEqualTo("hash-seguro");
        assertThat(guardado.getValue().getCorreo()).isEqualTo("laura@example.com");
    }

    @Test
    void rechazaCorreosRepetidosYClavesQueBcryptNoProcesa() {
        when(usuarios.existsByCorreo("laura@example.com")).thenReturn(true);

        assertThatThrownBy(() -> servicio.crear("Laura", "laura@example.com", CLAVE, Rol.RRHH))
                .isInstanceOf(ReglaNegocioException.class);
        assertThatThrownBy(() -> servicio.crear("Luis", "luis@example.com", "ñ".repeat(40), Rol.RRHH))
                .isInstanceOf(SolicitudInvalidaException.class);
        verify(usuarios, never()).save(any());
    }

    @Test
    void unAdministradorCambiaOtrasCuentasPeroNoLaSuya() {
        Usuario luis = DatosPrueba.usuario(2L, "Luis", Rol.CONSULTA);
        when(usuarios.findById(2L)).thenReturn(Optional.of(luis));
        UsuarioActual admin = new UsuarioActual(1L, Rol.ADMIN);

        servicio.actualizar(2L, Rol.RRHH, false, admin);

        assertThat(luis.getRol()).isEqualTo(Rol.RRHH);
        assertThat(luis.isActivo()).isFalse();
        assertThatThrownBy(() -> servicio.actualizar(1L, Rol.CONSULTA, true, admin))
                .isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    void cambiaLaClaveSoloConLaActualYCierraLasSesiones() {
        Usuario sara = DatosPrueba.usuario(3L, "Sara", Rol.CONSULTA);
        when(usuarios.findById(3L)).thenReturn(Optional.of(sara));
        when(codificador.matches("ClaveActual2026", "hash")).thenReturn(true);
        when(codificador.encode(CLAVE)).thenReturn("hash-nuevo");
        UsuarioActual actual = new UsuarioActual(3L, Rol.CONSULTA);

        assertThatThrownBy(() -> servicio.cambiarClave(actual, "equivocada", CLAVE))
                .isInstanceOf(SolicitudInvalidaException.class).hasMessageContaining("actual");
        assertThatThrownBy(() -> servicio.cambiarClave(actual, "ClaveActual2026", "ClaveActual2026"))
                .isInstanceOf(SolicitudInvalidaException.class).hasMessageContaining("distinta");
        assertThat(sara.getSesion()).isZero();

        servicio.cambiarClave(actual, "ClaveActual2026", CLAVE);

        assertThat(sara.getClaveHash()).isEqualTo("hash-nuevo");
        assertThat(sara.getSesion()).isEqualTo(1);
        verify(limite).registrarFallo("sara@example.com", IpCliente.DESCONOCIDA);
        verify(auditoria).registrar(TipoEvento.CAMBIO_CLAVE_FALLIDO, 3L, null);
        verify(auditoria).registrar(TipoEvento.CAMBIO_CLAVE, 3L, null);
    }

    @Test
    void rechazaClavesDebilesAlCrearUnaCuenta() {
        assertThatThrownBy(() -> servicio.crear("Laura", "laura@example.com", "LauraSegura2026", Rol.RRHH))
                .isInstanceOf(SolicitudInvalidaException.class);
        assertThatThrownBy(() -> servicio.crear("Luis", "luis@example.com", "Password2026!", Rol.RRHH))
                .isInstanceOf(SolicitudInvalidaException.class);
        verify(usuarios, never()).save(any());
    }

    @Test
    void elAdministradorRestableceOtraClaveYCierraSusSesiones() {
        Usuario luis = DatosPrueba.usuario(2L, "Luis", Rol.CONSULTA);
        when(usuarios.findById(2L)).thenReturn(Optional.of(luis));
        when(codificador.encode(CLAVE)).thenReturn("hash-restablecido");
        UsuarioActual admin = new UsuarioActual(1L, Rol.ADMIN);

        assertThatThrownBy(() -> servicio.restablecerClave(2L, "Qwerty123456", admin))
                .isInstanceOf(SolicitudInvalidaException.class);
        assertThatThrownBy(() -> servicio.restablecerClave(1L, CLAVE, admin))
                .isInstanceOf(ReglaNegocioException.class);

        servicio.restablecerClave(2L, CLAVE, admin);

        assertThat(luis.getClaveHash()).isEqualTo("hash-restablecido");
        assertThat(luis.getSesion()).isEqualTo(1);
        verify(auditoria).registrar(TipoEvento.RESTABLECIMIENTO_CLAVE, 2L, null);
    }

    @Test
    void cerrarSesionesInvalidaLosTokensDeLaCuenta() {
        Usuario sara = DatosPrueba.usuario(3L, "Sara", Rol.CONSULTA);
        when(usuarios.findById(3L)).thenReturn(Optional.of(sara));

        servicio.cerrarSesiones(new UsuarioActual(3L, Rol.CONSULTA));

        assertThat(sara.getSesion()).isEqualTo(1);
        verify(auditoria).registrar(TipoEvento.CIERRE_SESIONES, 3L, null);
    }
}
