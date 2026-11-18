package com.utn.bolsines.servicio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Servicio del modelo GeoPulse MTR-900 con la operación {@code fetchCargoPositions()} de la ERS (RF-014b, D-27). */
class ServicioModeloGeoPulseMTR900Test {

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

    private void responder(String cuerpo) {
        when(clienteApiGps.consultar(eq("/api/geopulse-mtr-900/fetchCargoPositions"),
                eq(Map.of("numeroBolsin", 101)), eq("clave"))).thenReturn(cuerpo);
    }

    @Test
    void devuelveLaMatrizComoTexto() {
        responder("[[101,-31.4201,-64.1888,\"2026-03-07T12:30\"]]");

        String[][] matriz = new ServicioModeloGeoPulseMTR900().fetchCargoPositions("clave", 101);

        assertThat(matriz).isDeepEqualTo(new String[][] {{"101", "-31.4201", "-64.1888", "2026-03-07T12:30"}});
    }

    @Test
    void unFormatoQueNoEsMatrizDevuelveUnaMatrizVacia() {
        responder("{\"error\":true}");

        assertThat(new ServicioModeloGeoPulseMTR900().fetchCargoPositions("clave", 101)).isEmpty();
    }

    @Test
    void conservaLosValoresNulos() {
        responder("[[101,null,-64.1888,\"2026-03-07T12:30\"]]");

        String[][] matriz = new ServicioModeloGeoPulseMTR900().fetchCargoPositions("clave", 101);

        assertThat(matriz[0][1]).isNull();
    }
}
