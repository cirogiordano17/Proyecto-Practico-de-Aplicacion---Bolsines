package com.utn.bolsines.modelo;

import static com.utn.bolsines.modelo.DominioFixtures.ahora;
import static com.utn.bolsines.modelo.DominioFixtures.comision;
import static com.utn.bolsines.modelo.DominioFixtures.empleado;
import static com.utn.bolsines.modelo.DominioFixtures.empleadoGCM;
import static com.utn.bolsines.modelo.DominioFixtures.estadoBolson;
import static com.utn.bolsines.modelo.DominioFixtures.usuario;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.utn.bolsines.modelo.excepciones.ErroresDeNegocio.ErrorDeNegocioException;
import org.junit.jupiter.api.Test;

/**
 * Identidad y sesión: {@link Estado#esEnviado()}, {@link Rol#esGCM()},
 * {@link Empleado}, {@link ComisionMedica#esTuNombre(String)},
 * {@link Usuario} y {@link Sesion} (RF-001, RF-007, RF-008, RF-030, NRF-006).
 */
class IdentidadTest {

    @Test
    void esEnviadoSoloConElEstadoEnviado() {
        assertTrue(estadoBolson(Estado.BOLSON_ENVIADO).esEnviado());
        assertFalse(estadoBolson(Estado.BOLSON_CERRADO).esEnviado());
        assertFalse(estadoBolson(Estado.BOLSON_RECIBIDO_EN_CM_DESTINO).esEnviado());
    }

    @Test
    void esGCMSoloConElRolGcm() {
        assertTrue(new Rol("GCM", "Gerente de Comisión Médica").esGCM());
        assertFalse(new Rol("EB", "Encargado de Bolsines").esGCM());
        assertFalse(new Rol("ED", "Encargado de Documentación").esGCM());
    }

    @Test
    void sosGCMReconoceAlGerenteDeComisionMedica() {
        ComisionMedica cmj1 = comision("CMJ1");

        assertTrue(empleadoGCM("gcm.cmj1", cmj1).sosGCM());
        assertFalse(empleado("eb", cmj1).sosGCM());
        assertFalse(new Empleado("Sin", "Rol", "sin@ejemplo.gob.ar", null, usuario("sin.rol"), cmj1).sosGCM());
    }

    @Test
    void esTuUsuarioComparaPorNombreDeUsuario() {
        Empleado empleado = empleado("eb", comision("CMC"));

        assertTrue(empleado.esTuUsuario("eb"));
        assertTrue(empleado.esTuUsuario(usuario("eb")), "compara por nombre aunque sea otra instancia");
        assertFalse(empleado.esTuUsuario("otro"));
        assertFalse(empleado.esTuUsuario((String) null));
        assertFalse(empleado.esTuUsuario((Usuario) null));
    }

    @Test
    void esTuCMComparaPorCodigoDeComision() {
        Empleado empleado = empleado("eb", comision("CMC"));

        assertTrue(empleado.esTuCM(comision("CMC")), "compara por código aunque sea otra instancia");
        assertFalse(empleado.esTuCM(comision("CMJ1")));
        assertFalse(empleado.esTuCM(null));
    }

    @Test
    void unEmpleadoSinAsignacionNoTieneCM() {
        Empleado empleado = new Empleado("Sin", "Asignación", "sin@ejemplo.gob.ar", new Rol("EB", "EB"),
                usuario("sin.cm"), null);

        assertNull(empleado.obtenerNombreCM());
        assertFalse(empleado.esTuCM(comision("CMC")));
    }

    @Test
    void obtenerNombreCMDevuelveNombreYCodigoDeLaComisionAsignada() {
        Empleado empleado = empleado("eb", comision("CMC"));

        assertEquals(new Empleado.DatosCM("Comisión CMC", "CMC"), empleado.obtenerNombreCM());
    }

    @Test
    void getEmailDevuelveElCorreoDelEmpleado() {
        Empleado empleado = empleadoGCM("gcm.cmj1", comision("CMJ1"));

        assertEquals("gcm.cmj1@ejemplo.gob.ar", empleado.getEmail());
    }

    @Test
    void esTuNombreComparaElNombreDeLaComision() {
        ComisionMedica cmc = comision("CMC");

        assertTrue(cmc.esTuNombre("Comisión CMC"));
        assertFalse(cmc.esTuNombre("Comisión CMJ1"));
        assertFalse(cmc.esTuNombre(null));
    }

    @Test
    void elUsuarioGuardaElHashYNoExponeLaContrasenaEnToString() {
        Usuario usuario = new Usuario("eb", "pbkdf2$1000$sal$hash");

        assertEquals("pbkdf2$1000$sal$hash", usuario.getPassword());
        assertFalse(usuario.toString().contains("pbkdf2"), "toString() no debe contener la contraseña");
        assertFalse(usuario.toString().contains("sal"), "toString() no debe contener la contraseña");
        assertNotEquals("CMC", usuario.getPassword(), "no se guarda la contraseña en texto plano");
        assertEquals("eb", usuario.getNombre());
    }

    @Test
    void laSesionActivaDevuelveElUsuarioLogueado() {
        Usuario usuario = usuario("eb");
        Sesion sesion = new Sesion(usuario, ahora());

        assertEquals(usuario, sesion.getUsuarioLogueado());
        assertNull(sesion.getFechaHoraFin());
    }

    @Test
    void cerrarLaSesionRegistraLaFechaHoraDeFinYDejaDeDevolverElUsuario() {
        Sesion sesion = new Sesion(usuario("eb"), ahora());

        sesion.cerrar(ahora().plusMinutes(30));

        assertEquals(ahora().plusMinutes(30), sesion.getFechaHoraFin());
        assertNull(sesion.getUsuarioLogueado(), "una sesión cerrada no tiene usuario logueado");
    }

    @Test
    void cerrarUnaSesionYaCerradaFalla() {
        Sesion sesion = new Sesion(usuario("eb"), ahora());
        sesion.cerrar(ahora().plusMinutes(30));

        ErrorDeNegocioException error = assertThrows(ErrorDeNegocioException.class,
                () -> sesion.cerrar(ahora().plusMinutes(60)));

        assertEquals("La sesión ya está cerrada.", error.getMessage());
    }

    @Test
    void cerrarUnaSesionAntesDeSuInicioFalla() {
        Sesion sesion = new Sesion(usuario("eb"), ahora());

        ErrorDeNegocioException error = assertThrows(ErrorDeNegocioException.class,
                () -> sesion.cerrar(ahora().minusMinutes(1)));

        assertEquals("El cierre de la sesión no puede ser anterior a su inicio.", error.getMessage());
        assertNull(sesion.getFechaHoraFin());
    }
}
