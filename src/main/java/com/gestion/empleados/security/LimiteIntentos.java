package com.gestion.empleados.security;

import com.gestion.empleados.exception.DemasiadosIntentosException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Detiene los intentos repetidos de adivinar una contraseña. Cuenta por correo y dirección IP,
 * para que un tercero no pueda bloquear la cuenta de otra persona desde su propio equipo.
 * El conteo está en memoria: se reinicia con la aplicación y no se comparte entre servidores.
 */
@Component
public class LimiteIntentos {

    static final int MAXIMO_FALLOS = 5;
    static final Duration BLOQUEO = Duration.ofMinutes(15);
    private static final int REGISTROS_MAXIMOS = 10_000;

    private record Fallos(int cantidad, Instant ultimo) {
    }

    private final Clock reloj;
    private final Map<String, Fallos> registros = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Fallos> masAntiguo) {
            return size() > REGISTROS_MAXIMOS;
        }
    };

    public LimiteIntentos(Clock reloj) {
        this.reloj = reloj;
    }

    public synchronized void comprobar(String correo, String ip) {
        Fallos fallos = vigentes(correo, ip);
        if (fallos != null && fallos.cantidad() >= MAXIMO_FALLOS) {
            Duration espera = Duration.between(reloj.instant(), fallos.ultimo().plus(BLOQUEO));
            throw new DemasiadosIntentosException(Math.max(1, espera.toSeconds()));
        }
    }

    public synchronized void registrarFallo(String correo, String ip) {
        Fallos previos = vigentes(correo, ip);
        int cantidad = previos == null ? 1 : previos.cantidad() + 1;
        registros.put(clave(correo, ip), new Fallos(cantidad, reloj.instant()));
    }

    public synchronized void olvidar(String correo, String ip) {
        registros.remove(clave(correo, ip));
    }

    private Fallos vigentes(String correo, String ip) {
        Fallos fallos = registros.get(clave(correo, ip));
        if (fallos != null && !reloj.instant().isBefore(fallos.ultimo().plus(BLOQUEO))) {
            registros.remove(clave(correo, ip));
            return null;
        }
        return fallos;
    }

    private static String clave(String correo, String ip) {
        return correo + "|" + ip;
    }
}
