package com.gestion.empleados.service;

import com.gestion.empleados.dto.LoginRequest;
import com.gestion.empleados.dto.TokenResponse;
import com.gestion.empleados.dto.UsuarioResponse;
import com.gestion.empleados.entity.TipoEvento;
import com.gestion.empleados.entity.Usuario;
import com.gestion.empleados.exception.CredencialesInvalidasException;
import com.gestion.empleados.repository.UsuarioRepository;
import com.gestion.empleados.security.LimiteIntentos;
import com.gestion.empleados.security.TokenService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AutenticacionService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder codificador;
    private final TokenService tokens;
    private final LimiteIntentos limite;
    private final AuditoriaService auditoria;
    private final String hashDeReferencia;

    public AutenticacionService(UsuarioRepository usuarios, PasswordEncoder codificador,
                                TokenService tokens, LimiteIntentos limite, AuditoriaService auditoria) {
        this.usuarios = usuarios;
        this.codificador = codificador;
        this.tokens = tokens;
        this.limite = limite;
        this.auditoria = auditoria;
        this.hashDeReferencia = codificador.encode("clave-de-referencia");
    }

    /** El intento fallido se guarda en la auditoría aunque la respuesta sea un error. */
    @Transactional(noRollbackFor = CredencialesInvalidasException.class)
    public TokenResponse iniciarSesion(LoginRequest datos, String ip) {
        String correo = UsuarioService.normalizar(datos.correo());
        limite.comprobar(correo, ip);
        Usuario usuario = usuarios.findByCorreo(correo).orElse(null);
        // Se compara siempre un hash: así el tiempo de respuesta no revela si el correo existe.
        boolean claveCorrecta = codificador.matches(datos.clave(),
                usuario != null ? usuario.getClaveHash() : hashDeReferencia);
        if (usuario == null || !claveCorrecta || !usuario.isActivo()) {
            limite.registrarFallo(correo, ip);
            // Si el correo no existe no se guarda: a veces se escribe la contraseña en ese campo.
            String motivo = usuario == null ? "Correo no registrado"
                    : claveCorrecta ? "Cuenta inactiva" : "Contraseña incorrecta";
            auditoria.registrarComo(null, TipoEvento.INICIO_FALLIDO, usuario == null ? null : usuario.getId(), motivo);
            throw new CredencialesInvalidasException("El correo o la contraseña no son correctos");
        }
        limite.olvidar(correo, ip);
        // Las contraseñas guardadas con un costo de BCrypt menor se vuelven a cifrar al entrar.
        if (codificador.upgradeEncoding(usuario.getClaveHash())) {
            usuario.reforzarHash(codificador.encode(datos.clave()));
        }
        auditoria.registrarComo(usuario.getId(), TipoEvento.INICIO_SESION, usuario.getId(), null);
        return new TokenResponse(tokens.generar(usuario), "Bearer", tokens.getDuracionEnSegundos(),
                UsuarioResponse.desde(usuario));
    }
}
