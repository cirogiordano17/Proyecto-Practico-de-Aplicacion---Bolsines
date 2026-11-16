package com.utn.bolsines.api;

import com.utn.bolsines.api.dto.FalloGpsRequest;
import com.utn.bolsines.api.dto.FalloGpsRequest.Modo;
import com.utn.bolsines.repositorio.BolsinRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Simulador REST del GPS Tracker del ERS (RF-014 a RF-017, RF-046; D-4).
 *
 * <p>Expone las tres operaciones del ERS con su formato de respuesta real y un
 * interruptor de fallos para demostrar A3, bajo el prefijo
 * {@code /simulador/gps} (el contexto del servidor es {@code /api}):</p>
 *
 * <ul>
 *   <li>{@code GET /simulador/gps/xtr-4500l/bolsin-location?apiKey=&numeroBolsin=&codigoCmOrigen=}
 *       → JSON en texto con número, latitud, longitud y última actualización.<br>
 *       {@code 401 API_KEY_INVALIDA}, {@code 404 SIN_DATOS},
 *       {@code 500 ERROR_GPS}.</li>
 *   <li>{@code GET /simulador/gps/navtrack-qx-7a/tracking-data?apiKey=&numeroBolsin=&codigoCmDestino=}
 *       → {@code text/plain} con {@code numero,latitud,longitud,fechaHora}. Mismos
 *       errores.</li>
 *   <li>{@code GET /simulador/gps/geopulse-mtr-900/cargo-positions?apiKey=&numeroBolsin=}
 *       → matriz JSON {@code [[numero,latitud,longitud,"fechaHora"]]}. Sin código
 *       de CM. Mismos errores.</li>
 *   <li>{@code PUT /simulador/gps/fallos} con {@code {"modo": "...", "numeroBolsin": 1004}}
 *       y {@code GET /simulador/gps/fallos} → estado vigente
 *       {@code {"modo": "NINGUNO", "numeroBolsin": null}}.</li>
 * </ul>
 *
 * <p>Las coordenadas son deterministas a partir del número de bolsín sobre una
 * base fija de CABA con un desplazamiento acotado (P-2), sin persistir latitud
 * ni longitud en las comisiones médicas. La última actualización sale del bean
 * {@link Clock} del dominio, nunca de la hora local del servidor. El
 * interruptor de fallos vive en memoria y arranca en {@code NINGUNO}.</p>
 */
@RestController
@RequestMapping("/simulador/gps")
public class SimuladorGpsController {

    private static final double LATITUD_BASE_CABA = -34.6037;
    private static final double LONGITUD_BASE_CABA = -58.3816;
    private static final double PASO_COORDENADA = 0.001;
    private static final int DESPLAZAMIENTO_MAXIMO = 50;
    private static final DateTimeFormatter FORMATO_FECHA_HORA = DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss");

    private final BolsinRepository bolsinRepository;
    private final Clock clock;
    private final String apiKey;
    private final AtomicReference<FalloGps> fallo = new AtomicReference<>(new FalloGps(Modo.NINGUNO, null));

    public SimuladorGpsController(BolsinRepository bolsinRepository, Clock clock,
                                  @Value("${app.gps.api-key:demo}") String apiKey) {
        this.bolsinRepository = bolsinRepository;
        this.clock = clock;
        this.apiKey = apiKey;
    }

    /** {@code XTR-4500L.getBolsinLocation()}: JSON en texto. */
    @GetMapping(path = "/xtr-4500l/bolsin-location", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> getBolsinLocation(@RequestParam String apiKey, @RequestParam int numeroBolsin,
                                               @RequestParam String codigoCmOrigen) {
        return responder(apiKey, numeroBolsin, ubicacion -> {
            Map<String, Object> cuerpo = new LinkedHashMap<>();
            cuerpo.put("numeroBolsin", ubicacion.numeroBolsin());
            cuerpo.put("latitud", ubicacion.latitud());
            cuerpo.put("longitud", ubicacion.longitud());
            cuerpo.put("fechaHoraActualizacion", ubicacion.fechaHora());
            return ResponseEntity.ok(cuerpo);
        });
    }

    /** {@code NavTrack QX-7A.retrieveTrackingData()}: ítems separados por comas. */
    @GetMapping(path = "/navtrack-qx-7a/tracking-data", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<?> retrieveTrackingData(@RequestParam String apiKey, @RequestParam int numeroBolsin,
                                                  @RequestParam String codigoCmDestino) {
        return responder(apiKey, numeroBolsin, ubicacion -> ResponseEntity.ok(
                ubicacion.numeroBolsin() + "," + ubicacion.latitud() + "," + ubicacion.longitud() + ","
                        + ubicacion.fechaHora()));
    }

    /** {@code GeoPulse MTR-900.fetchCargoPositions()}: matriz de valores. */
    @GetMapping(path = "/geopulse-mtr-900/cargo-positions", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> fetchCargoPositions(@RequestParam String apiKey, @RequestParam int numeroBolsin) {
        return responder(apiKey, numeroBolsin, ubicacion -> ResponseEntity.ok(
                List.<Object>of(List.<Object>of(ubicacion.numeroBolsin(), ubicacion.latitud(),
                        ubicacion.longitud(), ubicacion.fechaHora()))));
    }

    /** Interruptor de fallos (RF-046): fija el modo vigente y lo devuelve. */
    @PutMapping(path = "/fallos", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> configurarFallo(@RequestBody FalloGpsRequest solicitud) {
        Modo modo = solicitud.modo() == null ? Modo.NINGUNO : solicitud.modo();
        if (modo == Modo.UN_BOLSIN && solicitud.numeroBolsin() == null) {
            return error(HttpStatus.BAD_REQUEST, "SOLICITUD_INVALIDA",
                    "El modo UN_BOLSIN exige el número de bolsín afectado.");
        }
        fallo.set(new FalloGps(modo, modo == Modo.UN_BOLSIN ? solicitud.numeroBolsin() : null));
        return ResponseEntity.ok(estadoFallo());
    }

    /** Estado vigente del interruptor de fallos. */
    @GetMapping(path = "/fallos", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> estadoFallo() {
        Map<String, Object> estado = new LinkedHashMap<>();
        estado.put("modo", fallo.get().modo().name());
        estado.put("numeroBolsin", fallo.get().numeroBolsin());
        return estado;
    }

    private ResponseEntity<?> responder(String apiKeyRecibida, int numeroBolsin,
                                        Function<UbicacionSimulada, ResponseEntity<?>> respuesta) {
        ResponseEntity<?> rechazo = validar(apiKeyRecibida, numeroBolsin);
        if (rechazo != null) {
            return rechazo;
        }
        return respuesta.apply(ubicacion(numeroBolsin));
    }

    /** 401 por clave inválida, 404 por bolsín inexistente y 500 con el fallo forzado. */
    private ResponseEntity<?> validar(String apiKeyRecibida, int numeroBolsin) {
        if (!apiKey.equals(apiKeyRecibida)) {
            return error(HttpStatus.UNAUTHORIZED, "API_KEY_INVALIDA", "La clave de API del GPS no es válida.");
        }
        if (bolsinRepository.findByNumeroBolsin(numeroBolsin).isEmpty()) {
            return error(HttpStatus.NOT_FOUND, "SIN_DATOS",
                    "El GPS no tiene datos del bolsín " + numeroBolsin + ".");
        }
        if (fallo.get().afecta(numeroBolsin)) {
            return error(HttpStatus.INTERNAL_SERVER_ERROR, "ERROR_GPS", "Fallo simulado del GPS Tracker.");
        }
        return null;
    }

    private static ResponseEntity<Map<String, Object>> error(HttpStatus estado, String codigo, String mensaje) {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("codigo", codigo);
        cuerpo.put("mensaje", mensaje);
        cuerpo.put("detalles", List.of());
        return ResponseEntity.status(estado).body(cuerpo);
    }

    /**
     * Coordenadas deterministas a partir del número de bolsín sobre CABA, con
     * un desplazamiento acotado a ±0,05° (P-2).
     */
    private UbicacionSimulada ubicacion(int numeroBolsin) {
        int desplazamientoLatitud = Math.floorMod(numeroBolsin, 101) - DESPLAZAMIENTO_MAXIMO;
        int desplazamientoLongitud = Math.floorMod(numeroBolsin * 31, 101) - DESPLAZAMIENTO_MAXIMO;
        LocalDateTime fechaHora = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
        return new UbicacionSimulada(
                numeroBolsin,
                redondear(LATITUD_BASE_CABA + desplazamientoLatitud * PASO_COORDENADA),
                redondear(LONGITUD_BASE_CABA + desplazamientoLongitud * PASO_COORDENADA),
                FORMATO_FECHA_HORA.format(fechaHora));
    }

    private static double redondear(double valor) {
        return Math.round(valor * 10_000.0) / 10_000.0;
    }

    /** Datos de una respuesta del simulador. */
    private record UbicacionSimulada(int numeroBolsin, double latitud, double longitud, String fechaHora) {
    }

    /** Modo del interruptor y, si corresponde, el bolsín afectado. */
    private record FalloGps(Modo modo, Integer numeroBolsin) {

        boolean afecta(int numero) {
            return modo == Modo.TODOS
                    || (modo == Modo.UN_BOLSIN && numeroBolsin != null && numeroBolsin == numero);
        }
    }
}
