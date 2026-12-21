package com.gestion.empleados.security;

import com.gestion.empleados.exception.DemasiadosIntentosException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Detiene los intentos repetidos de adivinar contraseñas con dos contadores:
 * <ul>
 *   <li>Por correo y dirección IP: protege una cuenta sin que un tercero pueda bloquearla desde otro equipo.</li>
 *   <li>Por dirección IP: frena a quien prueba pocas contraseñas contra muchos correos distintos.
 *       Un inicio correcto no lo reinicia, para que una cuenta propia no sirva para borrar los fallos.</li>
 * </ul>
 * El conteo está en memoria: se reinicia con la aplicación y no se comparte entre servidores.
 */
@Component
public class LimiteIntentos {

    static final int MAXIMO_FALLOS = 5;
    static final int MAXIMO_FALLOS_POR_IP = 30;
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
        exigirMenosDe(MAXIMO_FALLOS, claveCuenta(correo, ip));
        exigirMenosDe(MAXIMO_FALLOS_POR_IP, claveIp(ip));
    }

    public synchronized void registrarFallo(String correo, String ip) {
        sumar(claveCuenta(correo, ip));
        sumar(claveIp(ip));
    }

    public synchronized void olvidar(String correo, String ip) {
        registros.remove(claveCuenta(correo, ip));
    }

    private void exigirMenosDe(int maximo, String clave) {
        Fallos fallos = vigentes(clave);
        if (fallos != null && fallos.cantidad() >= maximo) {
            Duration espera = Duration.between(reloj.instant(), fallos.ultimo().plus(BLOQUEO));
            throw new DemasiadosIntentosException(Math.max(1, espera.toSeconds()));
        }
    }

    private void sumar(String clave) {
        Fallos previos = vigentes(clave);
        int cantidad = previos == null ? 1 : previos.cantidad() + 1;
        registros.put(clave, new Fallos(cantidad, reloj.instant()));
    }

    private Fallos vigentes(String clave) {
        Fallos fallos = registros.get(clave);
        if (fallos != null && !reloj.instant().isBefore(fallos.ultimo().plus(BLOQUEO))) {
            registros.remove(clave);
            return null;
        }
        return fallos;
    }

    private static String claveCuenta(String correo, String ip) {
        return "cuenta|" + correo + "|" + ip;
    }

    private static String claveIp(String ip) {
        return "ip|" + ip;
    }
}
