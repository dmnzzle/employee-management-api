package com.gestion.empleados.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.gestion.empleados.entity.Rol;
import com.gestion.empleados.entity.Usuario;
import com.gestion.empleados.exception.ReglaNegocioException;
import com.gestion.empleados.exception.SolicitudInvalidaException;
import com.gestion.empleados.repository.UsuarioRepository;
import com.gestion.empleados.security.UsuarioActual;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

class UsuarioServiceTest {

    private static final String CLAVE = "UnaClaveSegura2026";

    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final PasswordEncoder codificador = mock(PasswordEncoder.class);
    private final UsuarioService servicio = new UsuarioService(usuarios, codificador, DatosPrueba.RELOJ);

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
}
