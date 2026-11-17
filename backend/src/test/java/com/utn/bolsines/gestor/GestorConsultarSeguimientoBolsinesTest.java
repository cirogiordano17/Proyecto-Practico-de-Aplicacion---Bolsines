package com.utn.bolsines.gestor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.utn.bolsines.gestor.excepciones.ErrorDeNegocioException;
import com.utn.bolsines.modelo.Bolsin;
import com.utn.bolsines.modelo.CambioEstadoBolsin;
import com.utn.bolsines.modelo.ComisionMedica;
import com.utn.bolsines.modelo.DetalleRemito;
import com.utn.bolsines.modelo.Documentacion;
import com.utn.bolsines.modelo.Empleado;
import com.utn.bolsines.modelo.Estado;
import com.utn.bolsines.modelo.Remito;
import com.utn.bolsines.modelo.Rol;
import com.utn.bolsines.modelo.TipoDocumento;
import com.utn.bolsines.modelo.Usuario;
import com.utn.bolsines.repositorio.BolsinRepository;
import com.utn.bolsines.repositorio.EmpleadoRepository;
import com.utn.bolsines.repositorio.EstadoRepository;
import com.utn.bolsines.repositorio.RemitoRepository;
import com.utn.bolsines.servicio.InterfazCUNotificarUbicacionBolsin;
import com.utn.bolsines.servicio.InterfazCUNotificarUbicacionBolsin.DatosNotificacion;
import com.utn.bolsines.servicio.InterfazCUNotificarUbicacionBolsin.DocumentoResumen;
import com.utn.bolsines.config.GpsProperties;
import com.utn.bolsines.patrones.AdaptadorGeoPulseMTR900;
import com.utn.bolsines.patrones.AdaptadorNavTrackQX7A;
import com.utn.bolsines.patrones.AdaptadorXTR4500L;
import com.utn.bolsines.patrones.IAdaptadorGPS;
import com.utn.bolsines.servicio.ClienteApiGps;
import com.utn.bolsines.servicio.InterfazGPS;
import com.utn.bolsines.servicio.InterfazGoogleMaps;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Recorrido, filtros, ubicaciones y notificación del CU 36 (RF-006 a RF-042,
 * CL-001, CL-004, CL-006, CL-010; D-14, D-17).
 *
 * <p>Sin Spring: los repositorios y las tres fronteras se simulan con Mockito y
 * el reloj es fijo en la zona del dominio. Los bolsines se construyen con la
 * máquina de estados real, para que {@code esEnviado()} resuelva la cadena de
 * cambios de estado como en producción (D-17).</p>
 */
@ExtendWith(MockitoExtension.class)
class GestorConsultarSeguimientoBolsinesTest {

    private static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");

    /** 15/11/2026 10:05 en Buenos Aires. */
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-11-15T13:05:00Z"), ZONA);

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 15, 10, 5);

    private static final LocalDate FECHA = LocalDate.of(2026, 11, 15);

    private static final String SESION = "sesion-1";

    @Mock
    private GestorSesion gestorSesion;

    @Mock
    private EmpleadoRepository empleadoRepository;

    @Mock
    private BolsinRepository bolsinRepository;

    @Mock
    private RemitoRepository remitoRepository;

    @Mock
    private ClienteApiGps clienteApiGps;

    /** Adaptador simulado que devuelve el gestor de prueba (P-16). */
    private AdaptadorGpsSimulado gps;

    private int adaptadoresCreados;

    private GpsProperties gpsProperties;

    @Mock
    private InterfazCUNotificarUbicacionBolsin notificador;

    @Mock
    private InterfazGoogleMaps mapas;

    private GestorConsultarSeguimientoBolsines gestor;

    private ComisionMedica cmc;

    private ComisionMedica cmj1;

    private ComisionMedica cmj2;

    private ComisionMedica cmj3;

    private Empleado ebCMC;

    private Empleado edCMC;

    private Empleado gcmCMJ1;

    @BeforeEach
    void preparar() {
        gps = new AdaptadorGpsSimulado();
        adaptadoresCreados = 0;
        gpsProperties = propiedadesGps("XTR_4500L", "clave-xtr");
        gestor = new GestorConsultarSeguimientoBolsines(gestorSesion, empleadoRepository, bolsinRepository,
                remitoRepository, notificador, mapas, RELOJ, gpsProperties, clienteApiGps) {
            @Override
            protected IAdaptadorGPS crearAdaptadorGPS() {
                adaptadoresCreados++;
                return gps;
            }
        };
        cmc = comision("CMC", "Comisión Médica Central");
        cmj1 = comision("CMJ1", "Comisión Médica Jurisdiccional 1");
        cmj2 = comision("CMJ2", "Comisión Médica Jurisdiccional 2");
        cmj3 = comision("CMJ3", "Comisión Médica Jurisdiccional 3");
        ebCMC = empleado("eb", "Ana", "Pérez", Rol.EB, cmc);
        edCMC = empleado("ed.cmc", "Eduardo", "Díaz", "ED", cmc);
        gcmCMJ1 = empleado("gcm.cmj1", "Gerardo", "Gómez", Rol.GCM, cmj1, "gcm.cmj1@cmj1.gob.ar");
    }

    // ------------------------------------------------------------------
    // Sesión y permisos
    // ------------------------------------------------------------------

    @Test
    void unRolDistintoDeEBNoTienePermiso() {
        sesionDe(edCMC);

        ErrorDeNegocioException error = assertThrows(ErrorDeNegocioException.class,
                () -> gestor.consultarBolsines(SESION, null, null));

        assertEquals(ErrorDeNegocioException.SIN_PERMISO, error.getCodigo());
        verifyNoInteractions(bolsinRepository);
        assertEquals(0, adaptadoresCreados);
    }

    @Test
    void elEBSinComisionAsignadaNoPuedeConsultar() {
        Empleado sinCM = empleado("eb.sin.cm", "Sin", "CM", Rol.EB, null);
        sesionDe(sinCM);

        ErrorDeNegocioException error = assertThrows(ErrorDeNegocioException.class,
                () -> gestor.consultarBolsines(SESION, null, null));

        assertEquals(ErrorDeNegocioException.SIN_ASIGNACION_CM, error.getCodigo());
    }

    @Test
    void unaSesionInvalidaSeInformaComoTal() {
        when(gestorSesion.obtenerSesionActual(SESION)).thenThrow(
                new ErrorDeNegocioException(ErrorDeNegocioException.SESION_INVALIDA,
                        "La sesión no es válida. Inicie sesión nuevamente."));

        ErrorDeNegocioException error = assertThrows(ErrorDeNegocioException.class,
                () -> gestor.consultarBolsines(SESION, null, null));

        assertEquals(ErrorDeNegocioException.SESION_INVALIDA, error.getCodigo());
        verifyNoInteractions(bolsinRepository);
    }

    // ------------------------------------------------------------------
    // Recorrido directo y filtros
    // ------------------------------------------------------------------

    @Test
    void consultaSoloLosBolsinesDeSuCMYEnTransito() {
        sesionDe(ebCMC);
        List<Bolsin> semilla = semillaConBolsinesAjenos();
        when(bolsinRepository.findByOrigenCodigo("CMC")).thenReturn(semilla);

        GestorConsultarSeguimientoBolsines.ResultadoConsulta resultado =
                gestor.consultarBolsines(SESION, null, null);

        assertEquals("CMC", resultado.cm().codigo());
        assertEquals(4, resultado.total(), "el 1005 es de otra CM y el 1006 no está en tránsito");
        assertEquals(4, resultado.mostrados());
        assertEquals(List.of(1001, 1002, 1003, 1004),
                resultado.bolsines().stream().map(GestorConsultarSeguimientoBolsines.BolsinResumen::numeroBolsin).toList());
        assertEquals(List.of("CMJ1", "CMJ2"),
                resultado.comisionesDestino().stream().map(GestorConsultarSeguimientoBolsines.ComisionResumen::codigo).toList());
        assertNull(resultado.mensaje());
        assertEquals("Enviado", resultado.bolsines().get(0).estado());
        assertNotNull(resultado.bolsines().get(0).fechaHoraUltimoCambio());
        assertNull(resultado.filtros().precinto());
        assertNull(resultado.filtros().cmDestino());
    }

    @Test
    void elFiltroPorPrecintoSeNormalizaDuranteElRecorrido() {
        sesionDe(ebCMC);
        List<Bolsin> semilla = semillaConBolsinesAjenos();
        when(bolsinRepository.findByOrigenCodigo("CMC")).thenReturn(semilla);

        GestorConsultarSeguimientoBolsines.ResultadoConsulta resultado =
                gestor.consultarBolsines(SESION, "  0500101 ", null);

        assertEquals(4, resultado.total());
        assertEquals(1, resultado.mostrados());
        assertEquals(1001, resultado.bolsines().get(0).numeroBolsin());
        assertEquals("500101", resultado.filtros().precinto());
    }

    @Test
    void elFiltroPorCMDestinoYElCombinadoAplicanYLogico() {
        sesionDe(ebCMC);
        List<Bolsin> semilla = semillaConBolsinesAjenos();
        when(bolsinRepository.findByOrigenCodigo("CMC")).thenReturn(semilla);

        GestorConsultarSeguimientoBolsines.ResultadoConsulta porCM =
                gestor.consultarBolsines(SESION, null, "CMJ1");
        GestorConsultarSeguimientoBolsines.ResultadoConsulta combinado =
                gestor.consultarBolsines(SESION, "500103", "CMJ1");
        GestorConsultarSeguimientoBolsines.ResultadoConsulta sinCoincidencia =
                gestor.consultarBolsines(SESION, "500103", "CMJ2");

        assertEquals(List.of(1001, 1003),
                porCM.bolsines().stream().map(GestorConsultarSeguimientoBolsines.BolsinResumen::numeroBolsin).toList());
        assertEquals(1, combinado.mostrados());
        assertEquals(1003, combinado.bolsines().get(0).numeroBolsin());
        assertEquals(0, sinCoincidencia.mostrados());
        assertEquals("No hay bolsines con el precinto indicado.", sinCoincidencia.mensaje());
    }

    @Test
    void sinBolsinesEnTransitoInformaA1() {
        sesionDe(ebCMC);
        Bolsin cerrado = bolsinCerrado(1006, "500106", cmc, cmj1);
        when(bolsinRepository.findByOrigenCodigo("CMC")).thenReturn(List.of(cerrado));

        GestorConsultarSeguimientoBolsines.ResultadoConsulta resultado =
                gestor.consultarBolsines(SESION, null, null);

        assertEquals(0, resultado.total());
        assertEquals(0, resultado.mostrados());
        assertTrue(resultado.bolsines().isEmpty());
        assertEquals("No hay bolsines en tránsito para su comisión médica.", resultado.mensaje());
        assertTrue(resultado.comisionesDestino().isEmpty());
    }

    @Test
    void unPrecintoNoNumericoEsInvalidoYNoPierdeLosBolsinesCargados() {
        sesionDe(ebCMC);
        List<Bolsin> semilla = semillaConBolsinesAjenos();
        when(bolsinRepository.findByOrigenCodigo("CMC")).thenReturn(semilla);

        ErrorDeNegocioException error = assertThrows(ErrorDeNegocioException.class,
                () -> gestor.consultarBolsines(SESION, "50A101", null));

        assertEquals(ErrorDeNegocioException.PRECINTO_INVALIDO, error.getCodigo());
    }

    @Test
    void obtenerComisionesDestinoDevuelveLasCMEnTransitoOrdenadas() {
        sesionDe(ebCMC);
        List<Bolsin> semilla = semillaConBolsinesAjenos();
        when(bolsinRepository.findByOrigenCodigo("CMC")).thenReturn(semilla);

        List<GestorConsultarSeguimientoBolsines.ComisionResumen> comisiones =
                gestor.obtenerComisionesDestino(SESION);

        assertEquals(2, comisiones.size());
        assertEquals("CMJ1", comisiones.get(0).codigo());
        assertEquals("CMJ2", comisiones.get(1).codigo());
    }

    // ------------------------------------------------------------------
    // Ubicaciones (A3)
    // ------------------------------------------------------------------

    @Test
    void a3ParcialMantieneLasUbicacionesObtenidasYElMapa() {
        sesionDe(ebCMC);
        Bolsin bolsin1001 = bolsinEnviado(1001, "500101", cmc, cmj1);
        Bolsin bolsin1004 = bolsinEnviado(1004, "500104", cmc, cmj2);
        cuandoBuscaBolsines(bolsin1001, bolsin1004);
        gps.ubica(1001, -34.6037, -58.3816, AHORA.minusMinutes(5));
        InterfazGoogleMaps.Mapa mapa = new InterfazGoogleMaps.Mapa(
                new InterfazGoogleMaps.Centro(-34.6037, -58.3816), 14,
                List.of(new InterfazGoogleMaps.Marcador(1001, -34.6037, -58.3816)));
        when(mapas.obtenerMapa(anyList())).thenReturn(mapa);

        GestorConsultarSeguimientoBolsines.ResultadoUbicaciones resultado =
                gestor.obtenerUbicaciones(SESION, List.of(1001, 1004));

        assertEquals(1, resultado.ubicaciones().size());
        assertEquals(1, resultado.sinUbicacion().size());
        assertEquals(InterfazGPS.Motivo.SIN_DATOS, resultado.sinUbicacion().get(0).motivo(), "P-19");
        assertEquals(mapa, resultado.mapa());
        assertEquals("No se pudo obtener la ubicación de 1 bolsín.", resultado.mensaje());
    }

    @Test
    void a3TotalDejaElMapaNuloYMensajeDeReintento() {
        sesionDe(ebCMC);
        Bolsin bolsin1001 = bolsinEnviado(1001, "500101", cmc, cmj1);
        cuandoBuscaBolsines(bolsin1001);
        when(mapas.obtenerMapa(List.of())).thenReturn(null);

        GestorConsultarSeguimientoBolsines.ResultadoUbicaciones resultado =
                gestor.obtenerUbicaciones(SESION, List.of(1001));

        assertTrue(resultado.ubicaciones().isEmpty());
        assertEquals(1, resultado.sinUbicacion().size());
        assertNull(resultado.mapa());
        assertEquals("No se pudo obtener ninguna ubicación. Reintente.", resultado.mensaje());
    }

    @Test
    void elReintentoConsultaSoloLosBolsinesFallidos() {
        sesionDe(ebCMC);
        Bolsin bolsin1001 = bolsinEnviado(1001, "500101", cmc, cmj1);
        Bolsin bolsin1004 = bolsinEnviado(1004, "500104", cmc, cmj2);
        cuandoBuscaBolsines(bolsin1001, bolsin1004);
        gps.ubica(1001, -34.6037, -58.3816, AHORA);
        gps.ubicaRecienEnLaSegundaConsulta(1004, -34.61, -58.39, AHORA);
        when(mapas.obtenerMapa(anyList())).thenReturn(null);

        gestor.obtenerUbicaciones(SESION, List.of(1001, 1004));
        GestorConsultarSeguimientoBolsines.ResultadoUbicaciones reintento =
                gestor.obtenerUbicaciones(SESION, List.of(1004));

        assertEquals(1, gps.vecesConsultado(1001));
        assertEquals(2, gps.vecesConsultado(1004));
        assertEquals(List.of(List.of(1001, 1004), List.of(1004)), gps.llamadas(),
                "una sola llamada por consulta y el reintento solo con los fallidos");
        assertEquals(2, adaptadoresCreados, "el reintento usa un adaptador nuevo (RF-014c)");
        assertEquals(1, reintento.ubicaciones().size());
        assertTrue(reintento.sinUbicacion().isEmpty());
        assertNull(reintento.mensaje());
    }

    @Test
    void laListaVaciaEsUnaSolicitudInvalida() {
        sesionDe(ebCMC);

        ErrorDeNegocioException error = assertThrows(ErrorDeNegocioException.class,
                () -> gestor.obtenerUbicaciones(SESION, List.of()));

        assertEquals(ErrorDeNegocioException.SOLICITUD_INVALIDA, error.getCodigo());
        assertEquals(0, adaptadoresCreados);
    }

    @Test
    void noSePuedeConsultarLaUbicacionDeUnBolsinDeOtraCM() {
        sesionDe(ebCMC);
        Bolsin bolsinAjeno = bolsinEnviado(1005, "500105", cmj1, cmj3);
        when(bolsinRepository.findByNumeroBolsin(1005)).thenReturn(Optional.of(bolsinAjeno));

        ErrorDeNegocioException error = assertThrows(ErrorDeNegocioException.class,
                () -> gestor.obtenerUbicaciones(SESION, List.of(1005)));

        assertEquals(ErrorDeNegocioException.SIN_PERMISO, error.getCodigo());
        assertEquals(0, adaptadoresCreados);
    }

    @Test
    void noSePuedeConsultarLaUbicacionDeUnBolsinQueYaNoEstaEnTransito() {
        sesionDe(ebCMC);
        Bolsin cerrado = bolsinCerrado(1006, "500106", cmc, cmj1);
        when(bolsinRepository.findByNumeroBolsin(1006)).thenReturn(Optional.of(cerrado));

        ErrorDeNegocioException error = assertThrows(ErrorDeNegocioException.class,
                () -> gestor.obtenerUbicaciones(SESION, List.of(1006)));

        assertEquals(ErrorDeNegocioException.SIN_PERMISO, error.getCodigo());
    }

    // ------------------------------------------------------------------
    // Notificación al GCM
    // ------------------------------------------------------------------

    @Test
    void notificaLaUbicacionAlGCMConLaDocumentacionDelBolsín() {
        sesionDe(ebCMC);
        Bolsin bolsin = bolsinConDocumentacion(1001, "500101", cmc, cmj1);
        when(bolsinRepository.findByNumeroBolsin(1001)).thenReturn(Optional.of(bolsin));
        when(empleadoRepository.findFirstByAsignadoACodigoAndRolNombre("CMJ1", Rol.GCM))
                .thenReturn(Optional.of(gcmCMJ1));
        gps.ubica(1001, -34.6037, -58.3816, AHORA.minusMinutes(5));

        GestorConsultarSeguimientoBolsines.ResultadoNotificacion resultado = gestor.notificar(SESION, 1001);

        assertEquals("gcm.cmj1@cmj1.gob.ar", resultado.destinatario());
        assertEquals(1001, resultado.numeroBolsin());
        assertEquals(AHORA, resultado.fechaHora(), "la fecha/hora la decide el reloj del servidor");
        assertEquals("Se informó la ubicación del bolsín 1001 al GCM de CMJ1.", resultado.mensaje());

        ArgumentCaptor<DatosNotificacion> captor = ArgumentCaptor.forClass(DatosNotificacion.class);
        verify(notificador).enviarCorreo(captor.capture());
        DatosNotificacion datos = captor.getValue();
        assertEquals("gcm.cmj1@cmj1.gob.ar", datos.destinatario());
        assertEquals("500101", datos.numeroPrecinto());
        assertEquals("Comisión Médica Central", datos.nombreCMOrigen());
        assertEquals("Comisión Médica Jurisdiccional 1", datos.nombreCMDestino());
        assertEquals(-34.6037, datos.latitud(), 0.0001);
        assertEquals(-58.3816, datos.longitud(), 0.0001);
        assertEquals(AHORA.minusMinutes(5), datos.fechaHoraActualizacion());
        assertEquals(AHORA, datos.fechaHoraNotificacion());
        assertEquals(List.of(new DocumentoResumen("Expediente", "EXP-0001")), datos.documentacion());
    }

    @Test
    void laNotificacionNoModificaElEstadoNiGuardaNada() {
        sesionDe(ebCMC);
        Bolsin bolsin = bolsinConDocumentacion(1001, "500101", cmc, cmj1);
        int cambiosAntes = bolsin.getCambioEstado().size();
        when(bolsinRepository.findByNumeroBolsin(1001)).thenReturn(Optional.of(bolsin));
        when(empleadoRepository.findFirstByAsignadoACodigoAndRolNombre("CMJ1", Rol.GCM))
                .thenReturn(Optional.of(gcmCMJ1));
        gps.ubica(1001, -34.6037, -58.3816, AHORA);

        gestor.notificar(SESION, 1001);

        assertEquals(cambiosAntes, bolsin.getCambioEstado().size(), "no se agregan cambios de estado");
        CambioEstadoBolsin vigente = bolsin.buscarCambioEstadoActual(bolsin.getCambioEstado());
        assertNotNull(vigente);
        assertNull(vigente.getFechaHoraFin(), "el cambio vigente sigue abierto");
        assertTrue(bolsin.esEnviado(), "el bolsín sigue en tránsito");
        verify(bolsinRepository, never()).save(any(Bolsin.class));
        verify(remitoRepository, never()).save(any(Remito.class));
        verify(empleadoRepository, never()).save(any(Empleado.class));
    }

    @Test
    void reutilizaLaUltimaUbicacionObtenidaEnLaEjecucion() {
        sesionDe(ebCMC);
        Bolsin bolsin = bolsinEnviado(1001, "500101", cmc, cmj1);
        cuandoBuscaBolsines(bolsin);
        gps.ubica(1001, -34.6037, -58.3816, AHORA);
        when(mapas.obtenerMapa(anyList())).thenReturn(null);
        when(bolsinRepository.findByNumeroBolsin(1001)).thenReturn(Optional.of(bolsin));
        when(empleadoRepository.findFirstByAsignadoACodigoAndRolNombre("CMJ1", Rol.GCM))
                .thenReturn(Optional.of(gcmCMJ1));

        gestor.obtenerUbicaciones(SESION, List.of(1001));
        gestor.notificar(SESION, 1001);

        assertEquals(1, gps.vecesConsultado(1001));
        verify(notificador).enviarCorreo(any(DatosNotificacion.class));
    }

    @Test
    void sinGCMNoSeNotifica() {
        sesionDe(ebCMC);
        Bolsin bolsin = bolsinEnviado(1001, "500101", cmc, cmj1);
        when(bolsinRepository.findByNumeroBolsin(1001)).thenReturn(Optional.of(bolsin));
        when(empleadoRepository.findFirstByAsignadoACodigoAndRolNombre("CMJ1", Rol.GCM))
                .thenReturn(Optional.empty());

        ErrorDeNegocioException error = assertThrows(ErrorDeNegocioException.class,
                () -> gestor.notificar(SESION, 1001));

        assertEquals(ErrorDeNegocioException.SIN_GCM, error.getCodigo());
        verifyNoInteractions(notificador);
    }

    @Test
    void unGCMSinCorreoNoSeNotifica() {
        sesionDe(ebCMC);
        Empleado sinCorreo = empleado("gcm.cmj1", "Gerardo", "Gómez", Rol.GCM, cmj1);
        sinCorreo.setEmail("  ");
        Bolsin bolsin = bolsinEnviado(1001, "500101", cmc, cmj1);
        when(bolsinRepository.findByNumeroBolsin(1001)).thenReturn(Optional.of(bolsin));
        when(empleadoRepository.findFirstByAsignadoACodigoAndRolNombre("CMJ1", Rol.GCM))
                .thenReturn(Optional.of(sinCorreo));

        ErrorDeNegocioException error = assertThrows(ErrorDeNegocioException.class,
                () -> gestor.notificar(SESION, 1001));

        assertEquals(ErrorDeNegocioException.SIN_CORREO_GCM, error.getCodigo());
        verifyNoInteractions(notificador);
    }

    @Test
    void unBolsinQueDejoDeEstarEnviadoNoSeNotifica() {
        sesionDe(ebCMC);
        Bolsin cerrado = bolsinCerrado(1006, "500106", cmc, cmj1);
        when(bolsinRepository.findByNumeroBolsin(1006)).thenReturn(Optional.of(cerrado));

        ErrorDeNegocioException error = assertThrows(ErrorDeNegocioException.class,
                () -> gestor.notificar(SESION, 1006));

        assertEquals(ErrorDeNegocioException.BOLSIN_FUERA_DE_TRANSITO, error.getCodigo());
        verifyNoInteractions(notificador);
    }

    @Test
    void unBolsinDeOtraCMNoSeEncuentra() {
        sesionDe(ebCMC);
        Bolsin bolsinAjeno = bolsinEnviado(1005, "500105", cmj1, cmj3);
        when(bolsinRepository.findByNumeroBolsin(1005)).thenReturn(Optional.of(bolsinAjeno));

        ErrorDeNegocioException error = assertThrows(ErrorDeNegocioException.class,
                () -> gestor.notificar(SESION, 1005));

        assertEquals(ErrorDeNegocioException.BOLSIN_NO_ENCONTRADO, error.getCodigo());
    }

    @Test
    void unBolsinInexistenteNoSeEncuentra() {
        sesionDe(ebCMC);
        when(bolsinRepository.findByNumeroBolsin(9999)).thenReturn(Optional.empty());

        ErrorDeNegocioException error = assertThrows(ErrorDeNegocioException.class,
                () -> gestor.notificar(SESION, 9999));

        assertEquals(ErrorDeNegocioException.BOLSIN_NO_ENCONTRADO, error.getCodigo());
    }

    @Test
    void sinUbicacionNoSeNotifica() {
        sesionDe(ebCMC);
        Bolsin bolsin = bolsinEnviado(1001, "500101", cmc, cmj1);
        when(bolsinRepository.findByNumeroBolsin(1001)).thenReturn(Optional.of(bolsin));
        when(empleadoRepository.findFirstByAsignadoACodigoAndRolNombre("CMJ1", Rol.GCM))
                .thenReturn(Optional.of(gcmCMJ1));

        ErrorDeNegocioException error = assertThrows(ErrorDeNegocioException.class,
                () -> gestor.notificar(SESION, 1001));

        assertEquals(ErrorDeNegocioException.SIN_UBICACION, error.getCodigo());
        verifyNoInteractions(notificador);
    }

    @Test
    void unFalloDelCorreoSeInformaComoErrorCorreoSinCambiarLaConsulta() {
        sesionDe(ebCMC);
        Bolsin bolsin = bolsinEnviado(1001, "500101", cmc, cmj1);
        when(bolsinRepository.findByNumeroBolsin(1001)).thenReturn(Optional.of(bolsin));
        when(empleadoRepository.findFirstByAsignadoACodigoAndRolNombre("CMJ1", Rol.GCM))
                .thenReturn(Optional.of(gcmCMJ1));
        gps.ubica(1001, -34.6037, -58.3816, AHORA);
        doThrow(new IllegalStateException("SMTP caído")).when(notificador)
                .enviarCorreo(any(DatosNotificacion.class));

        ErrorDeNegocioException error = assertThrows(ErrorDeNegocioException.class,
                () -> gestor.notificar(SESION, 1001));

        assertEquals(ErrorDeNegocioException.ERROR_CORREO, error.getCodigo());
        assertTrue(bolsin.esEnviado(), "el bolsín conserva su estado para reintentar");
        verify(bolsinRepository, never()).save(any(Bolsin.class));
    }

    @Test
    void finCuDejaLaEjecucionSinEstadoDeTrabajo() {
        sesionDe(ebCMC);
        Bolsin bolsin = bolsinEnviado(1001, "500101", cmc, cmj1);
        when(bolsinRepository.findByNumeroBolsin(1001)).thenReturn(Optional.of(bolsin));
        when(empleadoRepository.findFirstByAsignadoACodigoAndRolNombre("CMJ1", Rol.GCM))
                .thenReturn(Optional.of(gcmCMJ1));
        gps.ubica(1001, -34.6037, -58.3816, AHORA);

        gestor.notificar(SESION, 1001);

        assertEquals("La notificación se completó correctamente.", gestor.informarEjecucionExitosa());
        ErrorDeNegocioException error = assertThrows(ErrorDeNegocioException.class,
                () -> gestor.notificarGCMDestino());
        assertEquals(ErrorDeNegocioException.BOLSIN_NO_ENCONTRADO, error.getCodigo(),
                "finCU vacía el bolsín seleccionado y la ejecución queda cerrada");
    }

    // ------------------------------------------------------------------
    // Adapter del GPS (revisión 2: RF-014, RF-014c, RF-016b, D-18, D-22)
    // ------------------------------------------------------------------

    @Test
    void enviaTodosLosBolsinesAlAdaptadorEnUnaSolaLlamada() {
        sesionDe(ebCMC);
        cuandoBuscaBolsines(bolsinEnviado(1001, "500101", cmc, cmj1), bolsinEnviado(1002, "500102", cmc, cmj2),
                bolsinEnviado(1003, "500103", cmc, cmj1));
        gps.ubica(1001, -31.4201, -64.1888, AHORA);
        gps.ubica(1003, -32.8895, -68.8458, AHORA);
        when(mapas.obtenerMapa(anyList())).thenReturn(null);

        GestorConsultarSeguimientoBolsines.ResultadoUbicaciones resultado =
                gestor.obtenerUbicaciones(SESION, List.of(1001, 1002, 1003));

        assertEquals(1, adaptadoresCreados);
        assertEquals(List.of(List.of(1001, 1002, 1003)), gps.llamadas());
        assertEquals(List.of(1001, 1003),
                resultado.ubicaciones().stream().map(InterfazGPS.Ubicacion::numeroBolsin).toList());
        assertEquals(List.of(1002),
                resultado.sinUbicacion().stream().map(GestorConsultarSeguimientoBolsines.SinUbicacionResumen::numeroBolsin).toList(),
                "los sin ubicación salen de la diferencia entre lo enviado y las filas devueltas");
    }

    @Test
    void descartaFilasDeBolsinesNoPedidosOMalFormadas() {
        sesionDe(ebCMC);
        cuandoBuscaBolsines(bolsinEnviado(1001, "500101", cmc, cmj1), bolsinEnviado(1002, "500102", cmc, cmj2));
        gps.responde(1001, "9999", "-31.4", "-64.1", "2026-03-07T12:30");
        gps.responde(1002, "1002", "norte", "-64.1", "2026-03-07T12:30");
        when(mapas.obtenerMapa(List.of())).thenReturn(null);

        GestorConsultarSeguimientoBolsines.ResultadoUbicaciones resultado =
                gestor.obtenerUbicaciones(SESION, List.of(1001, 1002));

        assertTrue(resultado.ubicaciones().isEmpty());
        assertEquals(2, resultado.sinUbicacion().size());
    }

    @Test
    void unModeloDeGpsInvalidoInformaElErrorDeConfiguracionSinConsultar() {
        gpsProperties.setModelo("TOMTOM");
        sesionDe(ebCMC);
        cuandoBuscaBolsines(bolsinEnviado(1001, "500101", cmc, cmj1));

        GestorConsultarSeguimientoBolsines.ResultadoUbicaciones resultado =
                gestor.obtenerUbicaciones(SESION, List.of(1001));

        assertEquals(0, adaptadoresCreados);
        assertTrue(resultado.ubicaciones().isEmpty());
        assertEquals(1, resultado.sinUbicacion().size());
        assertNull(resultado.mapa());
        assertEquals("La ubicación no está disponible por un error de configuración del GPS.", resultado.mensaje());
    }

    @Test
    void faltaLaClaveDelModeloConfiguradoInformaElErrorDeConfiguracion() {
        gpsProperties.setModelo("GEOPULSE_MTR_900");
        sesionDe(ebCMC);
        cuandoBuscaBolsines(bolsinEnviado(1001, "500101", cmc, cmj1));

        GestorConsultarSeguimientoBolsines.ResultadoUbicaciones resultado =
                gestor.obtenerUbicaciones(SESION, List.of(1001));

        assertEquals(0, adaptadoresCreados);
        assertEquals("La ubicación no está disponible por un error de configuración del GPS.", resultado.mensaje());
    }

    @Test
    void cadaModeloConfiguradoCreaSuAdaptador() {
        assertInstanceOf(AdaptadorXTR4500L.class, gestorReal("XTR_4500L").crearAdaptadorGPS());
        assertInstanceOf(AdaptadorNavTrackQX7A.class, gestorReal("NAVTRACK_QX_7A").crearAdaptadorGPS());
        assertInstanceOf(AdaptadorGeoPulseMTR900.class, gestorReal("GEOPULSE_MTR_900").crearAdaptadorGPS());
    }

    @Test
    void cadaConsultaCreaUnAdaptadorNuevo() {
        GestorConsultarSeguimientoBolsines real = gestorReal("XTR_4500L");

        assertNotSame(real.crearAdaptadorGPS(), real.crearAdaptadorGPS());
    }

    private GestorConsultarSeguimientoBolsines gestorReal(String modelo) {
        GpsProperties propiedades = propiedadesGps(modelo, "clave");
        return new GestorConsultarSeguimientoBolsines(gestorSesion, empleadoRepository, bolsinRepository,
                remitoRepository, notificador, mapas, RELOJ, propiedades, clienteApiGps);
    }

    private static GpsProperties propiedadesGps(String modelo, String clave) {
        GpsProperties propiedades = new GpsProperties();
        propiedades.setModelo(modelo);
        propiedades.getXtr().setApiKey(clave);
        propiedades.getNavtrack().setApiKey(clave);
        if (!"clave-xtr".equals(clave)) {
            propiedades.getGeopulse().setApiKey(clave);
        }
        return propiedades;
    }

    // ------------------------------------------------------------------
    // Apoyo
    // ------------------------------------------------------------------

    private void sesionDe(Empleado empleado) {
        when(gestorSesion.obtenerSesionActual(SESION)).thenReturn(new GestorSesion.SesionAutenticada(
                SESION, empleado.getUsuario().getNombre(),
                empleado.getRol() == null ? null : empleado.getRol().getNombre(), null));
        when(empleadoRepository.findByUsuarioNombre(empleado.getUsuario().getNombre()))
                .thenReturn(Optional.of(empleado));
    }

    private void cuandoBuscaBolsines(Bolsin... bolsines) {
        for (Bolsin bolsin : bolsines) {
            when(bolsinRepository.findByNumeroBolsin(bolsin.getNumeroBolsin())).thenReturn(Optional.of(bolsin));
        }
    }

    private List<Bolsin> semillaConBolsinesAjenos() {
        List<Bolsin> bolsines = new ArrayList<>();
        bolsines.add(bolsinEnviado(1001, "500101", cmc, cmj1));
        bolsines.add(bolsinEnviado(1002, "500102", cmc, cmj2));
        bolsines.add(bolsinEnviado(1003, "500103", cmc, cmj1));
        bolsines.add(bolsinEnviado(1004, "500104", cmc, cmj2));
        bolsines.add(bolsinEnviado(1005, "500105", cmj1, cmj3));
        bolsines.add(bolsinCerrado(1006, "500106", cmc, cmj1));
        return bolsines;
    }

    private Bolsin bolsinEnviado(int numero, String precinto, ComisionMedica origen, ComisionMedica destino) {
        Bolsin bolsin = new Bolsin(numero, FECHA, new BigDecimal("1.500"), origen, destino, catalogo(),
                ebCMC, AHORA.minusDays(1));
        bolsin.cerrar(precinto, estadoBolsín(Estado.BOLSON_CERRADO), ebCMC, AHORA.minusHours(2));
        bolsin.enviar(estadoBolsín(Estado.BOLSON_ENVIADO), ebCMC, AHORA.minusHours(1));
        return bolsin;
    }

    private Bolsin bolsinCerrado(int numero, String precinto, ComisionMedica origen, ComisionMedica destino) {
        Bolsin bolsin = new Bolsin(numero, FECHA, new BigDecimal("1.500"), origen, destino, catalogo(),
                ebCMC, AHORA.minusDays(1));
        bolsin.cerrar(precinto, estadoBolsín(Estado.BOLSON_CERRADO), ebCMC, AHORA.minusHours(2));
        return bolsin;
    }

    private Bolsin bolsinConDocumentacion(int numero, String precinto, ComisionMedica origen,
                                          ComisionMedica destino) {
        Bolsin bolsin = bolsinEnviado(numero, precinto, origen, destino);
        Remito remito = new Remito("R-7001", FECHA, catalogo());
        remito.agregarABolsin(bolsin, estadoRemito(Estado.REMITO_EN_BOLSON_SALIENTE));
        Documentacion documentacion = new Documentacion("EXP-0001",
                new TipoDocumento("EXP", "Expediente"), origen);
        remito.getDetalles().add(new DetalleRemito(remito, documentacion));
        lenient().when(remitoRepository.findByBolsinNumeroBolsin(numero)).thenReturn(bolsin.getRemitos());
        return bolsin;
    }

    private static EstadoRepository catalogo() {
        return mock(EstadoRepository.class, invocacion -> {
            if ("findByNombreAndAmbito".equals(invocacion.getMethod().getName())) {
                String nombre = invocacion.getArgument(0);
                String ambito = invocacion.getArgument(1);
                return Optional.of(new Estado(nombre, ambito, nombre));
            }
            return Answers.RETURNS_DEFAULTS.answer(invocacion);
        });
    }

    private static Estado estadoBolsín(String nombre) {
        return new Estado(nombre, Estado.AMBITO_BOLSIN, nombre);
    }

    private static Estado estadoRemito(String nombre) {
        return new Estado(nombre, Estado.AMBITO_REMITO, nombre);
    }

    private static ComisionMedica comision(String codigo, String nombre) {
        return new ComisionMedica(codigo, nombre, "Calle 1", "1234", codigo.toLowerCase() + "@ejemplo.gob.ar");
    }

    private static Empleado empleado(String usuario, String nombre, String apellido, String rol, ComisionMedica cm) {
        return new Empleado(nombre, apellido, usuario + "@ejemplo.gob.ar", new Rol(rol, rol),
                new Usuario(usuario, "hash"), cm);
    }

    private static Empleado empleado(String usuario, String nombre, String apellido, String rol,
                                     ComisionMedica cm, String email) {
        return new Empleado(nombre, apellido, email, new Rol(rol, rol), new Usuario(usuario, "hash"), cm);
    }
}
