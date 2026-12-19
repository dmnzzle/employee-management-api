package com.gestion.empleados.service;

import com.gestion.empleados.dto.PaginaResponse;
import com.gestion.empleados.dto.UsuarioResponse;
import com.gestion.empleados.entity.Rol;
import com.gestion.empleados.entity.Usuario;
import com.gestion.empleados.exception.RecursoNoEncontradoException;
import com.gestion.empleados.exception.ReglaNegocioException;
import com.gestion.empleados.exception.SolicitudInvalidaException;
import com.gestion.empleados.repository.UsuarioRepository;
import com.gestion.empleados.security.UsuarioActual;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Locale;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {

    /** BCrypt no procesa más de 72 bytes; una letra con tilde ocupa dos. */
    private static final int BYTES_MAXIMOS_CLAVE = 72;

    private final UsuarioRepository usuarios;
    private final PasswordEncoder codificador;
    private final Clock reloj;

    public UsuarioService(UsuarioRepository usuarios, PasswordEncoder codificador, Clock reloj) {
        this.usuarios = usuarios;
        this.codificador = codificador;
        this.reloj = reloj;
    }

    @Transactional
    public UsuarioResponse crear(String nombre, String correo, String clave, Rol rol) {
        String correoNormalizado = normalizar(correo);
        if (clave.getBytes(StandardCharsets.UTF_8).length > BYTES_MAXIMOS_CLAVE) {
            throw new SolicitudInvalidaException("La contraseña es demasiado larga");
        }
        if (usuarios.existsByCorreo(correoNormalizado)) {
            throw new ReglaNegocioException("Ya existe una cuenta con ese correo");
        }
        return UsuarioResponse.desde(usuarios.save(new Usuario(
                nombre.trim(), correoNormalizado, codificador.encode(clave), rol, reloj.instant())));
    }

    @Transactional(readOnly = true)
    public PaginaResponse<UsuarioResponse> consultar(int pagina, int tamano) {
        return PaginaResponse.desde(usuarios.findAll(PageRequest.of(pagina, tamano, Sort.by("nombre", "id")))
                .map(UsuarioResponse::desde));
    }

    @Transactional(readOnly = true)
    public UsuarioResponse obtener(Long id) {
        return UsuarioResponse.desde(buscar(id));
    }

    /** Nadie cambia su propia cuenta: así el sistema nunca se queda sin administradores. */
    @Transactional
    public UsuarioResponse actualizar(Long id, Rol rol, boolean activo, UsuarioActual actual) {
        if (id.equals(actual.id())) {
            throw new ReglaNegocioException("No puede cambiar el rol ni el estado de su propia cuenta");
        }
        Usuario usuario = buscar(id);
        usuario.cambiarRol(rol);
        usuario.cambiarActivo(activo);
        return UsuarioResponse.desde(usuario);
    }

    static String normalizar(String correo) {
        return correo.trim().toLowerCase(Locale.ROOT);
    }

    private Usuario buscar(Long id) {
        return usuarios.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("un usuario", id));
    }
}
