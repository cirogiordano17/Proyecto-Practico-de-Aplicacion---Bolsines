package com.utn.bolsines.servicio;

import java.util.Map;

/**
 * Servicio externo del modelo NavTrack QX-7A ({@code ServicioModeloNavTrackQX7A}
 * de la 2da entrega, D-27). Expone la operación {@code retrieveTrackingData()}
 * con el nombre del endpoint de la ERS; la llamada HTTP a la API de la cátedra
 * es infraestructura no modelada ({@link ClienteApiGps}).
 */
public class ServicioModeloNavTrackQX7A {

    /** Ruta de {@code retrieveTrackingData()} en la API de la cátedra. */
    public static final String RUTA = "/api/navtrack-qx-7a/retrieveTrackingData";

    /**
     * Ubicación de un bolsín según el NavTrack QX-7A.
     *
     * @return texto {@code numero,latitud,longitud,fechaHora} tal como lo devuelve la API
     * @throws ClienteApiGps.ConsultaGpsFallidaException si la API no responde o responde con error
     */
    public String retrieveTrackingData(String apiKey, int nroBolsin, String codigoCMDestino) {
        return ClienteApiGps.actual().consultar(RUTA,
                Map.of("numeroBolsin", nroBolsin, "codigoComisionMedicaDestino", codigoCMDestino == null ? "" : codigoCMDestino),
                apiKey);
    }
}
