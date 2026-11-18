package com.utn.bolsines.servicio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.utn.bolsines.servicio.ClienteApiGps.ConsultaGpsFallidaException;

/** Servicio del modelo XTR-4500L con la operación {@code getBolsinLocation()} de la ERS (RF-014b, D-27). */
class ServicioModeloXTR4500LTest {

    private ClienteApiGps clienteApiGps;
    private ClienteApiGps anterior;

    @BeforeEach
    void preparar() {
        anterior = ClienteApiGps.actualONulo();
        clienteApiGps = mock(ClienteApiGps.class);
        ClienteApiGps.usar(clienteApiGps);
    }

    @AfterEach
    void restaurar() {
        ClienteApiGps.usar(anterior);
    }

    @Test
    void consultaLaRutaDelModeloConElNumeroYLaCMOrigen() {
        when(clienteApiGps.consultar(eq("/api/xtr-4500l/getBolsinLocation"),
                eq(Map.of("numeroBolsin", 101, "codigoComisionMedicaOrigen", "CM-CBA-01")), eq("clave")))
                .thenReturn("{\"items\":[]}");

        String respuesta = new ServicioModeloXTR4500L().getBolsinLocation("clave", 101, "CM-CBA-01");

        assertThat(respuesta).isEqualTo("{\"items\":[]}");
    }

    @Test
    void unErrorDeLaApiLlegaComoConsultaFallida() {
        when(clienteApiGps.consultar(eq(ServicioModeloXTR4500L.RUTA),
                eq(Map.of("numeroBolsin", 999, "codigoComisionMedicaOrigen", "CM-CBA-01")), eq("clave")))
                .thenThrow(new ConsultaGpsFallidaException("HTTP 404"));

        assertThatThrownBy(() -> new ServicioModeloXTR4500L().getBolsinLocation("clave", 999, "CM-CBA-01"))
                .isInstanceOf(ConsultaGpsFallidaException.class);
    }

    @Test
    void sinCodigoDeCMEnviaElParametroVacio() {
        when(clienteApiGps.consultar(eq(ServicioModeloXTR4500L.RUTA),
                eq(Map.of("numeroBolsin", 101, "codigoComisionMedicaOrigen", "")), eq("clave")))
                .thenReturn("{}");

        assertThat(new ServicioModeloXTR4500L().getBolsinLocation("clave", 101, null)).isEqualTo("{}");
    }
}
