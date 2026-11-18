package com.utn.bolsines.servicio;

import java.util.Map;

/**
 * Servicio externo del modelo XTR-4500L ({@code ServicioModeloXTR4500L} de la
 * 2da entrega, D-27). Expone la operación {@code getBolsinLocation()} con el
 * nombre del endpoint de la ERS; la llamada HTTP a la API de la cátedra es
 * infraestructura no modelada ({@link ClienteApiGps}).
 */
public class ServicioModeloXTR4500L {

    /** Ruta de {@code getBolsinLocation()} en la API de la cátedra. */
    public static final String RUTA = "/api/xtr-4500l/getBolsinLocation";

    /**
     * Ubicación de un bolsín según el XTR-4500L.
     *
     * @return JSON con la lista {@code items} tal como lo devuelve la API
     * @throws ClienteApiGps.ConsultaGpsFallidaException si la API no responde o responde con error
     */
    public String getBolsinLocation(String apiKey, int nroBolsin, String codigoCMOrigen) {
        return ClienteApiGps.actual().consultar(RUTA,
                Map.of("numeroBolsin", nroBolsin, "codigoComisionMedicaOrigen", codigoCMOrigen == null ? "" : codigoCMOrigen),
                apiKey);
    }
}
