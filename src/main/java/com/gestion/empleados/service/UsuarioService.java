package com.gestion.empleados.service;

import com.gestion.empleados.dto.PaginaResponse;
import com.gestion.empleados.dto.UsuarioResponse;
import com.gestion.empleados.entity.Rol;
import com.gestion.empleados.entity.TipoEvento;
import com.gestion.empleados.entity.Usuario;
import com.gestion.empleados.exception.RecursoNoEncontradoException;
import com.gestion.empleados.exception.ReglaNegocioException;
import com.gestion.empleados.exception.SolicitudInvalidaException;
import com.gestion.empleados.repository.UsuarioRepository;
import com.gestion.empleados.security.IpCliente;
import com.gestion.empleados.security.LimiteIntentos;
import com.gestion.empleados.security.UsuarioActual;
import java.time.Clock;
import java.util.Locale;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder codificador;
    private final LimiteIntentos limite;
    private final AuditoriaService auditoria;
    private final Clock reloj;

    public UsuarioService(UsuarioRepository usuarios, PasswordEncoder codificador, LimiteIntentos limite,
                          AuditoriaService auditoria, Clock reloj) {
        this.usuarios = usuarios;
        this.codificador = codificador;
        this.limite = limite;
        this.auditoria = auditoria;
        this.reloj = reloj;
    }

    @Transactional
    public UsuarioResponse crear(String nombre, String correo, String clave, Rol rol) {
        String correoNormalizado = normalizar(correo);
        PoliticaClaves.validar(clave, correoNormalizado, nombre);
        if (usuarios.existsByCorreo(correoNormalizado)) {
            throw new ReglaNegocioException("Ya existe una cuenta con ese correo");
        }
        Usuario usuario = usuarios.save(new Usuario(
                nombre.trim(), correoNormalizado, codificador.encode(clave), rol, reloj.instant()));
        auditoria.registrar(TipoEvento.CUENTA_CREADA, usuario.getId(), "Rol: " + rol);
        return UsuarioResponse.desde(usuario);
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

    /**
     * Nadie cambia su propia cuenta: así el sistema nunca se queda sin administradores. Quitar un rol o
     * desactivar la cuenta tiene efecto en la siguiente solicitud, porque el rol se consulta cada vez.
     */
    @Transactional
    public UsuarioResponse actualizar(Long id, Rol rol, boolean activo, UsuarioActual actual) {
        exigirOtraCuenta(id, actual, "No puede cambiar el rol ni el estado de su propia cuenta");
        Usuario usuario = buscar(id);
        String antes = describir(usuario.getRol(), usuario.isActivo());
        usuario.cambiarRol(rol);
        usuario.cambiarActivo(activo);
        auditoria.registrar(TipoEvento.CUENTA_MODIFICADA, id, antes + " -> " + describir(rol, activo));
        return UsuarioResponse.desde(usuario);
    }

    /**
     * Exige la contraseña vigente, para que un token robado no baste para apropiarse de la cuenta, y
     * cuenta los fallos con el mismo límite del inicio de sesión, para que no sirva para adivinarla.
     * Al cambiarla se cierran todas las sesiones: la persona vuelve a iniciar sesión con la nueva.
     */
    @Transactional(noRollbackFor = SolicitudInvalidaException.class)
    public void cambiarClave(UsuarioActual actual, String claveActual, String claveNueva) {
        Usuario usuario = buscar(actual.id());
        String ip = IpCliente.actual();
        limite.comprobar(usuario.getCorreo(), ip);
        if (!codificador.matches(claveActual, usuario.getClaveHash())) {
            limite.registrarFallo(usuario.getCorreo(), ip);
            auditoria.registrar(TipoEvento.CAMBIO_CLAVE_FALLIDO, usuario.getId(), null);
            throw new SolicitudInvalidaException("La contraseña actual no es correcta");
        }
        PoliticaClaves.validar(claveNueva, usuario.getCorreo(), usuario.getNombre());
        if (codificador.matches(claveNueva, usuario.getClaveHash())) {
            throw new SolicitudInvalidaException("La nueva contraseña debe ser distinta de la actual");
        }
        limite.olvidar(usuario.getCorreo(), ip);
        usuario.cambiarClave(codificador.encode(claveNueva));
        auditoria.registrar(TipoEvento.CAMBIO_CLAVE, usuario.getId(), null);
    }

    /** Para quien olvidó su contraseña: el administrador asigna una nueva y se cierran sus sesiones. */
    @Transactional
    public void restablecerClave(Long id, String claveNueva, UsuarioActual actual) {
        exigirOtraCuenta(id, actual, "Para su propia cuenta use el cambio de contraseña");
        Usuario usuario = buscar(id);
        PoliticaClaves.validar(claveNueva, usuario.getCorreo(), usuario.getNombre());
        usuario.cambiarClave(codificador.encode(claveNueva));
        auditoria.registrar(TipoEvento.RESTABLECIMIENTO_CLAVE, id, null);
    }

    /** Invalida todos los tokens de la cuenta, en cualquier equipo. */
    @Transactional
    public void cerrarSesiones(UsuarioActual actual) {
        buscar(actual.id()).cerrarSesiones();
        auditoria.registrar(TipoEvento.CIERRE_SESIONES, actual.id(), null);
    }

    static String normalizar(String correo) {
        return correo.trim().toLowerCase(Locale.ROOT);
    }

    private static void exigirOtraCuenta(Long id, UsuarioActual actual, String mensaje) {
        if (id.equals(actual.id())) {
            throw new ReglaNegocioException(mensaje);
        }
    }

    private static String describir(Rol rol, boolean activo) {
        return rol + (activo ? " activa" : " inactiva");
    }

    private Usuario buscar(Long id) {
        return usuarios.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("un usuario", id));
    }
}
