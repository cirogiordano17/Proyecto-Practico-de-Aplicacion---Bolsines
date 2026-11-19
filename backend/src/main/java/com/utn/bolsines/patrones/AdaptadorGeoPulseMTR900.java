package com.utn.bolsines.patrones;

import java.util.Arrays;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.utn.bolsines.servicio.ClienteApiGps.ConsultaGpsFallidaException;
import com.utn.bolsines.servicio.ServicioModeloGeoPulseMTR900;

/**
 * <i>Adapter</i> del modelo GeoPulse MTR-900 ({@code <<Adapter>> AdaptadorGeoPulseMTR900}
 * de la 2da entrega, D-27).
 *
 * <p>Se crea solo con la clave del modelo; la API no pide código de CM. Recibe
 * los números de los bolsines (D-32); por cada uno invoca
 * {@code fetchCargoPositions()} de su servicio, guarda la matriz y toma su
 * primera fila. Es de uso único por consulta (RF-014c).</p>
 */
public class AdaptadorGeoPulseMTR900 implements IAdaptadorGPS {

    private static final Logger LOG = LoggerFactory.getLogger(AdaptadorGeoPulseMTR900.class);

    private final String apiKey;
    private int[] nroBolsines = new int[0];
    private String[][] respuestaServicio;
    private String[][] datosAdaptados = new String[0][];
    private final ServicioModeloGeoPulseMTR900 servicioModeloGeoPulseMTR900 = new ServicioModeloGeoPulseMTR900();

    public AdaptadorGeoPulseMTR900(String apiKey) {
        this.apiKey = apiKey;
    }

    @Override
    public String[][] obtenerDatosLocalizacion(int[] nroBolsines) {
        datosAdaptados = new String[0][];
        this.nroBolsines = new int[0];
        solicitarDatosUbicacionBolsin(nroBolsines);
        return datosAdaptados;
    }

    /** Recorre los números (D-32) e invoca {@code fetchCargoPositions()} por cada uno. */
    @Override
    public void solicitarDatosUbicacionBolsin(int[] nroBolsines) {
        if (nroBolsines == null) {
            return;
        }
        for (int nroBolsin : nroBolsines) {
            this.nroBolsines = Arrays.copyOf(this.nroBolsines, this.nroBolsines.length + 1);
            this.nroBolsines[this.nroBolsines.length - 1] = nroBolsin;
            try {
                respuestaServicio = servicioModeloGeoPulseMTR900.fetchCargoPositions(apiKey, nroBolsin);
            } catch (ConsultaGpsFallidaException error) {
                LOG.warn("GeoPulse MTR-900 sin ubicación para el bolsín {}: {}", nroBolsin, error.getMessage());
                continue;
            }
            adaptarDatosUbicacion();
        }
    }

    // --- Versión anterior a D-32 (recibía Bolsin[] y le pedía el número a cada
    // --- bolsín). Para volver a ella, descomentar y quitar los dos métodos de
    // --- arriba; también cambiar IAdaptadorGPS (commit f927f57).
    //
    // @Override
    // public String[][] obtenerDatosLocalizacion(Bolsin[] bolsines) {
    //     datosAdaptados = new String[0][];
    //     nroBolsines = new int[0];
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
    //         nroBolsines = Arrays.copyOf(nroBolsines, nroBolsines.length + 1);
    //         nroBolsines[nroBolsines.length - 1] = nroBolsin;
    //         try {
    //             respuestaServicio = servicioModeloGeoPulseMTR900.fetchCargoPositions(apiKey, nroBolsin);
    //         } catch (ConsultaGpsFallidaException error) {
    //             LOG.warn("GeoPulse MTR-900 sin ubicación para el bolsín {}: {}", nroBolsin, error.getMessage());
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
        if (respuestaServicio == null || respuestaServicio.length == 0 || respuestaServicio[0].length != 4) {
            return;
        }
        String[] valores = respuestaServicio[0];
        ValidadorUbicacion.fila(valores[0], valores[1], valores[2], valores[3])
                .filter(fila -> fila[0].equals(String.valueOf(nroBolsin)))
                .ifPresentOrElse(fila -> datosAdaptados = ValidadorUbicacion.agregar(datosAdaptados, fila),
                        () -> LOG.warn("GeoPulse MTR-900 devolvió datos inválidos para el bolsín {}.", nroBolsin));
    }

    /** Números de los bolsines recorridos en la última consulta (para los tests). */
    int[] nroBolsines() {
        return nroBolsines.clone();
    }
}
