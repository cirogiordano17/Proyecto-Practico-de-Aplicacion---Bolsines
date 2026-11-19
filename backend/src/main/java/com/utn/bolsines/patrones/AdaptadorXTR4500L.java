package com.utn.bolsines.patrones;

import java.util.Arrays;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.utn.bolsines.servicio.ClienteApiGps.ConsultaGpsFallidaException;
import com.utn.bolsines.servicio.ServicioModeloXTR4500L;

/**
 * <i>Adapter</i> del modelo XTR-4500L ({@code <<Adapter>> AdaptadorXTR4500L}
 * de la 2da entrega, D-27).
 *
 * <p>Se crea con la clave del modelo y el código de la CM origen del usuario
 * logueado, que usa en todas las invocaciones. Recibe los números de los
 * bolsines (D-32, no habla con la entidad {@code Bolsin}); por cada uno invoca
 * {@code getBolsinLocation()} de su servicio (agregación del diagrama), guarda
 * la respuesta JSON y la adapta a una fila
 * {@code [numero, latitud, longitud, fechaHora]}. Es de uso único por consulta
 * (RF-014c).</p>
 */
public class AdaptadorXTR4500L implements IAdaptadorGPS {

    private static final Logger LOG = LoggerFactory.getLogger(AdaptadorXTR4500L.class);
    private static final ObjectMapper JSON = new ObjectMapper();

    private final String apiKey;
    private final String codigoCMOrigen;
    private int[] nroBolsines = new int[0];
    private String respuestaServicio;
    private String[][] datosAdaptados = new String[0][];
    private final ServicioModeloXTR4500L servicioModeloXTR4500L = new ServicioModeloXTR4500L();

    public AdaptadorXTR4500L(String apiKey, String codigoCMOrigen) {
        this.apiKey = apiKey;
        this.codigoCMOrigen = codigoCMOrigen;
    }

    @Override
    public String[][] obtenerDatosLocalizacion(int[] nroBolsines) {
        datosAdaptados = new String[0][];
        this.nroBolsines = new int[0];
        solicitarDatosUbicacionBolsin(nroBolsines);
        return datosAdaptados;
    }

    /**
     * Loop "Recorrer Bolsines Enviados" de la dinámica (D-32): por cada número
     * invoca {@code getBolsinLocation()} y adapta la respuesta. El atributo
     * {@code nroBolsines} guarda los recorridos; el último es el que adapta
     * {@link #adaptarDatosUbicacion()}.
     */
    @Override
    public void solicitarDatosUbicacionBolsin(int[] nroBolsines) {
        if (nroBolsines == null) {
            return;
        }
        for (int nroBolsin : nroBolsines) {
            this.nroBolsines = Arrays.copyOf(this.nroBolsines, this.nroBolsines.length + 1);
            this.nroBolsines[this.nroBolsines.length - 1] = nroBolsin;
            try {
                respuestaServicio = servicioModeloXTR4500L.getBolsinLocation(apiKey, nroBolsin, codigoCMOrigen);
            } catch (ConsultaGpsFallidaException error) {
                LOG.warn("XTR-4500L sin ubicación para el bolsín {}: {}", nroBolsin, error.getMessage());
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
    //             respuestaServicio = servicioModeloXTR4500L.getBolsinLocation(apiKey, nroBolsin, codigoCMOrigen);
    //         } catch (ConsultaGpsFallidaException error) {
    //             LOG.warn("XTR-4500L sin ubicación para el bolsín {}: {}", nroBolsin, error.getMessage());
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
        JsonNode item = primerItem(respuestaServicio);
        if (item == null) {
            return;
        }
        ValidadorUbicacion.fila(texto(item, "numeroBolsin"), texto(item, "latitud"), texto(item, "longitud"),
                        texto(item, "fechaHoraUltimaActualizacion"))
                .filter(fila -> fila[0].equals(String.valueOf(nroBolsin)))
                .ifPresentOrElse(fila -> datosAdaptados = ValidadorUbicacion.agregar(datosAdaptados, fila),
                        () -> LOG.warn("XTR-4500L devolvió datos inválidos para el bolsín {}.", nroBolsin));
    }

    /** Números de los bolsines recorridos en la última consulta (para los tests). */
    int[] nroBolsines() {
        return nroBolsines.clone();
    }

    /** Código de la CM origen con el que se creó (para los tests). */
    String codigoCMOrigen() {
        return codigoCMOrigen;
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
