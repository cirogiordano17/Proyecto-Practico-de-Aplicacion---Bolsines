package com.utn.bolsines.patrones;

import java.util.Arrays;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.utn.bolsines.servicio.ClienteApiGps.ConsultaGpsFallidaException;
import com.utn.bolsines.servicio.ServicioModeloNavTrackQX7A;

/**
 * <i>Adapter</i> del modelo NavTrack QX-7A ({@code <<Adapter>> AdaptadorNavTrackQX7A}
 * de la 2da entrega, D-27).
 *
 * <p>Se crea con la clave del modelo y los códigos de CM destino de los
 * bolsines a consultar, alineados por posición con los números que recibe
 * después (D-32): {@code codigoCMDestino[i]} es el destino de
 * {@code nroBolsines[i]}. Así no habla con la entidad {@code Bolsin}, igual que
 * el XTR-4500L recibe la CM origen por constructor. Por cada número invoca
 * {@code retrieveTrackingData()} de su servicio y adapta el texto
 * {@code numero,latitud,longitud,fechaHora}. Es de uso único por consulta
 * (RF-014c).</p>
 */
public class AdaptadorNavTrackQX7A implements IAdaptadorGPS {

    private static final Logger LOG = LoggerFactory.getLogger(AdaptadorNavTrackQX7A.class);

    private final String apiKey;
    private String[] codigoCMDestino = new String[0];
    private int[] nroBolsines = new int[0];
    private String respuestaServicio;
    private String[][] datosAdaptados = new String[0][];
    private final ServicioModeloNavTrackQX7A servicioModeloNavTrackQX7A = new ServicioModeloNavTrackQX7A();

    /**
     * @param apiKey          clave del modelo
     * @param codigoCMDestino código de CM destino de cada bolsín, en el mismo
     *                        orden que los números que se consultarán (D-32)
     */
    public AdaptadorNavTrackQX7A(String apiKey, String[] codigoCMDestino) {
        this.apiKey = apiKey;
        this.codigoCMDestino = codigoCMDestino == null ? new String[0] : codigoCMDestino.clone();
    }

    @Override
    public String[][] obtenerDatosLocalizacion(int[] nroBolsines) {
        datosAdaptados = new String[0][];
        this.nroBolsines = new int[0];
        solicitarDatosUbicacionBolsin(nroBolsines);
        return datosAdaptados;
    }

    /**
     * Recorre los números (D-32) y consulta cada uno con el código de CM
     * destino de la misma posición. Un número sin destino informado no se
     * consulta: queda sin ubicación (RF-017).
     */
    @Override
    public void solicitarDatosUbicacionBolsin(int[] nroBolsines) {
        if (nroBolsines == null) {
            return;
        }
        for (int i = 0; i < nroBolsines.length; i++) {
            int nroBolsin = nroBolsines[i];
            this.nroBolsines = Arrays.copyOf(this.nroBolsines, this.nroBolsines.length + 1);
            this.nroBolsines[this.nroBolsines.length - 1] = nroBolsin;
            String codigo = i < codigoCMDestino.length ? codigoCMDestino[i] : null;
            if (codigo == null) {
                LOG.warn("NavTrack QX-7A sin código de CM destino para el bolsín {}.", nroBolsin);
                continue;
            }
            try {
                respuestaServicio = servicioModeloNavTrackQX7A.retrieveTrackingData(apiKey, nroBolsin, codigo);
            } catch (ConsultaGpsFallidaException error) {
                LOG.warn("NavTrack QX-7A sin ubicación para el bolsín {}: {}", nroBolsin, error.getMessage());
                continue;
            }
            adaptarDatosUbicacion();
        }
    }

    // --- Versión anterior a D-32 (constructor solo con la clave; recibía
    // --- Bolsin[] y le pedía número y CM destino a cada bolsín). Para volver a
    // --- ella, descomentar y quitar el constructor y los dos métodos de arriba;
    // --- también cambiar IAdaptadorGPS y el gestor (commit f927f57).
    //
    // public AdaptadorNavTrackQX7A(String apiKey) {
    //     this.apiKey = apiKey;
    // }
    //
    // @Override
    // public String[][] obtenerDatosLocalizacion(Bolsin[] bolsines) {
    //     datosAdaptados = new String[0][];
    //     nroBolsines = new int[0];
    //     codigoCMDestino = new String[0];
    //     solicitarDatosUbicacionBolsin(bolsines);
    //     return datosAdaptados;
    // }
    //
    // @Override
    // public void solicitarDatosUbicacionBolsin(Bolsin[] bolsines) {
    //     if (bolsines == null) {
    //         return;
    //     }
    //     for (Bolsin bolsin : bolsines) {
    //         if (bolsin == null) {
    //             continue;
    //         }
    //         int nroBolsin = bolsin.getNumeroBolsin();
    //         String codigo = bolsin.obtenerCodigoCMDestino();
    //         nroBolsines = Arrays.copyOf(nroBolsines, nroBolsines.length + 1);
    //         nroBolsines[nroBolsines.length - 1] = nroBolsin;
    //         codigoCMDestino = Arrays.copyOf(codigoCMDestino, codigoCMDestino.length + 1);
    //         codigoCMDestino[codigoCMDestino.length - 1] = codigo;
    //         try {
    //             respuestaServicio = servicioModeloNavTrackQX7A.retrieveTrackingData(apiKey, nroBolsin, codigo);
    //         } catch (ConsultaGpsFallidaException error) {
    //             LOG.warn("NavTrack QX-7A sin ubicación para el bolsín {}: {}", nroBolsin, error.getMessage());
    //             continue;
    //         }
    //         adaptarDatosUbicacion();
    //     }
    // }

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

    /** Códigos de CM destino con los que se creó (para los tests). */
    String[] codigoCMDestino() {
        return codigoCMDestino.clone();
    }
}
