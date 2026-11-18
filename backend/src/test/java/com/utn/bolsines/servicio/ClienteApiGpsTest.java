package com.utn.bolsines.servicio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.net.SocketTimeoutException;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import com.utn.bolsines.servicio.ClienteApiGps.ConsultaGpsFallidaException;

/**
 * Cliente HTTP de la API de GPS de la cátedra (RF-014b, RF-017, NRF-006;
 * CL-008, CL-016, CL-021).
 */
class ClienteApiGpsTest {

    private static final String CLAVE = "sk_xtr_secreta";

    private MockRestServiceServer servidor;
    private ClienteApiGps cliente;

    @BeforeEach
    void preparar() {
        RestTemplate restTemplate = new RestTemplate();
        servidor = MockRestServiceServer.bindTo(restTemplate).build();
        cliente = new ClienteApiGps(restTemplate, "http://localhost:8080");
    }

    @Test
    void sinClienteRegistradoLosServiciosNoPuedenConsultar() {
        ClienteApiGps anterior = ClienteApiGps.actualONulo();
        try {
            ClienteApiGps.usar(null);
            assertThatThrownBy(ClienteApiGps::actual).isInstanceOf(IllegalStateException.class);
            ClienteApiGps.usar(cliente);
            assertThat(ClienteApiGps.actual()).isSameAs(cliente);
        } finally {
            ClienteApiGps.usar(anterior);
        }
    }

    private static Map<String, Object> parametros() {
        Map<String, Object> parametros = new LinkedHashMap<>();
        parametros.put("numeroBolsin", 101);
        parametros.put("codigoComisionMedicaOrigen", "CM-CBA-01");
        return parametros;
    }

    @Test
    void enviaLaClaveEnElEncabezadoYLosParametrosEnLaUrl() {
        servidor.expect(requestTo("http://localhost:8080/api/xtr-4500l/getBolsinLocation"
                        + "?numeroBolsin=101&codigoComisionMedicaOrigen=CM-CBA-01"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("X-API-Key", CLAVE))
                .andRespond(withSuccess("{\"items\":[]}", MediaType.APPLICATION_JSON));

        String cuerpo = cliente.consultar("/api/xtr-4500l/getBolsinLocation", parametros(), CLAVE);

        assertThat(cuerpo).isEqualTo("{\"items\":[]}");
        servidor.verify();
    }

    @Test
    void devuelveElTextoPlanoTalComoLlega() {
        servidor.expect(requestTo("http://localhost:8080/api/navtrack-qx-7a/retrieveTrackingData?numeroBolsin=101"))
                .andRespond(withSuccess("101,-31.4201,-64.1888,2026-03-07T12:30", MediaType.TEXT_PLAIN));

        assertThat(cliente.consultar("/api/navtrack-qx-7a/retrieveTrackingData", Map.of("numeroBolsin", 101), CLAVE))
                .isEqualTo("101,-31.4201,-64.1888,2026-03-07T12:30");
    }

    @Test
    void unErrorHttpSeInformaConSuCodigoYSinLaClave() {
        servidor.expect(requestTo("http://localhost:8080/api/xtr-4500l/getBolsinLocation"
                        + "?numeroBolsin=101&codigoComisionMedicaOrigen=CM-CBA-01"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED).body("{\"error\":\"API_KEY_INVALIDA\"}"));

        assertThatThrownBy(() -> cliente.consultar("/api/xtr-4500l/getBolsinLocation", parametros(), CLAVE))
                .isInstanceOf(ConsultaGpsFallidaException.class)
                .hasMessageContaining("401")
                .hasMessageNotContaining(CLAVE);
    }

    @Test
    void unBolsinInexistenteSeInformaComo404() {
        servidor.expect(requestTo("http://localhost:8080/api/geopulse-mtr-900/fetchCargoPositions?numeroBolsin=111"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> cliente.consultar("/api/geopulse-mtr-900/fetchCargoPositions",
                Map.of("numeroBolsin", 111), CLAVE))
                .isInstanceOf(ConsultaGpsFallidaException.class)
                .hasMessageContaining("404");
    }

    @Test
    void elTiempoAgotadoSeInformaComoFalloDeConsulta() {
        servidor.expect(requestTo("http://localhost:8080/api/geopulse-mtr-900/fetchCargoPositions?numeroBolsin=101"))
                .andRespond(solicitud -> {
                    throw new SocketTimeoutException("Read timed out");
                });

        assertThatThrownBy(() -> cliente.consultar("/api/geopulse-mtr-900/fetchCargoPositions",
                Map.of("numeroBolsin", 101), CLAVE))
                .isInstanceOf(ConsultaGpsFallidaException.class)
                .hasMessageContaining("tiempo de espera");
    }

    @Test
    void unCuerpoVacioEsUnFalloDeConsulta() {
        servidor.expect(requestTo("http://localhost:8080/api/geopulse-mtr-900/fetchCargoPositions?numeroBolsin=101"))
                .andRespond(withSuccess());

        assertThatThrownBy(() -> cliente.consultar("/api/geopulse-mtr-900/fetchCargoPositions",
                Map.of("numeroBolsin", 101), CLAVE))
                .isInstanceOf(ConsultaGpsFallidaException.class);
    }
}
