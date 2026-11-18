package com.utn.bolsines.patrones;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.utn.bolsines.modelo.Bolsin;
import com.utn.bolsines.servicio.ClienteApiGps;
import com.utn.bolsines.servicio.ServicioModeloXTR4500L;
import com.utn.bolsines.servicio.ClienteApiGps.ConsultaGpsFallidaException;

/**
 * Adaptador del modelo XTR-4500L con la API de la cátedra simulada (RF-014b,
 * RF-015, RF-016, RF-017; CL-007, CL-008, CL-016, CL-017, CL-019).
 */
class AdaptadorXTR4500LTest {

    private static final String CLAVE = "clave-xtr";
    private static final String CM_ORIGEN = "CM-CBA-01";

    private ClienteApiGps clienteApiGps;
    private ClienteApiGps anterior;
    private AdaptadorXTR4500L adaptador;

    @BeforeEach
    void preparar() {
        anterior = ClienteApiGps.actualONulo();
        clienteApiGps = mock(ClienteApiGps.class);
        ClienteApiGps.usar(clienteApiGps);
        adaptador = new AdaptadorXTR4500L(CLAVE, CM_ORIGEN);
    }

    @AfterEach
    void restaurar() {
        ClienteApiGps.usar(anterior);
    }

    private static Bolsin bolsin(int numero) {
        Bolsin bolsin = mock(Bolsin.class);
        when(bolsin.getNumeroBolsin()).thenReturn(numero);
        return bolsin;
    }

    private void responder(int numero, String cuerpo) {
        when(clienteApiGps.consultar(eq(ServicioModeloXTR4500L.RUTA),
                eq(Map.of("numeroBolsin", numero, "codigoComisionMedicaOrigen", CM_ORIGEN)), eq(CLAVE)))
                .thenReturn(cuerpo);
    }

    private static String json(int numero, String latitud, String longitud, String fecha) {
        return "{\"items\":[{\"numeroBolsin\":" + numero + ",\"latitud\":" + latitud + ",\"longitud\":" + longitud
                + ",\"fechaHoraUltimaActualizacion\":\"" + fecha + "\"}]}";
    }

    @Test
    void adaptaElJsonDeLaApiAUnaFilaDeCuatroDatos() {
        responder(101, json(101, "-31.4201", "-64.1888", "2026-03-07T12:30:00"));

        String[][] filas = adaptador.obtenerDatosLocalizacion(new Bolsin[] {bolsin(101)});

        assertThat(filas).isDeepEqualTo(new String[][] {{"101", "-31.4201", "-64.1888", "2026-03-07T12:30"}});
    }

    @Test
    void enviaElCodigoDeLaCMOrigenRecibidoAlCrearseYLaClaveDelModelo() {
        responder(101, json(101, "-31.4201", "-64.1888", "2026-03-07T12:30:00"));

        adaptador.obtenerDatosLocalizacion(new Bolsin[] {bolsin(101)});

        verify(clienteApiGps).consultar(ServicioModeloXTR4500L.RUTA,
                Map.of("numeroBolsin", 101, "codigoComisionMedicaOrigen", CM_ORIGEN), CLAVE);
    }

    @Test
    void recorreTodosLosBolsinesYOmiteElQueFallaSinCortarElRecorrido() {
        responder(101, json(101, "-31.4201", "-64.1888", "2026-03-07T12:30:00"));
        when(clienteApiGps.consultar(eq(ServicioModeloXTR4500L.RUTA),
                eq(Map.of("numeroBolsin", 111, "codigoComisionMedicaOrigen", CM_ORIGEN)), eq(CLAVE)))
                .thenThrow(new ConsultaGpsFallidaException("HTTP 404"));
        responder(102, json(102, "-32.9468", "-60.6393", "2026-03-07T12:32:15"));

        String[][] filas = adaptador.obtenerDatosLocalizacion(new Bolsin[] {bolsin(101), bolsin(111), bolsin(102)});

        assertThat(filas).hasNumberOfRows(2);
        assertThat(filas[0][0]).isEqualTo("101");
        assertThat(filas[1][0]).isEqualTo("102");
    }

    @Test
    void omiteLaLatitudFueraDeRango() {
        responder(101, json(101, "200", "-64.1888", "2026-03-07T12:30:00"));

        assertThat(adaptador.obtenerDatosLocalizacion(new Bolsin[] {bolsin(101)})).isEmpty();
    }

    @Test
    void omiteLaRespuestaConUnDatoFaltante() {
        responder(101, "{\"items\":[{\"numeroBolsin\":101,\"latitud\":-31.4,\"fechaHoraUltimaActualizacion\":\"2026-03-07T12:30\"}]}");

        assertThat(adaptador.obtenerDatosLocalizacion(new Bolsin[] {bolsin(101)})).isEmpty();
    }

    @Test
    void omiteLaRespuestaDeOtroBolsin() {
        responder(101, json(999, "-31.4201", "-64.1888", "2026-03-07T12:30:00"));

        assertThat(adaptador.obtenerDatosLocalizacion(new Bolsin[] {bolsin(101)})).isEmpty();
    }

    @Test
    void omiteUnFormatoInesperado() {
        responder(101, "{\"items\":[]}");
        responder(102, "no es json");
        responder(103, "{\"otro\":1}");

        assertThat(adaptador.obtenerDatosLocalizacion(new Bolsin[] {bolsin(101), bolsin(102), bolsin(103)})).isEmpty();
    }

    @Test
    void omiteElTiempoAgotadoYLaClaveRechazada() {
        when(clienteApiGps.consultar(anyString(), anyMap(), anyString()))
                .thenThrow(new ConsultaGpsFallidaException("tiempo de espera agotado"))
                .thenThrow(new ConsultaGpsFallidaException("HTTP 401"));

        assertThat(adaptador.obtenerDatosLocalizacion(new Bolsin[] {bolsin(101), bolsin(102)})).isEmpty();
    }

    @Test
    void cadaConsultaEmpiezaSinFilasDeLaAnterior() {
        responder(101, json(101, "-31.4201", "-64.1888", "2026-03-07T12:30:00"));
        adaptador.obtenerDatosLocalizacion(new Bolsin[] {bolsin(101)});

        assertThat(adaptador.obtenerDatosLocalizacion(new Bolsin[0])).isEmpty();
    }

    @Test
    void ignoraLosBolsinesNulosYUnaColeccionNula() {
        assertThat(adaptador.obtenerDatosLocalizacion(new Bolsin[] {null})).isEmpty();
        assertThat(adaptador.obtenerDatosLocalizacion(null)).isEmpty();
    }

    @Test
    void guardaElNumeroDeCadaBolsinRecorridoEnNroBolsines() {
        responder(101, json(101, "-31.4201", "-64.1888", "2026-03-07T12:30:00"));
        when(clienteApiGps.consultar(eq(ServicioModeloXTR4500L.RUTA),
                eq(Map.of("numeroBolsin", 111, "codigoComisionMedicaOrigen", CM_ORIGEN)), eq(CLAVE)))
                .thenThrow(new ConsultaGpsFallidaException("HTTP 404"));

        adaptador.obtenerDatosLocalizacion(new Bolsin[] {bolsin(101), bolsin(111)});

        assertThat(adaptador.nroBolsines()).containsExactly(101, 111);
        assertThat(adaptador.codigoCMOrigen()).isEqualTo(CM_ORIGEN);
    }
}
