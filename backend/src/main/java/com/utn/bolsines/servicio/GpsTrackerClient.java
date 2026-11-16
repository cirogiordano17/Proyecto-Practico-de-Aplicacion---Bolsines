package com.utn.bolsines.servicio;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Única implementación de {@link InterfazGPS} en la v1 (D-15, RF-014 a RF-017).
 *
 * <p>Resuelve el modelo de GPS Tracker del bolsín con la regla determinista
 * <strong>P-1</strong>, derivada de su número, y con {@code if/else} invoca la
 * operación del ERS que corresponde, siempre con la clave de API configurada en
 * {@code app.gps.api-key} (que en producción se define con la variable de
 * entorno {@code GPS_API_KEY}):</p>
 *
 * <ul>
 *   <li>1001, 1004 y 1005 → {@code XTR-4500L.getBolsinLocation()}: clave +
 *       número de bolsín + código de CM <strong>origen</strong>. Responde JSON
 *       en texto.</li>
 *   <li>1002 → {@code NavTrack QX-7A.retrieveTrackingData()}: clave + número +
 *       código de CM <strong>destino</strong>. Responde una cadena de ítems
 *       separados por comas.</li>
 *   <li>1003 → {@code GeoPulse MTR-900.fetchCargoPositions()}: clave + número,
 *       <strong>sin</strong> código de CM. Responde una matriz de valores.</li>
 * </ul>
 *
 * <p>Un número sin modelo asignado no consulta el GPS y devuelve
 * {@link Motivo#MODELO_DESCONOCIDO}. Los tres formatos se normalizan a una
 * {@link Ubicacion} de cuatro datos (RF-015) y se validan de forma defensiva:
 * latitud fuera de [-90, 90], longitud fuera de [-180, 180], datos incompletos
 * o no numéricos se descartan como {@link Motivo#DATOS_INVALIDOS} (RF-017,
 * CL-007). Si el GPS no responde dentro de {@code app.gps.timeout-ms} el
 * bolsín queda {@link Motivo#TIEMPO_AGOTADO} (CL-008) y, ante cualquier otro
 * fallo de integración, {@link Motivo#SIN_DATOS}. Nunca se propaga la excepción
 * al gestor: RF-037 a RF-039 y NRF-002 exigen un resultado parcial.</p>
 *
 * <p>El cliente HTTP se inyecta por constructor: la aplicación usa
 * {@link RestTemplateBuilder} para configurar los tiempos de espera y los tests
 * pasan un {@link RestTemplate} simulado.</p>
 */
@Component
public class GpsTrackerClient implements InterfazGPS {

    private static final String RUTA_XTR = "/xtr-4500l/bolsin-location";
    private static final String RUTA_NAVTRACK = "/navtrack-qx-7a/tracking-data";
    private static final String RUTA_GEOPULSE = "/geopulse-mtr-900/cargo-positions";

    private final RestTemplate restTemplate;
    private final String urlBase;
    private final String apiKey;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Constructor de la aplicación: arma el {@link RestTemplate} con el tiempo
     * de espera configurado.
     */
    @Autowired
    public GpsTrackerClient(
            RestTemplateBuilder restTemplateBuilder,
            @Value("${app.gps.url-base:http://localhost:8080/api/simulador/gps}") String urlBase,
            @Value("${app.gps.api-key:demo}") String apiKey,
            @Value("${app.gps.timeout-ms:3000}") long tiempoEsperaMs) {
        this(restTemplateConTiempos(restTemplateBuilder, tiempoEsperaMs), urlBase, apiKey);
    }

    /** Constructor para tests: recibe el cliente HTTP simulado. */
    GpsTrackerClient(RestTemplate restTemplate, String urlBase, String apiKey) {
        this.restTemplate = Objects.requireNonNull(restTemplate, "El cliente HTTP es obligatorio.");
        this.urlBase = Objects.requireNonNull(urlBase, "La URL base del GPS es obligatoria.");
        this.apiKey = Objects.requireNonNull(apiKey, "La clave de API del GPS es obligatoria.");
    }

    @Override
    public ResultadoLocalizacion obtenerDatosLocalizacion(int numeroBolsin, String codigoCMOrigen,
                                                          String codigoCMDestino) {
        return switch (ModeloGps.de(numeroBolsin)) {
            case XTR_4500L -> consultarXtr(numeroBolsin, codigoCMOrigen);
            case NAVTRACK_QX_7A -> consultarNavTrack(numeroBolsin, codigoCMDestino);
            case GEOPULSE_MTR_900 -> consultarGeoPulse(numeroBolsin);
            case DESCONOCIDO -> new SinUbicacion(numeroBolsin, Motivo.MODELO_DESCONOCIDO);
        };
    }

    private ResultadoLocalizacion consultarXtr(int numeroBolsin, String codigoCMOrigen) {
        Respuesta respuesta = pedir(uri(RUTA_XTR, numeroBolsin, "codigoCmOrigen", codigoCMOrigen));
        if (respuesta.motivo() != null) {
            return new SinUbicacion(numeroBolsin, respuesta.motivo());
        }
        Map<String, Object> json = leerObjeto(respuesta.cuerpo());
        if (json == null) {
            return new SinUbicacion(numeroBolsin, Motivo.SIN_DATOS);
        }
        return construir(numeroBolsin, json.get("numeroBolsin"), json.get("latitud"), json.get("longitud"),
                json.get("fechaHoraActualizacion"));
    }

    private ResultadoLocalizacion consultarNavTrack(int numeroBolsin, String codigoCMDestino) {
        Respuesta respuesta = pedir(uri(RUTA_NAVTRACK, numeroBolsin, "codigoCmDestino", codigoCMDestino));
        if (respuesta.motivo() != null) {
            return new SinUbicacion(numeroBolsin, respuesta.motivo());
        }
        String cuerpo = respuesta.cuerpo();
        if (cuerpo.isBlank()) {
            return new SinUbicacion(numeroBolsin, Motivo.SIN_DATOS);
        }
        String[] items = cuerpo.split(",", -1);
        if (items.length < 4) {
            return new SinUbicacion(numeroBolsin, Motivo.DATOS_INVALIDOS);
        }
        return construir(numeroBolsin, items[0].trim(), items[1].trim(), items[2].trim(), items[3].trim());
    }

    private ResultadoLocalizacion consultarGeoPulse(int numeroBolsin) {
        Respuesta respuesta = pedir(uri(RUTA_GEOPULSE, numeroBolsin, null, null));
        if (respuesta.motivo() != null) {
            return new SinUbicacion(numeroBolsin, respuesta.motivo());
        }
        List<List<Object>> matriz = leerMatriz(respuesta.cuerpo());
        if (matriz == null || matriz.isEmpty()) {
            return new SinUbicacion(numeroBolsin, Motivo.SIN_DATOS);
        }
        List<Object> fila = matriz.get(0);
        if (fila == null || fila.size() < 4) {
            return new SinUbicacion(numeroBolsin, Motivo.DATOS_INVALIDOS);
        }
        return construir(numeroBolsin, fila.get(0), fila.get(1), fila.get(2), fila.get(3));
    }

    /**
     * Normaliza y valida los cuatro datos de la ubicación (RF-015, RF-017,
     * CL-007). Descarta cualquier respuesta con datos faltantes, no numéricos o
     * fuera de rango.
     */
    private ResultadoLocalizacion construir(int numeroSolicitado, Object numero, Object latitud, Object longitud,
                                            Object fechaHora) {
        Integer numeroInformado = aEntero(numero);
        Double latitudInformada = aDecimal(latitud);
        Double longitudInformada = aDecimal(longitud);
        LocalDateTime fechaHoraInformada = aFechaHora(fechaHora);
        if (numeroInformado == null || latitudInformada == null || longitudInformada == null
                || fechaHoraInformada == null) {
            return new SinUbicacion(numeroSolicitado, Motivo.DATOS_INVALIDOS);
        }
        if (latitudInformada < -90 || latitudInformada > 90
                || longitudInformada < -180 || longitudInformada > 180) {
            return new SinUbicacion(numeroSolicitado, Motivo.DATOS_INVALIDOS);
        }
        return new Ubicacion(numeroInformado, latitudInformada, longitudInformada, fechaHoraInformada);
    }

    /** Ejecuta el GET y traduce los fallos de integración a un motivo de A3. */
    private Respuesta pedir(URI uri) {
        try {
            String cuerpo = restTemplate.getForObject(uri, String.class);
            return cuerpo == null ? new Respuesta(null, Motivo.SIN_DATOS) : new Respuesta(cuerpo, null);
        } catch (ResourceAccessException error) {
            return new Respuesta(null, esTiempoAgotado(error) ? Motivo.TIEMPO_AGOTADO : Motivo.SIN_DATOS);
        } catch (RestClientException error) {
            return new Respuesta(null, Motivo.SIN_DATOS);
        }
    }

    private URI uri(String ruta, int numeroBolsin, String parametroCM, String codigoCM) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(urlBase)
                .path(ruta)
                .queryParam("apiKey", apiKey)
                .queryParam("numeroBolsin", numeroBolsin);
        if (parametroCM != null) {
            builder.queryParam(parametroCM, codigoCM == null ? "" : codigoCM);
        }
        return builder.build().encode().toUri();
    }

    private Map<String, Object> leerObjeto(String cuerpo) {
        if (cuerpo == null || cuerpo.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(cuerpo, new TypeReference<Map<String, Object>>() { });
        } catch (Exception error) {
            return null;
        }
    }

    private List<List<Object>> leerMatriz(String cuerpo) {
        if (cuerpo == null || cuerpo.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(cuerpo, new TypeReference<List<List<Object>>>() { });
        } catch (Exception error) {
            return null;
        }
    }

    private static Integer aEntero(Object valor) {
        if (valor instanceof Number numero) {
            double decimal = numero.doubleValue();
            if (decimal != Math.rint(decimal)) {
                return null;
            }
            return (int) decimal;
        }
        if (valor instanceof String texto && !texto.isBlank()) {
            try {
                return Integer.valueOf(texto.trim());
            } catch (NumberFormatException error) {
                return null;
            }
        }
        return null;
    }

    private static Double aDecimal(Object valor) {
        if (valor instanceof Number numero) {
            double decimal = numero.doubleValue();
            return Double.isFinite(decimal) ? decimal : null;
        }
        if (valor instanceof String texto && !texto.isBlank()) {
            try {
                double decimal = Double.parseDouble(texto.trim());
                return Double.isFinite(decimal) ? decimal : null;
            } catch (NumberFormatException error) {
                return null;
            }
        }
        return null;
    }

    private static LocalDateTime aFechaHora(Object valor) {
        if (valor instanceof LocalDateTime fechaHora) {
            return fechaHora;
        }
        if (valor instanceof String texto && !texto.isBlank()) {
            try {
                return LocalDateTime.parse(texto.trim());
            } catch (DateTimeParseException error) {
                return null;
            }
        }
        return null;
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

    /** Cuerpo recibido del GPS o el motivo por el que no llegó. */
    private record Respuesta(String cuerpo, Motivo motivo) {
    }

    /**
     * Modelo de GPS Tracker del bolsín según la regla P-1 (derivada del número,
     * sin un atributo nuevo en la entidad).
     */
    private enum ModeloGps {
        XTR_4500L,
        NAVTRACK_QX_7A,
        GEOPULSE_MTR_900,
        DESCONOCIDO;

        static ModeloGps de(int numeroBolsin) {
            return switch (numeroBolsin) {
                case 1001, 1004, 1005 -> XTR_4500L;
                case 1002 -> NAVTRACK_QX_7A;
                case 1003 -> GEOPULSE_MTR_900;
                default -> DESCONOCIDO;
            };
        }
    }
}
