package com.utn.bolsines.servicio;

import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Servicio externo del modelo GeoPulse MTR-900 ({@code ServicioModeloGeoPulseMTR900}
 * de la 2da entrega, D-27). Expone la operación {@code fetchCargoPositions()}
 * con el nombre del endpoint de la ERS y devuelve la matriz como
 * {@code String[][]}, que es el tipo del diagrama; la llamada HTTP a la API de
 * la cátedra es infraestructura no modelada ({@link ClienteApiGps}).
 */
public class ServicioModeloGeoPulseMTR900 {

    /** Ruta de {@code fetchCargoPositions()} en la API de la cátedra. */
    public static final String RUTA = "/api/geopulse-mtr-900/fetchCargoPositions";

    private static final ObjectMapper JSON = new ObjectMapper();

    /**
     * Ubicación de un bolsín según el GeoPulse MTR-900.
     *
     * @return la matriz de la API; vacía si el cuerpo no es una matriz
     * @throws ClienteApiGps.ConsultaGpsFallidaException si la API no responde o responde con error
     */
    public String[][] fetchCargoPositions(String apiKey, int nroBolsin) {
        return aMatriz(ClienteApiGps.actual().consultar(RUTA, Map.of("numeroBolsin", nroBolsin), apiKey));
    }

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
