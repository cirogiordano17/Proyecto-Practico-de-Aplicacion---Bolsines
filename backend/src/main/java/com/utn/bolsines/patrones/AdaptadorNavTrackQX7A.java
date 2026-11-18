package com.utn.bolsines.patrones;

import java.util.Arrays;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.utn.bolsines.modelo.Bolsin;
import com.utn.bolsines.servicio.ClienteApiGps.ConsultaGpsFallidaException;
import com.utn.bolsines.servicio.ServicioModeloNavTrackQX7A;

/**
 * <i>Adapter</i> del modelo NavTrack QX-7A ({@code <<Adapter>> AdaptadorNavTrackQX7A}
 * de la 2da entrega, D-27).
 *
 * <p>Se crea solo con la clave del modelo. Como cada bolsín tiene su propia CM
 * destino, en cada vuelta del recorrido le pide el número y el código de CM
 * destino al bolsín, los guarda en {@code nroBolsines} y
 * {@code codigoCMDestino}, invoca {@code retrieveTrackingData()} de su servicio
 * y adapta el texto {@code numero,latitud,longitud,fechaHora}. Es de uso único
 * por consulta (RF-014c).</p>
 */
public class AdaptadorNavTrackQX7A implements IAdaptadorGPS {

    private static final Logger LOG = LoggerFactory.getLogger(AdaptadorNavTrackQX7A.class);

    private final String apiKey;
    private String[] codigoCMDestino = new String[0];
    private int[] nroBolsines = new int[0];
    private String respuestaServicio;
    private String[][] datosAdaptados = new String[0][];
    private final ServicioModeloNavTrackQX7A servicioModeloNavTrackQX7A = new ServicioModeloNavTrackQX7A();

    public AdaptadorNavTrackQX7A(String apiKey) {
        this.apiKey = apiKey;
    }

    @Override
    public String[][] obtenerDatosLocalizacion(Bolsin[] bolsines) {
        datosAdaptados = new String[0][];
        nroBolsines = new int[0];
        codigoCMDestino = new String[0];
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
            int nroBolsin = bolsin.getNumeroBolsin();
            String codigo = bolsin.obtenerCodigoCMDestino();
            nroBolsines = Arrays.copyOf(nroBolsines, nroBolsines.length + 1);
            nroBolsines[nroBolsines.length - 1] = nroBolsin;
            codigoCMDestino = Arrays.copyOf(codigoCMDestino, codigoCMDestino.length + 1);
            codigoCMDestino[codigoCMDestino.length - 1] = codigo;
            try {
                respuestaServicio = servicioModeloNavTrackQX7A.retrieveTrackingData(apiKey, nroBolsin, codigo);
            } catch (ConsultaGpsFallidaException error) {
                LOG.warn("NavTrack QX-7A sin ubicación para el bolsín {}: {}", nroBolsin, error.getMessage());
                continue;
            }
            adaptarDatosUbicacion();
        }
    }

    @Override
    public void adaptarDatosUbicacion() {
        if (nroBolsines.length == 0) {
            return;
        }
        int nroBolsin = nroBolsines[nroBolsines.length - 1];
        if (respuestaServicio == null || respuestaServicio.isBlank()) {
            return;
        }
        String[] valores = respuestaServicio.trim().split(",", -1);
        if (valores.length != 4) {
            return;
        }
        ValidadorUbicacion.fila(valores[0], valores[1], valores[2], valores[3])
                .filter(fila -> fila[0].equals(String.valueOf(nroBolsin)))
                .ifPresentOrElse(fila -> datosAdaptados = ValidadorUbicacion.agregar(datosAdaptados, fila),
                        () -> LOG.warn("NavTrack QX-7A devolvió datos inválidos para el bolsín {}.", nroBolsin));
    }

    /** Números de los bolsines recorridos en la última consulta (para los tests). */
    int[] nroBolsines() {
        return nroBolsines.clone();
    }

    /** Códigos de CM destino pedidos a cada bolsín en la última consulta (para los tests). */
    String[] codigoCMDestino() {
        return codigoCMDestino.clone();
    }
}
