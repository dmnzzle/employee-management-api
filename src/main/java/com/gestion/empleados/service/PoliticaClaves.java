package com.gestion.empleados.service;

import com.gestion.empleados.exception.SolicitudInvalidaException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.Locale;
import java.util.Set;

/**
 * Reglas para aceptar una contraseña, basadas en la guía NIST SP 800-63B: importa la longitud y
 * que no sea fácil de adivinar, no obligar a mezclar mayúsculas y símbolos.
 */
public final class PoliticaClaves {

    public static final int LONGITUD_MINIMA = 12;
    /** BCrypt no procesa más de 72 bytes; una letra con tilde ocupa dos. */
    static final int BYTES_MAXIMOS = 72;
    private static final int CARACTERES_DISTINTOS = 5;
    private static final int LONGITUD_MINIMA_DATO_PERSONAL = 3;

    /**
     * Palabras con las que empiezan las contraseñas más usadas. Se comparan con las letras de la
     * contraseña, de modo que "Password2026!" o "Qwerty123456" también se rechazan.
     */
    private static final Set<String> PALABRAS_COMUNES = Set.of(
            "password", "passw", "pass", "contrasena", "clave", "claves", "secreto", "secret",
            "qwerty", "qwertyuiop", "asdf", "asdfgh", "asdfghjkl", "zxcvbn", "qazwsx", "azerty",
            "abc", "abcd", "abcdef", "abcdefgh", "admin", "administrador", "administrator", "root",
            "usuario", "user", "login", "welcome", "bienvenido", "bienvenida", "letmein", "iloveyou",
            "teamo", "teamomucho", "amor", "monkey", "dragon", "football", "futbol", "baseball",
            "master", "princess", "princesa", "sunshine", "shadow", "superman", "batman", "hello",
            "hola", "changeme", "cambiame", "default", "test", "prueba", "demo", "empleado",
            "empleados", "empresa", "colombia", "bogota", "millonarios", "nacional", "america",
            "trustno", "starwars", "pokemon");

    private PoliticaClaves() {
    }

    /**
     * @param clave  contraseña propuesta
     * @param correo correo de la cuenta, para impedir que la contraseña lo contenga
     * @param nombre nombre de la persona, con el mismo fin
     */
    public static void validar(String clave, String correo, String nombre) {
        if (clave == null || clave.codePointCount(0, clave.length()) < LONGITUD_MINIMA) {
            throw invalida("La contraseña debe tener al menos " + LONGITUD_MINIMA + " caracteres");
        }
        if (clave.getBytes(StandardCharsets.UTF_8).length > BYTES_MAXIMOS) {
            throw invalida("La contraseña es demasiado larga");
        }
        if (clave.codePoints().distinct().count() < CARACTERES_DISTINTOS) {
            throw invalida("La contraseña repite demasiado los mismos caracteres");
        }
        String simple = simplificar(clave);
        String letras = simple.replaceAll("[^a-z]", "");
        if (letras.isEmpty()) {
            throw invalida("La contraseña no puede tener solo números o símbolos");
        }
        if (PALABRAS_COMUNES.contains(letras)) {
            throw invalida("La contraseña es demasiado común");
        }
        if (contieneDatoPersonal(simple, correo, nombre)) {
            throw invalida("La contraseña no puede contener su nombre ni su correo");
        }
    }

    private static boolean contieneDatoPersonal(String clave, String correo, String nombre) {
        if (correo != null) {
            String usuario = simplificar(correo.split("@", 2)[0]);
            if (usuario.length() >= LONGITUD_MINIMA_DATO_PERSONAL && clave.contains(usuario)) {
                return true;
            }
        }
        if (nombre != null) {
            for (String parte : simplificar(nombre).split("[^a-z0-9]+")) {
                if (parte.length() >= LONGITUD_MINIMA_DATO_PERSONAL && clave.contains(parte)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Minúsculas y sin tildes: "Andrés" y "andres" cuentan igual. */
    private static String simplificar(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }

    private static SolicitudInvalidaException invalida(String mensaje) {
        return new SolicitudInvalidaException(mensaje);
    }
}
