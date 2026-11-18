package com.utn.bolsines.servicio;

import java.net.SocketTimeoutException;
import java.net.URI;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import com.utn.bolsines.config.GpsProperties;

/**
 * Infraestructura HTTP de la API de GPS de la cátedra (D-19, P-15).
 *
 * <p>Los adaptadores se crean con {@code new} en cada consulta (RF-014c) y no
 * reciben inyección de Spring; este bean les presta el {@link RestTemplate}
 * con el tiempo de espera configurado y la URL base. Envía la clave en el
 * encabezado {@code X-API-Key} y nunca la incluye en los mensajes de error
 * (NRF-006).</p>
 *
 * <p>Revisión 3 (D-27, P-22): los {@code ServicioModelo*} se crean con
 * {@code new} sin parámetros dentro de cada adaptador, como en el diagrama, y
 * obtienen este cliente con {@link #actual()}. El bean se registra al
 * construirse; los tests fijan un doble con {@link #usar(ClienteApiGps)}.</p>
 */
@Component
public class ClienteApiGps {

    /** Encabezado con el que la API de la cátedra recibe la clave del modelo. */
    public static final String ENCABEZADO_CLAVE = "X-API-Key";

    private static volatile ClienteApiGps actual;

    private final RestTemplate restTemplate;
    private final String urlBase;

    @Autowired
    public ClienteApiGps(RestTemplateBuilder restTemplateBuilder, GpsProperties gpsProperties) {
        this(restTemplateConTiempos(restTemplateBuilder, gpsProperties.getTimeoutMs()), gpsProperties.getUrlBase());
        usar(this);
    }

    /**
     * Cliente que usan los servicios de cada modelo.
     *
     * @throws IllegalStateException si la aplicación todavía no lo creó
     */
    public static ClienteApiGps actual() {
        ClienteApiGps cliente = actual;
        if (cliente == null) {
            throw new IllegalStateException("El cliente de la API de GPS no está disponible.");
        }
        return cliente;
    }

    /** Cliente registrado, o {@code null} si no hay ninguno; para que los tests lo restauren. */
    public static ClienteApiGps actualONulo() {
        return actual;
    }

    /** Registra el cliente que usarán los servicios (el bean al crearse, o un doble en los tests). */
    public static void usar(ClienteApiGps cliente) {
        actual = cliente;
    }

    /** Constructor para tests: recibe el cliente HTTP simulado. */
    ClienteApiGps(RestTemplate restTemplate, String urlBase) {
        this.restTemplate = Objects.requireNonNull(restTemplate, "El cliente HTTP es obligatorio.");
        this.urlBase = Objects.requireNonNull(urlBase, "La URL base del GPS es obligatoria.");
    }

    /**
     * Ejecuta un {@code GET} contra la API y devuelve el cuerpo tal como llega.
     *
     * @throws ConsultaGpsFallidaException si la API responde con error, no
     *         responde a tiempo, no acepta la conexión o devuelve un cuerpo vacío
     */
    public String consultar(String ruta, Map<String, Object> parametros, String apiKey) {
        URI uri = uri(ruta, parametros);
        HttpHeaders encabezados = new HttpHeaders();
        encabezados.set(ENCABEZADO_CLAVE, apiKey);
        try {
            ResponseEntity<String> respuesta = restTemplate.exchange(uri, HttpMethod.GET,
                    new HttpEntity<>(encabezados), String.class);
            String cuerpo = respuesta.getBody();
            if (cuerpo == null || cuerpo.isBlank()) {
                throw new ConsultaGpsFallidaException("respuesta vacía de " + ruta);
            }
            return cuerpo;
        } catch (RestClientResponseException error) {
            throw new ConsultaGpsFallidaException("HTTP " + error.getStatusCode().value() + " en " + ruta);
        } catch (ResourceAccessException error) {
            throw new ConsultaGpsFallidaException(esTiempoAgotado(error)
                    ? "tiempo de espera agotado en " + ruta
                    : "sin conexión con la API de GPS en " + ruta);
        } catch (RestClientException error) {
            throw new ConsultaGpsFallidaException("error de la API de GPS en " + ruta);
        }
    }

    private URI uri(String ruta, Map<String, Object> parametros) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(urlBase).path(ruta);
        parametros.forEach((nombre, valor) -> builder.queryParam(nombre, valor == null ? "" : valor));
        return builder.build().encode().toUri();
    }

    private static boolean esTiempoAgotado(Throwable error) {
        for (Throwable causa = error; causa != null; causa = causa.getCause()) {
            if (causa instanceof SocketTimeoutException) {
                return true;
            }
            String mensaje = causa.getMessage();
            if (mensaje != null && mensaje.toLowerCase(Locale.ROOT).contains("timed out")) {
                return true;
            }
        }
        return false;
    }

    private static RestTemplate restTemplateConTiempos(RestTemplateBuilder builder, long tiempoEsperaMs) {
        Duration tiempo = Duration.ofMillis(Math.max(1, tiempoEsperaMs));
        return builder.setConnectTimeout(tiempo).setReadTimeout(tiempo).build();
    }

    /** La consulta de un bolsín no obtuvo respuesta utilizable (RF-017). */
    public static class ConsultaGpsFallidaException extends RuntimeException {

        private static final long serialVersionUID = 1L;

        public ConsultaGpsFallidaException(String mensaje) {
            super(mensaje);
        }
    }
}
