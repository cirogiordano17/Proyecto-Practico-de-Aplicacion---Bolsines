package com.utn.bolsines.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.net.SocketTimeoutException;
import java.net.URI;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Comportamiento de la única implementación de {@code InterfazGPS} (RF-014 a
 * RF-017, CL-007, CL-008, D-15, P-1).
 *
 * <p>Sin Spring: el cliente HTTP se simula con Mockito y se verifica sobre los
 * argumentos capturados qué parámetros viajan en cada modelo.</p>
 */
@ExtendWith(MockitoExtension.class)
class GpsTrackerClientTest {

    private static final String URL_BASE = "http://localhost:8080/api/simulador/gps";
    private static final String CLAVE = "demo";
    private static final LocalDateTime ACTUALIZACION = LocalDateTime.of(2026, 11, 15, 10, 5);
    private static final String FECHA = "2026-11-15T10:05:00";

    @Mock
    private RestTemplate restTemplate;

    private GpsTrackerClient cliente;

    @BeforeEach
    void crearCliente() {
        cliente = new GpsTrackerClient(restTemplate, URL_BASE, CLAVE);
    }

    @Test
    void normalizaElJsonDeXtr4500lConElCodigoDeCMOrigen() {
        cuandoResponde("{\"numeroBolsin\":1001,\"latitud\":-34.60,\"longitud\":-58.38,"
                + "\"fechaHoraActualizacion\":\"" + FECHA + "\"}");

        InterfazGPS.Ubicacion ubicacion = ubicacion(cliente.obtenerDatosLocalizacion(1001, "CMC", "CMJ1"));

        assertEquals(1001, ubicacion.numeroBolsin());
        assertEquals(-34.60, ubicacion.latitud(), 0.0001);
        assertEquals(-58.38, ubicacion.longitud(), 0.0001);
        assertEquals(ACTUALIZACION, ubicacion.fechaHoraActualizacion());

        MultiValueMap<String, String> parametros = parametrosEnviados();
        assertEquals("/api/simulador/gps/xtr-4500l/bolsin-location", rutaEnviada());
        assertEquals(CLAVE, parametros.getFirst("apiKey"));
        assertEquals("1001", parametros.getFirst("numeroBolsin"));
        assertEquals("CMC", parametros.getFirst("codigoCmOrigen"));
        assertFalse(parametros.containsKey("codigoCmDestino"), "XTR-4500L no recibe la CM destino");
    }

    @Test
    void normalizaLaCadenaSeparadaPorComasDeNavTrackConElCodigoDeCMDestino() {
        cuandoResponde("1002,-34.61,-58.39," + FECHA);

        InterfazGPS.Ubicacion ubicacion = ubicacion(cliente.obtenerDatosLocalizacion(1002, "CMC", "CMJ2"));

        assertEquals(1002, ubicacion.numeroBolsin());
        assertEquals(-34.61, ubicacion.latitud(), 0.0001);
        assertEquals(-58.39, ubicacion.longitud(), 0.0001);
        assertEquals(ACTUALIZACION, ubicacion.fechaHoraActualizacion());

        MultiValueMap<String, String> parametros = parametrosEnviados();
        assertEquals("/api/simulador/gps/navtrack-qx-7a/tracking-data", rutaEnviada());
        assertEquals(CLAVE, parametros.getFirst("apiKey"));
        assertEquals("1002", parametros.getFirst("numeroBolsin"));
        assertEquals("CMJ2", parametros.getFirst("codigoCmDestino"));
        assertFalse(parametros.containsKey("codigoCmOrigen"), "NavTrack QX-7A no recibe la CM origen");
    }

    @Test
    void normalizaLaMatrizDeGeoPulseSinCodigoDeCM() {
        cuandoResponde("[[1003,-34.62,-58.37,\"" + FECHA + "\"]]");

        InterfazGPS.Ubicacion ubicacion = ubicacion(cliente.obtenerDatosLocalizacion(1003, "CMC", "CMJ2"));

        assertEquals(1003, ubicacion.numeroBolsin());
        assertEquals(-34.62, ubicacion.latitud(), 0.0001);
        assertEquals(-58.37, ubicacion.longitud(), 0.0001);
        assertEquals(ACTUALIZACION, ubicacion.fechaHoraActualizacion());

        MultiValueMap<String, String> parametros = parametrosEnviados();
        assertEquals("/api/simulador/gps/geopulse-mtr-900/cargo-positions", rutaEnviada());
        assertEquals(CLAVE, parametros.getFirst("apiKey"));
        assertEquals("1003", parametros.getFirst("numeroBolsin"));
        assertFalse(parametros.containsKey("codigoCmOrigen"), "GeoPulse MTR-900 no recibe CM");
        assertFalse(parametros.containsKey("codigoCmDestino"), "GeoPulse MTR-900 no recibe CM");
    }

    @Test
    void losNumeros1004Y1005TambienUsanXtr() {
        cuandoResponde("{\"numeroBolsin\":1004,\"latitud\":-34.60,\"longitud\":-58.38,"
                + "\"fechaHoraActualizacion\":\"" + FECHA + "\"}");

        ubicacion(cliente.obtenerDatosLocalizacion(1004, "CMC", "CMJ1"));

        assertEquals("/api/simulador/gps/xtr-4500l/bolsin-location", rutaEnviada());
    }

    @Test
    void descartaUnaLatitudFueraDeRango() {
        cuandoResponde("{\"numeroBolsin\":1001,\"latitud\":200,\"longitud\":-58.38,"
                + "\"fechaHoraActualizacion\":\"" + FECHA + "\"}");

        assertSinUbicacion(cliente.obtenerDatosLocalizacion(1001, "CMC", "CMJ1"),
                InterfazGPS.Motivo.DATOS_INVALIDOS);
    }

    @Test
    void descartaUnaLongitudFueraDeRango() {
        cuandoResponde("[[1003,-34.62,500,\"" + FECHA + "\"]]");

        assertSinUbicacion(cliente.obtenerDatosLocalizacion(1003, "CMC", "CMJ1"),
                InterfazGPS.Motivo.DATOS_INVALIDOS);
    }

    @Test
    void descartaUnaRespuestaConDatosIncompletos() {
        cuandoResponde("{\"numeroBolsin\":1001,\"latitud\":-34.60,"
                + "\"fechaHoraActualizacion\":\"" + FECHA + "\"}");

        assertSinUbicacion(cliente.obtenerDatosLocalizacion(1001, "CMC", "CMJ1"),
                InterfazGPS.Motivo.DATOS_INVALIDOS);
    }

    @Test
    void descartaLosCamposNoNumericosDeLaCadena() {
        cuandoResponde("1002,abc,-58.39," + FECHA);

        assertSinUbicacion(cliente.obtenerDatosLocalizacion(1002, "CMC", "CMJ2"),
                InterfazGPS.Motivo.DATOS_INVALIDOS);
    }

    @Test
    void descartaUnaRespuestaQueNoSePuedeInterpretar() {
        cuandoResponde("<html>error del proxy</html>");

        assertSinUbicacion(cliente.obtenerDatosLocalizacion(1001, "CMC", "CMJ1"),
                InterfazGPS.Motivo.SIN_DATOS);
    }

    @Test
    void descartaLaMatrizVacia() {
        cuandoResponde("[]");

        assertSinUbicacion(cliente.obtenerDatosLocalizacion(1003, "CMC", "CMJ1"),
                InterfazGPS.Motivo.SIN_DATOS);
    }

    @Test
    void informaTiempoAgotadoCuandoVenceElTiempoDeEspera() {
        when(restTemplate.getForObject(any(URI.class), eq(String.class)))
                .thenThrow(new ResourceAccessException("Read timed out",
                        new SocketTimeoutException("Read timed out")));

        assertSinUbicacion(cliente.obtenerDatosLocalizacion(1001, "CMC", "CMJ1"),
                InterfazGPS.Motivo.TIEMPO_AGOTADO);
    }

    @Test
    void informaSinDatosCuandoElSimuladorDevuelveUnError() {
        when(restTemplate.getForObject(any(URI.class), eq(String.class)))
                .thenThrow(new HttpServerErrorException(HttpStatus.INTERNAL_SERVER_ERROR));

        assertSinUbicacion(cliente.obtenerDatosLocalizacion(1001, "CMC", "CMJ1"),
                InterfazGPS.Motivo.SIN_DATOS);
    }

    @Test
    void unNumeroSinModeloAsignadoNoConsultaElGps() {
        assertSinUbicacion(cliente.obtenerDatosLocalizacion(2000, "CMC", "CMJ1"),
                InterfazGPS.Motivo.MODELO_DESCONOCIDO);

        verifyNoInteractions(restTemplate);
    }

    private void cuandoResponde(String cuerpo) {
        when(restTemplate.getForObject(any(URI.class), eq(String.class))).thenReturn(cuerpo);
    }

    private MultiValueMap<String, String> parametrosEnviados() {
        return UriComponentsBuilder.fromUri(uriEnviada()).build().getQueryParams();
    }

    private String rutaEnviada() {
        return uriEnviada().getPath();
    }

    private URI uriEnviada() {
        ArgumentCaptor<URI> captor = ArgumentCaptor.forClass(URI.class);
        verify(restTemplate).getForObject(captor.capture(), eq(String.class));
        return captor.getValue();
    }

    private static InterfazGPS.Ubicacion ubicacion(InterfazGPS.ResultadoLocalizacion resultado) {
        return assertInstanceOf(InterfazGPS.Ubicacion.class, resultado,
                "se esperaba una ubicación y llegó " + resultado);
    }

    private static void assertSinUbicacion(InterfazGPS.ResultadoLocalizacion resultado,
                                           InterfazGPS.Motivo motivo) {
        InterfazGPS.SinUbicacion sinUbicacion = assertInstanceOf(InterfazGPS.SinUbicacion.class, resultado,
                "se esperaba sin ubicación y llegó " + resultado);
        assertEquals(motivo, sinUbicacion.motivo());
    }
}
