package com.utn.bolsines.patrones;

/**
 * <i>Target</i> del patrón Adapter (D-18, Anexo A.5.1 #15).
 *
 * <p>El gestor (<i>Client</i>) solo conoce esta interfaz: le envía los números
 * de los bolsines en tránsito en una sola llamada y recibe filas
 * {@code [numero, latitud, longitud, fechaHora]}. Un bolsín sin ubicación no
 * produce fila (RF-014, RF-017). Desde D-32 los adaptadores reciben
 * {@code nroBolsines: Int[]} y no hablan con la entidad {@code Bolsin}.</p>
 */
public interface IAdaptadorGPS {

    /** Pide la ubicación de todos los bolsines y devuelve las filas adaptadas. */
    String[][] obtenerDatosLocalizacion(int[] nroBolsines);

    /** Recorre los números de bolsín, llama al servicio del modelo y adapta cada respuesta. */
    void solicitarDatosUbicacionBolsin(int[] nroBolsines);

    /** Adapta la última respuesta del servicio y agrega su fila a los datos adaptados. */
    void adaptarDatosUbicacion();

    // --- Versión anterior a D-32 (recibía los bolsines). Para volver a ella,
    // --- descomentar estas firmas y quitar las de arriba (commit f927f57).
    // String[][] obtenerDatosLocalizacion(Bolsin[] bolsines);
    // void solicitarDatosUbicacionBolsin(Bolsin[] bolsines);
}
