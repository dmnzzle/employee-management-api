package com.gestion.empleados.service;

import com.gestion.empleados.dto.LoginRequest;
import com.gestion.empleados.dto.TokenResponse;
import com.gestion.empleados.dto.UsuarioResponse;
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
    private final String hashDeReferencia;

    public AutenticacionService(UsuarioRepository usuarios, PasswordEncoder codificador,
                                TokenService tokens, LimiteIntentos limite) {
        this.usuarios = usuarios;
        this.codificador = codificador;
        this.tokens = tokens;
        this.limite = limite;
        this.hashDeReferencia = codificador.encode("clave-de-referencia");
    }

    @Transactional(readOnly = true)
    public TokenResponse iniciarSesion(LoginRequest datos, String ip) {
        String correo = UsuarioService.normalizar(datos.correo());
        limite.comprobar(correo, ip);
        Usuario usuario = usuarios.findByCorreo(correo).orElse(null);
        // Se compara siempre un hash: así el tiempo de respuesta no revela si el correo existe.
        boolean claveCorrecta = codificador.matches(datos.clave(),
                usuario != null ? usuario.getClaveHash() : hashDeReferencia);
        if (usuario == null || !claveCorrecta || !usuario.isActivo()) {
            limite.registrarFallo(correo, ip);
            throw new CredencialesInvalidasException("El correo o la contraseña no son correctos");
        }
        limite.olvidar(correo, ip);
        return new TokenResponse(tokens.generar(usuario), "Bearer", tokens.getDuracionEnSegundos(),
                UsuarioResponse.desde(usuario));
    }
}
