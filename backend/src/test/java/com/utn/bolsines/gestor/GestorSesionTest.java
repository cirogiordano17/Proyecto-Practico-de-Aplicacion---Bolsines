package com.utn.bolsines.gestor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.utn.bolsines.gestor.excepciones.ErrorDeNegocioException;
import com.utn.bolsines.modelo.ComisionMedica;
import com.utn.bolsines.modelo.Empleado;
import com.utn.bolsines.modelo.Rol;
import com.utn.bolsines.modelo.Sesion;
import com.utn.bolsines.modelo.Usuario;
import com.utn.bolsines.repositorio.EmpleadoRepository;
import com.utn.bolsines.repositorio.SesionRepository;
import com.utn.bolsines.repositorio.UsuarioRepository;
import com.utn.bolsines.servicio.PasswordHasher;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Login, consulta y cierre de sesión (RF-001 a RF-005, RF-007, RF-008, CL-001,
 * CL-002, CL-012, D-7).
 *
 * <p>Sin Spring: los repositorios se simulan con Mockito y el reloj es fijo en
 * la zona del dominio. El {@link PasswordHasher} es el real para verificar el
 * flujo completo de credenciales.</p>
 */
@ExtendWith(MockitoExtension.class)
class GestorSesionTest {

    private static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");

    /** 15/11/2026 07:00 en Buenos Aires. */
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-11-15T10:00:00Z"), ZONA);

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 15, 7, 0);

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private EmpleadoRepository empleadoRepository;

    @Mock
    private SesionRepository sesionRepository;

    private final PasswordHasher passwordHasher = new PasswordHasher();

    private GestorSesion gestor;

    private ComisionMedica cmc;

    private Usuario usuario;

    private Empleado empleado;

    @BeforeEach
    void preparar() {
        gestor = new GestorSesion(usuarioRepository, empleadoRepository, sesionRepository, passwordHasher, RELOJ);
        cmc = new ComisionMedica("CMC", "Comisión Médica Central", "Calle 1", "1234", "cmc@ejemplo.gob.ar");
        usuario = new Usuario("eb", passwordHasher.hash("CMC"));
        empleado = new Empleado("Ana", "Pérez", "eb@ejemplo.gob.ar",
                new Rol(Rol.EB, "Encargado de Bolsines"), usuario, cmc);
    }

    @Test
    void iniciaSesionConCredencialesValidasYFechaDelReloj() {
        when(usuarioRepository.findByNombre("eb")).thenReturn(Optional.of(usuario));
        when(empleadoRepository.findByUsuarioNombre("eb")).thenReturn(Optional.of(empleado));

        GestorSesion.SesionAutenticada resultado = gestor.iniciarSesion("eb", "CMC");

        assertNotNull(resultado.sesionId());
        assertEquals(36, resultado.sesionId().length(), "el identificador es un UUID");
        assertEquals("eb", resultado.usuario());
        assertEquals(Rol.EB, resultado.rol());
        assertEquals("CMC", resultado.comisionMedica().codigo());
        assertEquals("Comisión Médica Central", resultado.comisionMedica().nombre());

        ArgumentCaptor<Sesion> guardada = ArgumentCaptor.forClass(Sesion.class);
        verify(sesionRepository).save(guardada.capture());
        assertEquals(resultado.sesionId(), guardada.getValue().getId());
        assertEquals(usuario, guardada.getValue().getUsuario());
        assertEquals(AHORA, guardada.getValue().getFechaHoraInicio(), "la fecha la decide el Clock");
        assertNull(guardada.getValue().getFechaHoraFin(), "la sesión nace activa");
    }

    @Test
    void rechazaLaContrasenaIncorrectaConMensajeGenerico() {
        when(usuarioRepository.findByNombre("eb")).thenReturn(Optional.of(usuario));

        ErrorDeNegocioException error = assertThrows(ErrorDeNegocioException.class,
                () -> gestor.iniciarSesion("eb", "CMJ1"));

        assertEquals(ErrorDeNegocioException.CREDENCIALES_INVALIDAS, error.getCodigo());
        assertEquals("El usuario o la contraseña no son correctos.", error.getMensaje());
        verify(sesionRepository, never()).save(any(Sesion.class));
    }

    @Test
    void rechazaElUsuarioInexistenteConElMismoMensaje() {
        when(usuarioRepository.findByNombre("nadie")).thenReturn(Optional.empty());

        ErrorDeNegocioException error = assertThrows(ErrorDeNegocioException.class,
                () -> gestor.iniciarSesion("nadie", "CMC"));

        assertEquals(ErrorDeNegocioException.CREDENCIALES_INVALIDAS, error.getCodigo());
        assertEquals("El usuario o la contraseña no son correctos.", error.getMensaje(),
                "no debe revelar cuál de los dos datos falló (RF-002)");
        verify(sesionRepository, never()).save(any(Sesion.class));
    }

    @Test
    void rechazaCredencialesVaciasSinConsultarLaBase() {
        assertThrows(ErrorDeNegocioException.class, () -> gestor.iniciarSesion(" ", "CMC"));
        assertThrows(ErrorDeNegocioException.class, () -> gestor.iniciarSesion("eb", ""));

        verify(usuarioRepository, never()).findByNombre(any());
        verify(sesionRepository, never()).save(any(Sesion.class));
    }

    @Test
    void elLoginSinComisionAsignadaDevuelveLaCMNula() {
        Empleado sinCM = new Empleado("Ana", "Pérez", "eb@ejemplo.gob.ar",
                new Rol(Rol.EB, "Encargado de Bolsines"), usuario, null);
        when(usuarioRepository.findByNombre("eb")).thenReturn(Optional.of(usuario));
        when(empleadoRepository.findByUsuarioNombre("eb")).thenReturn(Optional.of(sinCM));

        GestorSesion.SesionAutenticada resultado = gestor.iniciarSesion("eb", "CMC");

        assertNull(resultado.comisionMedica(), "sin CM la trata el seguimiento, no el login");
    }

    @Test
    void obtenerSesionActualDevuelveLaSesionActiva() {
        Sesion sesion = new Sesion(usuario, AHORA);
        when(sesionRepository.findByIdAndFechaHoraFinIsNull(sesion.getId())).thenReturn(Optional.of(sesion));
        when(empleadoRepository.findByUsuarioNombre("eb")).thenReturn(Optional.of(empleado));

        GestorSesion.SesionAutenticada resultado = gestor.obtenerSesionActual(sesion.getId());

        assertEquals(sesion.getId(), resultado.sesionId());
        assertEquals("eb", resultado.usuario());
        assertEquals("CMC", resultado.comisionMedica().codigo());
    }

    @Test
    void obtenerSesionActualRechazaSesionInexistenteOCerrada() {
        when(sesionRepository.findByIdAndFechaHoraFinIsNull("no-existe")).thenReturn(Optional.empty());

        ErrorDeNegocioException error = assertThrows(ErrorDeNegocioException.class,
                () -> gestor.obtenerSesionActual("no-existe"));

        assertEquals(ErrorDeNegocioException.SESION_INVALIDA, error.getCodigo());
        assertEquals("La sesión no es válida. Inicie sesión nuevamente.", error.getMensaje());
    }

    @Test
    void obtenerSesionActualRechazaUnIdentificadorVacio() {
        ErrorDeNegocioException error = assertThrows(ErrorDeNegocioException.class,
                () -> gestor.obtenerSesionActual("  "));

        assertEquals(ErrorDeNegocioException.SESION_INVALIDA, error.getCodigo());
    }

    @Test
    void cerrarSesionRegistraLaFechaHoraDeFinDelReloj() {
        Sesion sesion = new Sesion(usuario, LocalDateTime.of(2026, 11, 15, 6, 0));
        when(sesionRepository.findByIdAndFechaHoraFinIsNull(sesion.getId())).thenReturn(Optional.of(sesion));

        gestor.cerrarSesion(sesion.getId());

        assertEquals(AHORA, sesion.getFechaHoraFin());
        verify(sesionRepository).save(sesion);
    }

    @Test
    void cerrarSesionInexistenteEsSesionInvalida() {
        when(sesionRepository.findByIdAndFechaHoraFinIsNull("no-existe")).thenReturn(Optional.empty());

        ErrorDeNegocioException error = assertThrows(ErrorDeNegocioException.class,
                () -> gestor.cerrarSesion("no-existe"));

        assertEquals(ErrorDeNegocioException.SESION_INVALIDA, error.getCodigo());
        verify(sesionRepository, never()).save(any(Sesion.class));
    }

    @Test
    void elResultadoNuncaContieneLaContrasena() {
        String clave = "clave-eb-2026";
        Usuario usuarioConClave = new Usuario("eb", passwordHasher.hash(clave));
        Empleado empleadoConClave = new Empleado("Ana", "Pérez", "eb@ejemplo.gob.ar",
                new Rol(Rol.EB, "Encargado de Bolsines"), usuarioConClave, cmc);
        when(usuarioRepository.findByNombre("eb")).thenReturn(Optional.of(usuarioConClave));
        when(empleadoRepository.findByUsuarioNombre("eb")).thenReturn(Optional.of(empleadoConClave));

        GestorSesion.SesionAutenticada resultado = gestor.iniciarSesion("eb", clave);

        assertFalse(resultado.toString().contains(clave));
        assertFalse(resultado.toString().contains(usuarioConClave.getPassword()));
        assertTrue(resultado.toString().contains("eb"));
    }
}
