package com.utn.bolsines.servicio;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import org.springframework.stereotype.Component;

/**
 * Hashing y verificación de contraseñas con PBKDF2 del JDK (RF-001, NRF-006,
 * D-P1).
 *
 * <p>Usa {@code PBKDF2WithHmacSHA256} con una sal aleatoria de 16 bytes por
 * usuario, {@value #ITERACIONES} iteraciones y una clave derivada de 256 bits.
 * No agrega dependencias: todo lo que necesita está en la biblioteca estándar
 * de Java 17.</p>
 *
 * <p>El resultado se serializa en un formato propio y estable para poder
 * verificar la contraseña después sin conocer la sal ni las iteraciones:</p>
 *
 * <pre>{@code pbkdf2$<iteraciones>$<salBase64>$<hashBase64>}</pre>
 *
 * <p>La comparación se hace con {@link MessageDigest#isEqual(byte[], byte[])}
 * para no filtrar información por tiempo. {@link #matches(String, String)}
 * devuelve {@code false} —sin lanzar excepción— si la contraseña o el hash
 * guardado son nulos, están vacíos o no respetan el formato.</p>
 *
 * <p><strong>La contraseña en claro nunca se registra, no se devuelve y no se
 * guarda:</strong> la base de datos solo almacena el hash que produce
 * {@link #hash(String)} y el objeto no expone ningún campo con la clave. El
 * registro de la aplicación solo informa que se verificó una credencial, nunca
 * su valor.</p>
 */
@Component
public class PasswordHasher {

    /** Iteraciones mínimas de PBKDF2 (D-P1): no se aceptan menos al verificar. */
    public static final int ITERACIONES = 120_000;

    /** Longitud de la clave derivada, en bits. */
    public static final int BITS_CLAVE = 256;

    /** Longitud de la sal aleatoria, en bytes. */
    private static final int BYTES_SAL = 16;

    private static final String PREFIJO = "pbkdf2";
    private static final String SEPARADOR = "$";
    private static final String ALGORITMO = "PBKDF2WithHmacSHA256";

    private final SecureRandom aleatorio = new SecureRandom();

    /**
     * Calcula el hash de una contraseña con una sal nueva.
     *
     * @param password contraseña en claro; se descarta al terminar
     * @return hash serializado, con el formato {@code pbkdf2$iteraciones$sal$hash}
     * @throws IllegalArgumentException si la contraseña es nula
     */
    public String hash(String password) {
        if (password == null) {
            throw new IllegalArgumentException("La contraseña a hashear no puede ser nula.");
        }
        byte[] sal = new byte[BYTES_SAL];
        aleatorio.nextBytes(sal);
        byte[] derivada = derivar(password, sal, ITERACIONES, BITS_CLAVE);
        return PREFIJO + SEPARADOR + ITERACIONES + SEPARADOR
                + Base64.getEncoder().encodeToString(sal) + SEPARADOR
                + Base64.getEncoder().encodeToString(derivada);
    }

    /**
     * Verifica una contraseña contra el hash guardado.
     *
     * @param password      contraseña en claro ingresada por el usuario
     * @param hashGuardado  hash persistido con el formato de {@link #hash(String)}
     * @return {@code true} solo si la contraseña corresponde; {@code false} ante
     *         cualquier hash nulo, vacío o mal formado
     */
    public boolean matches(String password, String hashGuardado) {
        if (password == null || hashGuardado == null || hashGuardado.isBlank()) {
            return false;
        }
        String[] partes = hashGuardado.split("\\" + SEPARADOR, -1);
        if (partes.length != 4 || !PREFIJO.equals(partes[0])) {
            return false;
        }
        try {
            int iteraciones = Integer.parseInt(partes[1]);
            if (iteraciones < ITERACIONES) {
                return false;
            }
            byte[] sal = Base64.getDecoder().decode(partes[2]);
            byte[] esperada = Base64.getDecoder().decode(partes[3]);
            if (sal.length == 0 || esperada.length == 0) {
                return false;
            }
            byte[] calculada = derivar(password, sal, iteraciones, esperada.length * 8);
            return MessageDigest.isEqual(esperada, calculada);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private byte[] derivar(String password, byte[] sal, int iteraciones, int bits) {
        char[] caracteres = password.toCharArray();
        PBEKeySpec especificacion = new PBEKeySpec(caracteres, sal, iteraciones, bits);
        try {
            return SecretKeyFactory.getInstance(ALGORITMO).generateSecret(especificacion).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No se pudo calcular el hash de la contraseña.", e);
        } finally {
            especificacion.clearPassword();
            Arrays.fill(caracteres, '\0');
        }
    }

    @Override
    public String toString() {
        return "PasswordHasher{pbkdf2, iteraciones=" + ITERACIONES + "}";
    }
}
