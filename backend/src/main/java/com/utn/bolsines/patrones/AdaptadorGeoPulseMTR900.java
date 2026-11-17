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
 * <i>Adapter</i> del modelo GeoPulse MTR-900 (D-18, Anexo A.5.1 #18).
 *
 * <p>Adapta {@code fetchCargoPositions()}, que no pide código de CM y responde
 * una matriz {@code [[numero, latitud, longitud, "fechaHora"]]}. La respuesta
 * cruda se guarda como {@code String[][]}, tal como fija el diseño. Es de uso
 * único por consulta (RF-014c).</p>
 */
public class AdaptadorGeoPulseMTR900 implements IAdaptadorGPS {

    /** Operación {@code fetchCargoPositions()} de la API de la cátedra. */
    public static final String RUTA = "/api/geopulse-mtr-900/fetchCargoPositions";

    private static final Logger LOG = LoggerFactory.getLogger(AdaptadorGeoPulseMTR900.class);
    private static final ObjectMapper JSON = new ObjectMapper();

    private final String apiKey;
    private String[][] respuestaServicio;
    private String[][] datosAdaptados = new String[0][];
    /** Infraestructura HTTP (desviación P-15: no figura en el diseño). */
    private final ClienteApiGps clienteApiGps;

    public AdaptadorGeoPulseMTR900(String apiKey, ClienteApiGps clienteApiGps) {
        this.apiKey = apiKey;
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
                respuestaServicio = aMatriz(clienteApiGps.consultar(RUTA, Map.of("numeroBolsin", numero), apiKey));
            } catch (ConsultaGpsFallidaException error) {
                LOG.warn("GeoPulse MTR-900 sin ubicación para el bolsín {}: {}", numero, error.getMessage());
                continue;
            }
            int filasPrevias = datosAdaptados.length;
            adaptarDatosUbicacion();
            datosAdaptados = ValidadorUbicacion.descartarFilaAjena(datosAdaptados, filasPrevias, numero);
            if (datosAdaptados.length == filasPrevias) {
                LOG.warn("GeoPulse MTR-900 devolvió datos inválidos para el bolsín {}.", numero);
            }
        }
    }

    @Override
    public void adaptarDatosUbicacion() {
        if (respuestaServicio == null || respuestaServicio.length == 0 || respuestaServicio[0].length != 4) {
            return;
        }
        String[] valores = respuestaServicio[0];
        ValidadorUbicacion.fila(valores[0], valores[1], valores[2], valores[3])
                .ifPresent(fila -> datosAdaptados = ValidadorUbicacion.agregar(datosAdaptados, fila));
    }

    /** Convierte la matriz JSON en {@code String[][]}; un formato distinto da una matriz vacía. */
    private static String[][] aMatriz(String cuerpo) {
        try {
            JsonNode raiz = JSON.readTree(cuerpo);
            if (!raiz.isArray()) {
                return new String[0][];
            }
            String[][] matriz = new String[raiz.size()][];
            for (int i = 0; i < raiz.size(); i++) {
                JsonNode fila = raiz.get(i);
                if (!fila.isArray()) {
                    return new String[0][];
                }
                matriz[i] = new String[fila.size()];
                for (int j = 0; j < fila.size(); j++) {
                    JsonNode valor = fila.get(j);
                    matriz[i][j] = valor.isNull() ? null : valor.asText();
                }
            }
            return matriz;
        } catch (Exception formatoInvalido) {
            return new String[0][];
        }
    }
}
