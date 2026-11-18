package com.utn.bolsines.api;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.utn.bolsines.modelo.Bolsin;
import com.utn.bolsines.modelo.CambioEstadoBolsin;
import com.utn.bolsines.repositorio.BolsinRepository;
import com.utn.bolsines.repositorio.CambioEstadoBolsinRepository;
import com.utn.bolsines.servicio.ClienteApiGps;
import com.utn.bolsines.servicio.ClienteApiGps.ConsultaGpsFallidaException;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Contrato y aceptación del boundary del CU 36 sobre la semilla real (RF-006 a
 * RF-043, RF-006b; criterios 1 a 8, 10 y 16): la consulta única, la ejecución
 * por sesión, los filtros, el reintento y la notificación (D-24 a D-26).
 *
 * <p>La base es propia para que los conteos no dependan de otros tests. El GPS
 * se simula en memoria y el correo usa Spring Mail simulado con
 * {@link JavaMailSender} simulado para poder verificar el mensaje.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:seguimiento-test;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "app.mail.simulado=false"
})
class InterfazConsultarSeguimientoBolsinesTest {

    private static final String FECHA_HORA_API = "\\d{2}/\\d{2}/\\d{4} \\d{2}:\\d{2}";
    private static final LocalDateTime FECHA_GPS = LocalDateTime.of(2026, 11, 15, 10, 5);

    @Autowired
    private MockMvc mockMvc;

    /**
     * HTTP de la API de la cátedra simulado: los adaptadores reales (creados
     * por el gestor con {@code new}) responden como XTR-4500L, el modelo de
     * {@code application-test.properties} (D-18, P-16).
     */
    @MockBean
    private ClienteApiGps clienteApiGps;

    private ClienteApiGps clienteAnterior;

    /** Los servicios de cada modelo obtienen el cliente con {@code ClienteApiGps.actual()} (P-22). */
    @BeforeEach
    void registrarClienteSimulado() {
        clienteAnterior = ClienteApiGps.actualONulo();
        ClienteApiGps.usar(clienteApiGps);
    }

    @AfterEach
    void restaurarCliente() {
        ClienteApiGps.usar(clienteAnterior);
    }

    @MockBean
    private JavaMailSender mailSender;

    @Autowired
    private BolsinRepository bolsinRepository;

    @Autowired
    private CambioEstadoBolsinRepository cambioEstadoBolsinRepository;

    @BeforeEach
    void prepararGps() {
        lenient().when(clienteApiGps.consultar(anyString(), anyMap(), anyString()))
                .thenAnswer(invocacion -> {
                    Map<String, Object> parametros = invocacion.getArgument(1);
                    return respuestaXtr(parametros.get("numeroBolsin"));
                });
    }

    // ------------------------------------------------------------------
    // Opción del CU: consulta única (D-26)
    // ------------------------------------------------------------------

    @Test
    void laConsultaDevuelveBolsinesUbicacionesYMapaEnUnaSolaRespuesta() throws Exception {
        String sesion = iniciarSesion("eb.cm-cba-01", "CM-CBA-01");

        consultar(sesion)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cm.codigo").value("CM-CBA-01"))
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.mostrados").value(3))
                .andExpect(jsonPath("$.filtros.precinto", nullValue()))
                .andExpect(jsonPath("$.filtros.cmDestino", nullValue()))
                .andExpect(jsonPath("$.bolsines[*].numeroBolsin", containsInAnyOrder(101, 111, 112)))
                .andExpect(jsonPath("$.bolsines[0].estado").value("Enviado"))
                .andExpect(jsonPath("$.bolsines[0].fechaHoraUltimoCambio", matchesPattern(FECHA_HORA_API)))
                .andExpect(jsonPath("$.comisionesDestino[*].codigo", containsInAnyOrder("CM-ROS-02", "CM-MDZ-03")))
                .andExpect(jsonPath("$.ubicaciones[*].numeroBolsin", containsInAnyOrder(101, 111, 112)))
                .andExpect(jsonPath("$.ubicaciones[0].latitud").value(-34.6037))
                .andExpect(jsonPath("$.ubicaciones[0].fechaHoraActualizacion", matchesPattern(FECHA_HORA_API)))
                .andExpect(jsonPath("$.sinUbicacion", hasSize(0)))
                .andExpect(jsonPath("$.mapa.marcadores", hasSize(3)))
                .andExpect(jsonPath("$.mensaje", nullValue()));
    }

    @Test
    void elFlujoAlternativoA1InformaQueNoHayBolsinesEnTransito() throws Exception {
        String sesion = iniciarSesion("eb.cm-juj-01", "CM-JUJ-01");

        consultar(sesion)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.bolsines", hasSize(0)))
                .andExpect(jsonPath("$.ubicaciones", nullValue()))
                .andExpect(jsonPath("$.mapa", nullValue()))
                .andExpect(jsonPath("$.mensaje").value("No hay bolsines en tránsito para su comisión médica."));
    }

    @Test
    void unRolDistintoDeEbNoTienePermiso() throws Exception {
        String sesion = iniciarSesion("ed.cm-cba-01", "CM-CBA-01");

        consultar(sesion)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("SIN_PERMISO"));
    }

    @Test
    void unaSesionAusenteDevuelve401() throws Exception {
        mockMvc.perform(post("/seguimiento/consulta"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("SESION_INVALIDA"));
    }

    // ------------------------------------------------------------------
    // Ejecución por sesión (RF-006b, D-25)
    // ------------------------------------------------------------------

    @Test
    void sinConsultaIniciadaLosPasosSiguientesDevuelven409() throws Exception {
        String sesion = iniciarSesion("eb.cm-cba-01", "CM-CBA-01");

        mockMvc.perform(get("/seguimiento/bolsines").header("X-Sesion-Id", sesion))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EJECUCION_NO_INICIADA"));
        notificar(sesion, 101)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EJECUCION_NO_INICIADA"));
    }

    @Test
    void dosSesionesNoCompartenLaEjecucion() throws Exception {
        String primera = iniciarSesion("eb.cm-cba-01", "CM-CBA-01");
        String segunda = iniciarSesion("eb.cm-cba-01", "CM-CBA-01");

        consultar(primera).andExpect(status().isOk());

        mockMvc.perform(get("/seguimiento/bolsines").header("X-Sesion-Id", segunda))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EJECUCION_NO_INICIADA"));
        mockMvc.perform(get("/seguimiento/bolsines").header("X-Sesion-Id", primera))
                .andExpect(status().isOk());
    }

    @Test
    void alCerrarLaSesionSePierdeElAccesoALaEjecucion() throws Exception {
        String sesion = iniciarSesion("eb.cm-cba-01", "CM-CBA-01");
        consultar(sesion).andExpect(status().isOk());

        mockMvc.perform(delete("/sesiones/actual").header("X-Sesion-Id", sesion))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/seguimiento/bolsines").header("X-Sesion-Id", sesion))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("SESION_INVALIDA"));
    }

    // ------------------------------------------------------------------
    // Filtros sobre la colección ya cargada (RF-021 a RF-027)
    // ------------------------------------------------------------------

    @Test
    void losFiltrosSeCombinanSinVolverAConsultarElGps() throws Exception {
        String sesion = iniciarSesion("eb.cm-cba-01", "CM-CBA-01");
        consultar(sesion).andExpect(status().isOk());
        clearInvocations(clienteApiGps);

        mockMvc.perform(get("/seguimiento/bolsines")
                        .header("X-Sesion-Id", sesion)
                        .param("precinto", "000600101")
                        .param("cmDestino", "CM-ROS-02"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.mostrados").value(1))
                .andExpect(jsonPath("$.filtros.precinto").value("600101"))
                .andExpect(jsonPath("$.filtros.cmDestino").value("CM-ROS-02"))
                .andExpect(jsonPath("$.bolsines[0].numeroBolsin").value(101))
                .andExpect(jsonPath("$.ubicaciones", nullValue()));

        mockMvc.perform(get("/seguimiento/bolsines")
                        .header("X-Sesion-Id", sesion)
                        .param("cmDestino", "CM-ROS-02"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bolsines[*].numeroBolsin", containsInAnyOrder(101, 112)));

        verify(clienteApiGps, never()).consultar(anyString(), anyMap(), anyString());
    }

    @Test
    void elFlujoAlternativoA2InformaQueNoHayBolsinesConEsePrecinto() throws Exception {
        String sesion = iniciarSesion("eb.cm-cba-01", "CM-CBA-01");
        consultar(sesion).andExpect(status().isOk());

        mockMvc.perform(get("/seguimiento/bolsines")
                        .header("X-Sesion-Id", sesion)
                        .param("precinto", "999999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mostrados").value(0))
                .andExpect(jsonPath("$.bolsines", hasSize(0)))
                .andExpect(jsonPath("$.mensaje").value("No hay bolsines con el precinto indicado."));
    }

    @Test
    void unPrecintoNoNumericoDevuelve400() throws Exception {
        String sesion = iniciarSesion("eb.cm-cba-01", "CM-CBA-01");
        consultar(sesion).andExpect(status().isOk());

        mockMvc.perform(get("/seguimiento/bolsines")
                        .header("X-Sesion-Id", sesion)
                        .param("precinto", "ABC"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("PRECINTO_INVALIDO"));
    }

    // ------------------------------------------------------------------
    // A3 y reintento (RF-037 a RF-039)
    // ------------------------------------------------------------------

    @Test
    void lasUbicacionesParcialesConservanElMapaYElMotivoDeLaFalla() throws Exception {
        String sesion = iniciarSesion("eb.cm-cba-01", "CM-CBA-01");
        cuandoElGpsNoResponde(111);

        consultar(sesion)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ubicaciones[*].numeroBolsin", containsInAnyOrder(101, 112)))
                .andExpect(jsonPath("$.sinUbicacion", hasSize(1)))
                .andExpect(jsonPath("$.sinUbicacion[0].numeroBolsin").value(111))
                .andExpect(jsonPath("$.sinUbicacion[0].motivo").value("SIN_RESPUESTA"))
                .andExpect(jsonPath("$.mapa.marcadores", hasSize(2)))
                .andExpect(jsonPath("$.mensaje").value("No se pudo obtener la ubicación de 1 bolsín."));
    }

    @Test
    void elFlujoAlternativoA3TotalInformaQueNoSeObtuvoNingunaUbicacion() throws Exception {
        String sesion = iniciarSesion("eb.cm-cba-01", "CM-CBA-01");
        cuandoElGpsNoResponde(101);
        cuandoElGpsNoResponde(111);
        cuandoElGpsNoResponde(112);

        consultar(sesion)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ubicaciones", hasSize(0)))
                .andExpect(jsonPath("$.sinUbicacion", hasSize(3)))
                .andExpect(jsonPath("$.mapa", nullValue()))
                .andExpect(jsonPath("$.bolsines", hasSize(3)))
                .andExpect(jsonPath("$.mensaje").value("No se pudo obtener ninguna ubicación. Reintente."));
    }

    @Test
    void elReintentoConsultaSoloLosBolsinesIndicados() throws Exception {
        String sesion = iniciarSesion("eb.cm-cba-01", "CM-CBA-01");
        cuandoElGpsNoResponde(111);
        consultar(sesion).andExpect(status().isOk());
        cuandoElGpsResponde(111);
        clearInvocations(clienteApiGps);

        reintentar(sesion, "[111]")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ubicaciones", hasSize(1)))
                .andExpect(jsonPath("$.ubicaciones[0].numeroBolsin").value(111))
                .andExpect(jsonPath("$.sinUbicacion", hasSize(0)))
                .andExpect(jsonPath("$.mensaje", nullValue()));

        verify(clienteApiGps).consultar(anyString(), argThat(parametros -> parametros != null
                && Integer.valueOf(111).equals(parametros.get("numeroBolsin"))), anyString());
        verify(clienteApiGps, never()).consultar(anyString(), argThat(parametros -> parametros != null
                && Integer.valueOf(101).equals(parametros.get("numeroBolsin"))), anyString());
    }

    @Test
    void noSePuedenReintentarUbicacionesDeUnBolsinDeOtraCm() throws Exception {
        String sesion = iniciarSesion("eb.cm-cba-01", "CM-CBA-01");
        consultar(sesion).andExpect(status().isOk());

        reintentar(sesion, "[102]")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("SIN_PERMISO"));
    }

    @Test
    void unaListaVaciaDeReintentoDevuelve400() throws Exception {
        String sesion = iniciarSesion("eb.cm-cba-01", "CM-CBA-01");
        consultar(sesion).andExpect(status().isOk());

        reintentar(sesion, "[]")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("SOLICITUD_INVALIDA"));
    }

    // ------------------------------------------------------------------
    // Notificación y cierre (RF-028 a RF-034, RF-040, RF-041)
    // ------------------------------------------------------------------

    @Test
    void cerrarLaConsultaSinNotificarNoEnviaCorreoNiModificaEstados() throws Exception {
        String sesion = iniciarSesion("eb.cm-cba-01", "CM-CBA-01");
        long cambiosAntes = cambioEstadoBolsinRepository.count();

        consultar(sesion)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mostrados").value(3));
        mockMvc.perform(get("/seguimiento/bolsines").header("X-Sesion-Id", sesion).param("cmDestino", "CM-ROS-02"))
                .andExpect(status().isOk());

        verify(mailSender, never()).send(any(SimpleMailMessage.class));
        assertEquals(cambiosAntes, cambioEstadoBolsinRepository.count(),
                "cerrar la consulta no modifica el historial de estados");
    }

    @Test
    void laNotificacionEnviaElCorreoYTerminaLaEjecucion() throws Exception {
        String sesion = iniciarSesion("eb.cm-cba-01", "CM-CBA-01");
        long cambiosAntes = cambioEstadoBolsinRepository.count();
        consultar(sesion).andExpect(status().isOk());
        clearInvocations(clienteApiGps);

        notificar(sesion, 101)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.destinatario").value("gcm.cm-ros-02@cm-ros-02.gob.ar"))
                .andExpect(jsonPath("$.numeroBolsin").value(101))
                .andExpect(jsonPath("$.fechaHora", matchesPattern(FECHA_HORA_API)))
                .andExpect(jsonPath("$.mensaje").value("Se informó la ubicación del bolsín 101 al GCM de CM-ROS-02."));

        ArgumentCaptor<SimpleMailMessage> correo = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(correo.capture());
        assertEquals("gcm.cm-ros-02@cm-ros-02.gob.ar", correo.getValue().getTo()[0]);
        assertTrue(correo.getValue().getSubject().contains("101"));
        assertTrue(correo.getValue().getText().contains("EXP-2026-0101"));
        assertTrue(correo.getValue().getText().contains("OFI-2026-0101"));
        assertEquals(cambiosAntes, cambioEstadoBolsinRepository.count(),
                "la consulta no modifica el historial de estados");
        verify(clienteApiGps, never()).consultar(anyString(), anyMap(), anyString());

        mockMvc.perform(get("/seguimiento/bolsines").header("X-Sesion-Id", sesion))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EJECUCION_NO_INICIADA"));
    }

    @Test
    void elFlujoAlternativoA3DeshabilitaLaNotificacionSinUbicacion() throws Exception {
        String sesion = iniciarSesion("eb.cm-cba-01", "CM-CBA-01");
        cuandoElGpsNoResponde(111);
        consultar(sesion).andExpect(status().isOk());

        notificar(sesion, 111)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("SIN_UBICACION"));
    }

    @Test
    void unBolsilCerradoNoSePuedeNotificar() throws Exception {
        String sesion = iniciarSesion("eb.cm-cba-01", "CM-CBA-01");
        consultar(sesion).andExpect(status().isOk());

        notificar(sesion, 113)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("BOLSIN_FUERA_DE_TRANSITO"));
    }

    @Test
    void unBolsilInexistenteDevuelve404() throws Exception {
        String sesion = iniciarSesion("eb.cm-cba-01", "CM-CBA-01");
        consultar(sesion).andExpect(status().isOk());

        notificar(sesion, 9999)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("BOLSIN_NO_ENCONTRADO"));
    }

    @Test
    void unFalloDeCorreoDevuelve502SinModificarElBolsilYConservaLaEjecucion() throws Exception {
        String sesion = iniciarSesion("eb.cm-cba-01", "CM-CBA-01");
        Bolsin antes = bolsinRepository.findByNumeroBolsin(101).orElseThrow();
        CambioEstadoBolsin cambioAntes = antes.buscarCambioEstadoActual(antes.getCambioEstado());
        doThrow(new MailSendException("SMTP no disponible"))
                .when(mailSender).send(any(SimpleMailMessage.class));
        consultar(sesion).andExpect(status().isOk());

        notificar(sesion, 101)
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.codigo").value("ERROR_CORREO"));

        Bolsin despues = bolsinRepository.findByNumeroBolsin(101).orElseThrow();
        CambioEstadoBolsin cambioDespues = despues.buscarCambioEstadoActual(despues.getCambioEstado());
        assertEquals(cambioAntes.getEstado().getNombre(), cambioDespues.getEstado().getNombre());
        assertEquals(cambioAntes.getFechaHoraInicio(), cambioDespues.getFechaHoraInicio());
        mockMvc.perform(get("/seguimiento/bolsines").header("X-Sesion-Id", sesion))
                .andExpect(status().isOk());
    }

    // ------------------------------------------------------------------
    // A4: cancelar la consulta (RF-040, RF-040b, D-30)
    // ------------------------------------------------------------------

    @Test
    void cancelarLaConsultaTerminaLaEjecucionSinCorreoNiCambios() throws Exception {
        String sesion = iniciarSesion("eb.cm-cba-01", "CM-CBA-01");
        long cambiosAntes = cambioEstadoBolsinRepository.count();
        consultar(sesion).andExpect(status().isOk());

        mockMvc.perform(delete("/seguimiento/consulta").header("X-Sesion-Id", sesion))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/seguimiento/bolsines").header("X-Sesion-Id", sesion))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EJECUCION_NO_INICIADA"));
        notificar(sesion, 101).andExpect(status().isConflict());
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
        assertEquals(cambiosAntes, cambioEstadoBolsinRepository.count());
    }

    @Test
    void cancelarSinConsultaEnCursoNoFalla() throws Exception {
        String sesion = iniciarSesion("eb.cm-cba-01", "CM-CBA-01");

        mockMvc.perform(delete("/seguimiento/consulta").header("X-Sesion-Id", sesion))
                .andExpect(status().isNoContent());
    }

    @Test
    void cancelarSinSesionDevuelve401() throws Exception {
        mockMvc.perform(delete("/seguimiento/consulta"))
                .andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------------
    // Rutas y métodos no admitidos
    // ------------------------------------------------------------------

    @Test
    void unaRutaInexistenteDevuelve404ConElCuerpoUniforme() throws Exception {
        mockMvc.perform(get("/seguimiento/comisiones-destino"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("RECURSO_NO_ENCONTRADO"))
                .andExpect(jsonPath("$.mensaje").value("La ruta solicitada no existe."));
    }

    @Test
    void unMetodoNoSoportadoDevuelve405ConElCuerpoUniforme() throws Exception {
        mockMvc.perform(delete("/seguimiento/bolsines"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.codigo").value("METODO_NO_PERMITIDO"));
    }

    private ResultActions consultar(String sesion) throws Exception {
        return mockMvc.perform(post("/seguimiento/consulta").header("X-Sesion-Id", sesion));
    }

    private ResultActions reintentar(String sesion, String numeros) throws Exception {
        return mockMvc.perform(post("/seguimiento/ubicaciones/reintento")
                .header("X-Sesion-Id", sesion)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"numerosBolsines\":" + numeros + "}"));
    }

    private ResultActions notificar(String sesion, int numero) throws Exception {
        return mockMvc.perform(post("/seguimiento/notificaciones")
                .header("X-Sesion-Id", sesion)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"numeroBolsin\":" + numero + "}"));
    }

    private void cuandoElGpsResponde(int numero) {
        doAnswer(invocacion -> respuestaXtr(numero)).when(clienteApiGps).consultar(anyString(),
                argThat(parametros -> parametros != null && Integer.valueOf(numero).equals(parametros.get("numeroBolsin"))),
                anyString());
    }

    private static String respuestaXtr(Object numero) {
        return "{\"items\":[{\"numeroBolsin\":" + numero
                + ",\"latitud\":-34.6037,\"longitud\":-58.3816,\"fechaHoraUltimaActualizacion\":\""
                + FECHA_GPS + "\"}]}";
    }

    private String iniciarSesion(String usuario, String password) throws Exception {
        ResultActions resultado = mockMvc.perform(post("/sesiones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"" + usuario + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk());
        return JsonPath.read(resultado.andReturn().getResponse().getContentAsString(), "$.sesionId");
    }

    private void cuandoElGpsNoResponde(int numero) {
        when(clienteApiGps.consultar(anyString(),
                argThat(parametros -> parametros != null && Integer.valueOf(numero).equals(parametros.get("numeroBolsin"))),
                anyString()))
                .thenThrow(new ConsultaGpsFallidaException("tiempo de espera agotado"));
    }
}
