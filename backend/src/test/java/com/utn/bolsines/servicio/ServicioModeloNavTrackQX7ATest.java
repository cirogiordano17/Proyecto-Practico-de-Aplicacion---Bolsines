package com.utn.bolsines.servicio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Servicio del modelo NavTrack QX-7A con la operación {@code retrieveTrackingData()} de la ERS (RF-014b, D-27). */
class ServicioModeloNavTrackQX7ATest {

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
    void consultaLaRutaDelModeloConElNumeroYLaCMDestino() {
        when(clienteApiGps.consultar(eq("/api/navtrack-qx-7a/retrieveTrackingData"),
                eq(Map.of("numeroBolsin", 101, "codigoComisionMedicaDestino", "CM-ROS-02")), eq("clave")))
                .thenReturn("101,-31.4201,-64.1888,2026-03-07T12:30");

        String respuesta = new ServicioModeloNavTrackQX7A().retrieveTrackingData("clave", 101, "CM-ROS-02");

        assertThat(respuesta).isEqualTo("101,-31.4201,-64.1888,2026-03-07T12:30");
    }
}
