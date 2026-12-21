package com.gestion.empleados.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gestion.empleados.exception.Problemas;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Rechaza los cuerpos de más de 64 KB antes de leerlos, para que nadie agote la memoria del servidor
 * con solicitudes enormes. Los datos de un empleado ocupan menos de 1 KB.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class LimiteTamanoSolicitud extends OncePerRequestFilter {

    static final long BYTES_MAXIMOS = 64 * 1024;

    private final ObjectMapper json;

    public LimiteTamanoSolicitud(ObjectMapper json) {
        this.json = json;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest solicitud, HttpServletResponse respuesta, FilterChain cadena)
            throws ServletException, IOException {
        if (solicitud.getContentLengthLong() > BYTES_MAXIMOS) {
            respuesta.setStatus(HttpStatus.PAYLOAD_TOO_LARGE.value());
            respuesta.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            json.writeValue(respuesta.getOutputStream(), Problemas.crear(HttpStatus.PAYLOAD_TOO_LARGE,
                    "Solicitud demasiado grande", "El cuerpo de la solicitud no puede superar 64 KB."));
            return;
        }
        // Sin Content-Length (envío por partes) se cuenta lo que se va leyendo.
        cadena.doFilter(solicitud.getContentLengthLong() < 0 ? new CuerpoLimitado(solicitud) : solicitud, respuesta);
    }

    private static final class CuerpoLimitado extends HttpServletRequestWrapper {

        private ServletInputStream limitado;

        private CuerpoLimitado(HttpServletRequest solicitud) {
            super(solicitud);
        }

        @Override
        public BufferedReader getReader() throws IOException {
            String codificacion = getCharacterEncoding();
            Charset juego = codificacion == null ? StandardCharsets.UTF_8 : Charset.forName(codificacion);
            return new BufferedReader(new InputStreamReader(getInputStream(), juego));
        }

        @Override
        public ServletInputStream getInputStream() throws IOException {
            if (limitado == null) {
                limitado = limitar(super.getInputStream());
            }
            return limitado;
        }

        private static ServletInputStream limitar(ServletInputStream original) {
            return new ServletInputStream() {
                private long leidos;

                @Override
                public int read() throws IOException {
                    int dato = original.read();
                    if (dato >= 0) {
                        contar(1);
                    }
                    return dato;
                }

                @Override
                public int read(byte[] destino, int desde, int cantidad) throws IOException {
                    int leidosAhora = original.read(destino, desde, cantidad);
                    if (leidosAhora > 0) {
                        contar(leidosAhora);
                    }
                    return leidosAhora;
                }

                private void contar(int cantidad) throws IOException {
                    leidos += cantidad;
                    if (leidos > BYTES_MAXIMOS) {
                        throw new IOException("El cuerpo de la solicitud supera 64 KB");
                    }
                }

                @Override
                public boolean isFinished() {
                    return original.isFinished();
                }

                @Override
                public boolean isReady() {
                    return original.isReady();
                }

                @Override
                public void setReadListener(ReadListener oyente) {
                    original.setReadListener(oyente);
                }
            };
        }
    }
}
