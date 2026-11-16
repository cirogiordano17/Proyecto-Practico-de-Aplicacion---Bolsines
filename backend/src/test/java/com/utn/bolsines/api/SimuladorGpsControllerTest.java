package com.utn.bolsines.api;

import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.utn.bolsines.config.ClockConfig;
import com.utn.bolsines.modelo.Bolsin;
import com.utn.bolsines.repositorio.BolsinRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Contrato del simulador del GPS Tracker (RF-014 a RF-017, RF-046; D-4).
 *
 * <p>MockMvc sin servidor HTTP real: verifica los tres formatos del ERS, la
 * autenticación por clave de API, el 404 del bolsín inexistente y el
 * interruptor de fallos con y sin bolsín afectado.</p>
 */
@WebMvcTest(SimuladorGpsController.class)
@Import(ClockConfig.class)
@TestPropertySource(properties = "app.gps.api-key=clave-demo")
class SimuladorGpsControllerTest {

    private static final String CLAVE = "clave-demo";
    private static final String RUTA_XTR = "/simulador/gps/xtr-4500l/bolsin-location";
    private static final String RUTA_NAVTRACK = "/simulador/gps/navtrack-qx-7a/tracking-data";
    private static final String RUTA_GEOPULSE = "/simulador/gps/geopulse-mtr-900/cargo-positions";
    private static final String RUTA_FALLOS = "/simulador/gps/fallos";
    private static final String FECHA_HORA = "\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}";
    private static final List<Integer> BOLSINES = List.of(1001, 1002, 1003, 1004, 1005);

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BolsinRepository bolsinRepository;

    @BeforeEach
    void preparar() throws Exception {
        when(bolsinRepository.findByNumeroBolsin(anyInt())).thenReturn(Optional.empty());
        for (int numero : BOLSINES) {
            when(bolsinRepository.findByNumeroBolsin(numero)).thenReturn(Optional.of(new Bolsin()));
        }
        ponerFallo("{\"modo\":\"NINGUNO\"}");
    }

    @AfterEach
    void restaurarInterruptor() throws Exception {
        ponerFallo("{\"modo\":\"NINGUNO\"}");
    }

    @Test
    void xtr4500lDevuelveJsonConLosCuatroDatos() throws Exception {
        mockMvc.perform(get(RUTA_XTR)
                        .param("apiKey", CLAVE)
                        .param("numeroBolsin", "1001")
                        .param("codigoCmOrigen", "CMC"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.numeroBolsin").value(1001))
                .andExpect(jsonPath("$.latitud").isNumber())
                .andExpect(jsonPath("$.longitud").isNumber())
                .andExpect(jsonPath("$.fechaHoraActualizacion", matchesPattern(FECHA_HORA)));
    }

    @Test
    void navTrackDevuelveLaCadenaSeparadaPorComas() throws Exception {
        mockMvc.perform(get(RUTA_NAVTRACK)
                        .param("apiKey", CLAVE)
                        .param("numeroBolsin", "1002")
                        .param("codigoCmDestino", "CMJ2"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
                .andExpect(content().string(matchesPattern(
                        "1002,-?\\d+(\\.\\d+)?,-?\\d+(\\.\\d+)?," + FECHA_HORA)));
    }

    @Test
    void geoPulseDevuelveLaMatrizDeValores() throws Exception {
        mockMvc.perform(get(RUTA_GEOPULSE)
                        .param("apiKey", CLAVE)
                        .param("numeroBolsin", "1003"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[0][0]").value(1003))
                .andExpect(jsonPath("$[0][1]").isNumber())
                .andExpect(jsonPath("$[0][2]").isNumber())
                .andExpect(jsonPath("$[0][3]", matchesPattern(FECHA_HORA)));
    }

    @Test
    void lasCoordenadasSonDeterministasParaElMismoBolsin() throws Exception {
        String primera = cuerpoDe(consultarXtr(1001));
        String segunda = cuerpoDe(consultarXtr(1001));

        double latitudPrimera = JsonPath.read(primera, "$.latitud");
        double longitudPrimera = JsonPath.read(primera, "$.longitud");
        double latitudSegunda = JsonPath.read(segunda, "$.latitud");
        double longitudSegunda = JsonPath.read(segunda, "$.longitud");
        assertEquals(latitudPrimera, latitudSegunda);
        assertEquals(longitudPrimera, longitudSegunda);
        assertTrue(latitudPrimera >= -34.66 && latitudPrimera <= -34.55,
                "latitud fuera de la base de CABA: " + latitudPrimera);
        assertTrue(longitudPrimera >= -58.44 && longitudPrimera <= -58.33,
                "longitud fuera de la base de CABA: " + longitudPrimera);
    }

    @Test
    void unaClaveDeApiInvalidaDevuelve401() throws Exception {
        mockMvc.perform(get(RUTA_XTR)
                        .param("apiKey", "otra-clave")
                        .param("numeroBolsin", "1001")
                        .param("codigoCmOrigen", "CMC"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("API_KEY_INVALIDA"));
    }

    @Test
    void unBolsinInexistenteDevuelve404() throws Exception {
        mockMvc.perform(get(RUTA_GEOPULSE)
                        .param("apiKey", CLAVE)
                        .param("numeroBolsin", "9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("SIN_DATOS"));
    }

    @Test
    void elModoUnBolsinDejaSinRespuestaSoloAlNumeroAfectado() throws Exception {
        ponerFallo("{\"modo\":\"UN_BOLSIN\",\"numeroBolsin\":1004}");

        consultarXtr(1004)
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.codigo").value("ERROR_GPS"));
        consultarXtr(1001).andExpect(status().isOk());

        mockMvc.perform(get(RUTA_FALLOS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modo").value("UN_BOLSIN"))
                .andExpect(jsonPath("$.numeroBolsin").value(1004));
    }

    @Test
    void elModoUnBolsinExigeElNumeroAfectado() throws Exception {
        mockMvc.perform(put(RUTA_FALLOS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"modo\":\"UN_BOLSIN\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("SOLICITUD_INVALIDA"));
    }

    @Test
    void elModoTodosDejaSinRespuestaATodosLosModelos() throws Exception {
        ponerFallo("{\"modo\":\"TODOS\"}");

        consultarXtr(1001).andExpect(status().isInternalServerError());
        mockMvc.perform(get(RUTA_NAVTRACK)
                        .param("apiKey", CLAVE)
                        .param("numeroBolsin", "1002")
                        .param("codigoCmDestino", "CMJ2"))
                .andExpect(status().isInternalServerError());
        mockMvc.perform(get(RUTA_GEOPULSE)
                        .param("apiKey", CLAVE)
                        .param("numeroBolsin", "1003"))
                .andExpect(status().isInternalServerError());

        mockMvc.perform(get(RUTA_FALLOS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modo").value("TODOS"))
                .andExpect(jsonPath("$.numeroBolsin", nullValue()));
    }

    private ResultActions consultarXtr(int numeroBolsin) throws Exception {
        return mockMvc.perform(get(RUTA_XTR)
                .param("apiKey", CLAVE)
                .param("numeroBolsin", String.valueOf(numeroBolsin))
                .param("codigoCmOrigen", "CMC"));
    }

    private void ponerFallo(String cuerpo) throws Exception {
        mockMvc.perform(put(RUTA_FALLOS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isOk());
    }

    private static String cuerpoDe(ResultActions resultado) throws Exception {
        return resultado.andReturn().getResponse().getContentAsString();
    }
}
