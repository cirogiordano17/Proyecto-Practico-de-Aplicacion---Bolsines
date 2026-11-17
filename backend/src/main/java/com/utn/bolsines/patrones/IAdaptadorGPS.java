package com.utn.bolsines.patrones;

import com.utn.bolsines.modelo.Bolsin;

/**
 * <i>Target</i> del patrón Adapter (D-18, Anexo A.5.1 #15).
 *
 * <p>El gestor (<i>Client</i>) solo conoce esta interfaz: le envía la colección
 * de bolsines en tránsito en una sola llamada y recibe filas
 * {@code [numero, latitud, longitud, fechaHora]}. Un bolsín sin ubicación no
 * produce fila (RF-014, RF-017).</p>
 */
public interface IAdaptadorGPS {

    /** Pide la ubicación de todos los bolsines y devuelve las filas adaptadas. */
    String[][] obtenerDatosLocalizacion(Bolsin[] bolsines);

    /** Recorre los bolsines, llama al servicio del modelo y adapta cada respuesta. */
    void solicitarDatosUbicacionBolsin(Bolsin[] bolsines);

    /** Adapta la última respuesta del servicio y agrega su fila a los datos adaptados. */
    void adaptarDatosUbicacion();
}
