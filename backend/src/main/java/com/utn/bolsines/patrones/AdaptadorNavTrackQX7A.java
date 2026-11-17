package com.utn.bolsines.patrones;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.utn.bolsines.modelo.Bolsin;
import com.utn.bolsines.servicio.ClienteApiGps;
import com.utn.bolsines.servicio.ClienteApiGps.ConsultaGpsFallidaException;

/**
 * <i>Adapter</i> del modelo NavTrack QX-7A (D-18, Anexo A.5.1 #17).
 *
 * <p>Adapta {@code retrieveTrackingData()}, que responde texto plano
 * {@code numero,latitud,longitud,fechaHora} (la fecha sin segundos) y exige el
 * código de la CM destino. Como ese código cambia por bolsín, se lo pide a
 * cada {@link Bolsin}. Es de uso único por consulta (RF-014c).</p>
 */
public class AdaptadorNavTrackQX7A implements IAdaptadorGPS {

    /** Operación {@code retrieveTrackingData()} de la API de la cátedra. */
    public static final String RUTA = "/api/navtrack-qx-7a/retrieveTrackingData";

    private static final Logger LOG = LoggerFactory.getLogger(AdaptadorNavTrackQX7A.class);

    private final String apiKey;
    private String respuestaServicio;
    private String[][] datosAdaptados = new String[0][];
    /** Infraestructura HTTP (desviación P-15: no figura en el diseño). */
    private final ClienteApiGps clienteApiGps;

    public AdaptadorNavTrackQX7A(String apiKey, ClienteApiGps clienteApiGps) {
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
                respuestaServicio = clienteApiGps.consultar(RUTA,
                        Map.of("numeroBolsin", numero, "codigoComisionMedicaDestino",
                                valorOVacio(bolsin.obtenerCodigoCMDestino())), apiKey);
            } catch (ConsultaGpsFallidaException error) {
                LOG.warn("NavTrack QX-7A sin ubicación para el bolsín {}: {}", numero, error.getMessage());
                continue;
            }
            int filasPrevias = datosAdaptados.length;
            adaptarDatosUbicacion();
            datosAdaptados = ValidadorUbicacion.descartarFilaAjena(datosAdaptados, filasPrevias, numero);
            if (datosAdaptados.length == filasPrevias) {
                LOG.warn("NavTrack QX-7A devolvió datos inválidos para el bolsín {}.", numero);
            }
        }
    }

    @Override
    public void adaptarDatosUbicacion() {
        if (respuestaServicio == null || respuestaServicio.isBlank()) {
            return;
        }
        String[] valores = respuestaServicio.trim().split(",", -1);
        if (valores.length != 4) {
            return;
        }
        ValidadorUbicacion.fila(valores[0], valores[1], valores[2], valores[3])
                .ifPresent(fila -> datosAdaptados = ValidadorUbicacion.agregar(datosAdaptados, fila));
    }

    private static String valorOVacio(String valor) {
        return valor == null ? "" : valor;
    }
}
