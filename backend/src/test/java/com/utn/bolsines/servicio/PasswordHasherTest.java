package com.utn.bolsines.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Hashing y verificación de contraseñas (RF-001, NRF-006, D-P1).
 *
 * <p>Sin Spring: verifica el formato estable, la sal por usuario y que una
 * contraseña nunca se devuelva en claro.</p>
 */
class PasswordHasherTest {

    private final PasswordHasher hasher = new PasswordHasher();

    @Test
    void hasheaEnElFormatoEstableConSalPorUsuario() {
        String primero = hasher.hash("CMC");
        String segundo = hasher.hash("CMC");

        assertTrue(primero.startsWith("pbkdf2$120000$"), "formato esperado: " + primero);
        assertEquals(4, primero.split("\\$").length);
        assertNotEquals(primero, segundo, "cada hash debe usar una sal nueva");
        assertFalse(primero.contains("CMC"), "el hash no debe contener la contraseña");
    }

    @Test
    void verificaLaContrasenaCorrectaYRechazaLaIncorrecta() {
        String guardado = hasher.hash("CMJ1");

        assertTrue(hasher.matches("CMJ1", guardado));
        assertFalse(hasher.matches("CMC", guardado));
        assertFalse(hasher.matches("cmj1", guardado));
    }

    @Test
    void devuelveFalsoSinLanzarSiElHashGuardadoEsInvalido() {
        assertFalse(hasher.matches("CMC", null));
        assertFalse(hasher.matches("CMC", ""));
        assertFalse(hasher.matches("CMC", "   "));
        assertFalse(hasher.matches("CMC", "texto-plano"));
        assertFalse(hasher.matches("CMC", "pbkdf2$120000$no-es-base64$tampoco"));
        assertFalse(hasher.matches("CMC", "bcrypt$120000$c2Fs$aGFzaA=="));
        assertFalse(hasher.matches("CMC", "pbkdf2$999$c2Fs$aGFzaA=="),
                "no se aceptan menos iteraciones que las mínimas");
        assertFalse(hasher.matches(null, hasher.hash("CMC")));
    }

    @Test
    void noExponeLaContrasenaEnToString() {
        PasswordHasher otro = new PasswordHasher();

        assertFalse(otro.toString().contains("CMC"));
        assertTrue(otro.toString().contains("pbkdf2"));
    }
}
