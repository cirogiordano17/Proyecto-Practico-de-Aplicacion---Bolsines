package com.utn.bolsines.patrones;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.utn.bolsines.modelo.Bolsin;
import com.utn.bolsines.servicio.ClienteApiGps;
import com.utn.bolsines.servicio.ClienteApiGps.ConsultaGpsFallidaException;

/**
 * <i>Adapter</i> del modelo XTR-4500L (D-18, Anexo A.5.1 #16).
 *
 * <p>Adapta {@code getBolsinLocation()}, que responde JSON
 * {@code {"items":[{numeroBolsin, latitud, longitud, fechaHoraUltimaActualizacion}]}}
 * y exige el código de la CM origen. Ese código es el de la CM del usuario
 * logueado y se recibe una sola vez, al crearse el adaptador. Es de uso único
 * por consulta (RF-014c).</p>
 */
public class AdaptadorXTR4500L implements IAdaptadorGPS {

    /** Operación {@code getBolsinLocation()} de la API de la cátedra. */
    public static final String RUTA = "/api/xtr-4500l/getBolsinLocation";

    private static final Logger LOG = LoggerFactory.getLogger(AdaptadorXTR4500L.class);
    private static final ObjectMapper JSON = new ObjectMapper();

    private final String apiKey;
    private final String codigoCM;
    private String respuestaServicio;
    private String[][] datosAdaptados = new String[0][];
    /** Infraestructura HTTP (desviación P-15: no figura en el diseño). */
    private final ClienteApiGps clienteApiGps;

    public AdaptadorXTR4500L(String apiKey, String codigoCM, ClienteApiGps clienteApiGps) {
        this.apiKey = apiKey;
        this.codigoCM = codigoCM;
        this.clienteApiGps = clienteApiGps;
    }

    @Override
    public String[][] obtenerDatosLocalizacion(Bolsin[] bolsines) {
        datosAdaptados = new String[0][];
        solicitarDatosUbicacionBolsin(bolsines);
        return datosAdaptados;
    }

    @Override
    public void solicitarDatosUbicacionBolsin(Bolsin[] bolsines) {
        if (bolsines == null) {
            return;
        }
        for (Bolsin bolsin : bolsines) {
            if (bolsin == null) {
                continue;
            }
            int numero = bolsin.getNumeroBolsin();
            try {
                respuestaServicio = clienteApiGps.consultar(RUTA,
                        Map.of("numeroBolsin", numero, "codigoComisionMedicaOrigen", codigoCM), apiKey);
            } catch (ConsultaGpsFallidaException error) {
                LOG.warn("XTR-4500L sin ubicación para el bolsín {}: {}", numero, error.getMessage());
                continue;
            }
            int filasPrevias = datosAdaptados.length;
            adaptarDatosUbicacion();
            datosAdaptados = ValidadorUbicacion.descartarFilaAjena(datosAdaptados, filasPrevias, numero);
            if (datosAdaptados.length == filasPrevias) {
                LOG.warn("XTR-4500L devolvió datos inválidos para el bolsín {}.", numero);
            }
        }
    }

    @Override
    public void adaptarDatosUbicacion() {
        JsonNode item = primerItem(respuestaServicio);
        if (item == null) {
            return;
        }
        ValidadorUbicacion.fila(texto(item, "numeroBolsin"), texto(item, "latitud"), texto(item, "longitud"),
                        texto(item, "fechaHoraUltimaActualizacion"))
                .ifPresent(fila -> datosAdaptados = ValidadorUbicacion.agregar(datosAdaptados, fila));
    }

    private static JsonNode primerItem(String respuesta) {
        try {
            JsonNode items = JSON.readTree(respuesta).path("items");
            return items.isArray() && !items.isEmpty() ? items.get(0) : null;
        } catch (Exception formatoInvalido) {
            return null;
        }
    }

    private static String texto(JsonNode nodo, String campo) {
        JsonNode valor = nodo.get(campo);
        return valor == null || valor.isNull() ? null : valor.asText();
    }
}
