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
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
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
 * Contrato y aceptación del CU 36 sobre la semilla real (RF-006 a RF-043,
 * criterios 1 a 8 y 10).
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
class SeguimientoControllerTest {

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
                    return "{\"items\":[{\"numeroBolsin\":" + parametros.get("numeroBolsin")
                            + ",\"latitud\":-34.6037,\"longitud\":-58.3816,\"fechaHoraUltimaActualizacion\":\""
                            + FECHA_GPS + "\"}]}";
                });
    }

    @Test
    void elListadoMuestraSoloLosBolsinesEnTransitoDeLaCmDelEb() throws Exception {
        String sesion = iniciarSesion("eb", "CMC");

        mockMvc.perform(get("/seguimiento/bolsines").header("X-Sesion-Id", sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cm.codigo").value("CMC"))
                .andExpect(jsonPath("$.total").value(4))
                .andExpect(jsonPath("$.mostrados").value(4))
                .andExpect(jsonPath("$.filtros.precinto", nullValue()))
                .andExpect(jsonPath("$.filtros.cmDestino", nullValue()))
                .andExpect(jsonPath("$.comisionesDestino", hasSize(2)))
                .andExpect(jsonPath("$.bolsines[*].numeroBolsin",
                        containsInAnyOrder(1001, 1002, 1003, 1004)))
                .andExpect(jsonPath("$.bolsines[0].estado").value("Enviado"))
                .andExpect(jsonPath("$.bolsines[0].fechaHoraUltimoCambio", matchesPattern(FECHA_HORA_API)))
                .andExpect(jsonPath("$.mensaje", nullValue()));
    }

    @Test
    void lasComisionesDestinoSonLasDeLosBolsinesEnTransito() throws Exception {
        String sesion = iniciarSesion("eb", "CMC");

        mockMvc.perform(get("/seguimiento/comisiones-destino").header("X-Sesion-Id", sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].codigo", containsInAnyOrder("CMJ1", "CMJ2")))
                .andExpect(jsonPath("$[*].nombre", containsInAnyOrder(
                        "Comisión Médica Jurisdiccional 1", "Comisión Médica Jurisdiccional 2")));
    }

    @Test
    void losFiltrosSeCombinanYElPrecintoSeNormaliza() throws Exception {
        String sesion = iniciarSesion("eb", "CMC");

        mockMvc.perform(get("/seguimiento/bolsines")
                        .header("X-Sesion-Id", sesion)
                        .param("precinto", "000500103")
                        .param("cmDestino", "CMJ1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(4))
                .andExpect(jsonPath("$.mostrados").value(1))
                .andExpect(jsonPath("$.filtros.precinto").value("500103"))
                .andExpect(jsonPath("$.filtros.cmDestino").value("CMJ1"))
                .andExpect(jsonPath("$.bolsines[0].numeroBolsin").value(1003));

        mockMvc.perform(get("/seguimiento/bolsines")
                        .header("X-Sesion-Id", sesion)
                        .param("cmDestino", "CMJ2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bolsines[*].numeroBolsin", containsInAnyOrder(1002, 1004)));
    }

    @Test
    void elFlujoAlternativoA1InformaQueNoHayBolsinesEnTransito() throws Exception {
        String sesion = iniciarSesion("eb.cmj3", "CMJ3");

        mockMvc.perform(get("/seguimiento/bolsines").header("X-Sesion-Id", sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.bolsines", hasSize(0)))
                .andExpect(jsonPath("$.mensaje").value("No hay bolsines en tránsito para su comisión médica."));
    }

    @Test
    void elFlujoAlternativoA2InformaQueNoHayBolsinesConEsePrecinto() throws Exception {
        String sesion = iniciarSesion("eb", "CMC");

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
        String sesion = iniciarSesion("eb", "CMC");

        mockMvc.perform(get("/seguimiento/bolsines")
                        .header("X-Sesion-Id", sesion)
                        .param("precinto", "ABC"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("PRECINTO_INVALIDO"));
    }

    @Test
    void unRolDistintoDeEbNoTienePermiso() throws Exception {
        String sesion = iniciarSesion("ed.cmc", "CMC");

        mockMvc.perform(get("/seguimiento/bolsines").header("X-Sesion-Id", sesion))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("SIN_PERMISO"));
    }

    @Test
    void unaSesionAusenteDevuelve401() throws Exception {
        mockMvc.perform(get("/seguimiento/bolsines"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("SESION_INVALIDA"));
    }

    @Test
    void alCerrarLaSesionSePierdeElAcceso() throws Exception {
        String sesion = iniciarSesion("eb", "CMC");

        mockMvc.perform(delete("/sesiones/actual").header("X-Sesion-Id", sesion))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/seguimiento/bolsines").header("X-Sesion-Id", sesion))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("SESION_INVALIDA"));
    }

    @Test
    void lasUbicacionesParcialesConservanElMapaYElMotivoDeLaFalla() throws Exception {
        String sesion = iniciarSesion("eb", "CMC");
        cuandoElGpsNoResponde(1004);

        mockMvc.perform(post("/seguimiento/ubicaciones")
                        .header("X-Sesion-Id", sesion)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"numerosBolsines\":[1001,1004]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ubicaciones", hasSize(1)))
                .andExpect(jsonPath("$.ubicaciones[0].numeroBolsin").value(1001))
                .andExpect(jsonPath("$.ubicaciones[0].latitud").value(-34.6037))
                .andExpect(jsonPath("$.ubicaciones[0].fechaHoraActualizacion", matchesPattern(FECHA_HORA_API)))
                .andExpect(jsonPath("$.sinUbicacion", hasSize(1)))
                .andExpect(jsonPath("$.sinUbicacion[0].numeroBolsin").value(1004))
                .andExpect(jsonPath("$.sinUbicacion[0].motivo").value("SIN_RESPUESTA"))
                .andExpect(jsonPath("$.mapa.marcadores", hasSize(1)))
                .andExpect(jsonPath("$.mensaje").value("No se pudo obtener la ubicación de 1 bolsín."));
    }

    @Test
    void elFlujoAlternativoA3TotalInformaQueNoSeObtuvoNingunaUbicacion() throws Exception {
        String sesion = iniciarSesion("eb", "CMC");
        cuandoElGpsNoResponde(1001);
        cuandoElGpsNoResponde(1002);

        mockMvc.perform(post("/seguimiento/ubicaciones")
                        .header("X-Sesion-Id", sesion)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"numerosBolsines\":[1001,1002]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ubicaciones", hasSize(0)))
                .andExpect(jsonPath("$.sinUbicacion", hasSize(2)))
                .andExpect(jsonPath("$.mapa", nullValue()))
                .andExpect(jsonPath("$.mensaje").value("No se pudo obtener ninguna ubicación. Reintente."));
    }

    @Test
    void noSePuedenConsultarUbicacionesDeUnBolsilDeOtraCm() throws Exception {
        String sesion = iniciarSesion("eb", "CMC");

        mockMvc.perform(post("/seguimiento/ubicaciones")
                        .header("X-Sesion-Id", sesion)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"numerosBolsines\":[1005]}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("SIN_PERMISO"));
    }

    @Test
    void unaListaVaciaDeUbicacionesDevuelve400() throws Exception {
        String sesion = iniciarSesion("eb", "CMC");

        mockMvc.perform(post("/seguimiento/ubicaciones")
                        .header("X-Sesion-Id", sesion)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"numerosBolsines\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("SOLICITUD_INVALIDA"));
    }

    @Test
    void cerrarLaConsultaSinNotificarNoEnviaCorreoNiModificaEstados() throws Exception {
        String sesion = iniciarSesion("eb", "CMC");
        long cambiosAntes = cambioEstadoBolsinRepository.count();

        mockMvc.perform(get("/seguimiento/bolsines").header("X-Sesion-Id", sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mostrados").value(4));
        mockMvc.perform(post("/seguimiento/ubicaciones")
                        .header("X-Sesion-Id", sesion)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"numerosBolsines\":[1001]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ubicaciones", hasSize(1)));

        verify(mailSender, never()).send(any(SimpleMailMessage.class));
        assertEquals(cambiosAntes, cambioEstadoBolsinRepository.count(),
                "cerrar la consulta no modifica el historial de estados");
    }

    @Test
    void laNotificacionEnviaElCorreoConLaDocumentacionDelBolsil() throws Exception {
        String sesion = iniciarSesion("eb", "CMC");
        long cambiosAntes = cambioEstadoBolsinRepository.count();

        mockMvc.perform(post("/seguimiento/notificaciones")
                        .header("X-Sesion-Id", sesion)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"numeroBolsin\":1001}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.destinatario").value("gcm.cmj1@cmj1.gob.ar"))
                .andExpect(jsonPath("$.numeroBolsin").value(1001))
                .andExpect(jsonPath("$.fechaHora", matchesPattern(FECHA_HORA_API)))
                .andExpect(jsonPath("$.mensaje").value("Se informó la ubicación del bolsín 1001 al GCM de CMJ1."));

        ArgumentCaptor<SimpleMailMessage> correo = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(correo.capture());
        assertEquals("gcm.cmj1@cmj1.gob.ar", correo.getValue().getTo()[0]);
        assertTrue(correo.getValue().getSubject().contains("1001"));
        assertTrue(correo.getValue().getText().contains("EXP-2026-0001"));
        assertTrue(correo.getValue().getText().contains("OFI-2026-0007"));
        assertEquals(cambiosAntes, cambioEstadoBolsinRepository.count(),
                "la consulta no modifica el historial de estados");
    }

    @Test
    void elFlujoAlternativoA3DeshabilitaLaNotificacionSinUbicacion() throws Exception {
        String sesion = iniciarSesion("eb", "CMC");
        cuandoElGpsNoResponde(1002);

        mockMvc.perform(post("/seguimiento/notificaciones")
                        .header("X-Sesion-Id", sesion)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"numeroBolsin\":1002}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("SIN_UBICACION"));
    }

    @Test
    void unBolsilCerradoNoSePuedeNotificar() throws Exception {
        String sesion = iniciarSesion("eb", "CMC");

        mockMvc.perform(post("/seguimiento/notificaciones")
                        .header("X-Sesion-Id", sesion)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"numeroBolsin\":1006}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("BOLSIN_FUERA_DE_TRANSITO"));
    }

    @Test
    void unBolsilInexistenteDevuelve404() throws Exception {
        String sesion = iniciarSesion("eb", "CMC");

        mockMvc.perform(post("/seguimiento/notificaciones")
                        .header("X-Sesion-Id", sesion)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"numeroBolsin\":9999}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("BOLSIN_NO_ENCONTRADO"));
    }

    @Test
    void unFalloDeCorreoDevuelve502SinModificarElBolsil() throws Exception {
        String sesion = iniciarSesion("eb", "CMC");
        Bolsin antes = bolsinRepository.findByNumeroBolsin(1001).orElseThrow();
        CambioEstadoBolsin cambioAntes = antes.buscarCambioEstadoActual(antes.getCambioEstado());
        doThrow(new MailSendException("SMTP no disponible"))
                .when(mailSender).send(any(SimpleMailMessage.class));

        mockMvc.perform(post("/seguimiento/notificaciones")
                        .header("X-Sesion-Id", sesion)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"numeroBolsin\":1001}"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.codigo").value("ERROR_CORREO"));

        Bolsin despues = bolsinRepository.findByNumeroBolsin(1001).orElseThrow();
        CambioEstadoBolsin cambioDespues = despues.buscarCambioEstadoActual(despues.getCambioEstado());
        assertEquals(cambioAntes.getEstado().getNombre(), cambioDespues.getEstado().getNombre());
        assertEquals(cambioAntes.getFechaHoraInicio(), cambioDespues.getFechaHoraInicio());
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
