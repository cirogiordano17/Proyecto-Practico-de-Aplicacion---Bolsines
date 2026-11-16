package com.utn.bolsines.servicio;

import java.time.LocalDateTime;

/**
 * Frontera con el GPS Tracker del ERS (RF-014 a RF-017, D-15).
 *
 * <p>En la v1 hay una única implementación, {@link GpsTrackerClient}, que
 * resuelve internamente el modelo de GPS del bolsín a partir de su número
 * (regla P-1) e invoca la operación que corresponde del ERS:
 * {@code getBolsinLocation()} de XTR-4500L, {@code retrieveTrackingData()} de
 * NavTrack QX-7A o {@code fetchCargoPositions()} de GeoPulse MTR-900. No hay
 * una clase por modelo ni un selector de adaptadores (D-15); el desdoblamiento
 * en adaptadores queda para la fase 2, sin cambios en este contrato.</p>
 *
 * <p>Toda consulta se normaliza a una de las dos variantes de
 * {@link ResultadoLocalizacion} (RF-015): una {@link Ubicacion} con los cuatro
 * datos —número de bolsín, latitud, longitud y fecha/hora de última
 * actualización— o un {@link SinUbicacion} con el motivo. La frontera nunca
 * propaga una excepción del GPS Tracker: el gestor recibe el resultado parcial
 * y aplica A3 (RF-037 a RF-039, NRF-002).</p>
 */
public interface InterfazGPS {

    /**
     * Operación del diagrama (RF-014): obtiene y normaliza la ubicación actual
     * del bolsín.
     *
     * @param numeroBolsin    número del bolsín (lo exigen los tres modelos)
     * @param codigoCMOrigen  código de la CM de origen (lo exige XTR-4500L)
     * @param codigoCMDestino código de la CM de destino (lo exige NavTrack QX-7A)
     * @return la ubicación normalizada o el motivo por el que no está disponible
     */
    ResultadoLocalizacion obtenerDatosLocalizacion(int numeroBolsin, String codigoCMOrigen, String codigoCMDestino);

    /** Resultado de una consulta al GPS Tracker: ubicación válida o sin ubicación. */
    sealed interface ResultadoLocalizacion permits Ubicacion, SinUbicacion {

        /** Número del bolsín consultado. */
        int numeroBolsin();
    }

    /**
     * Ubicación normalizada de cuatro datos (RF-015).
     *
     * @param numeroBolsin           número informado por el GPS Tracker
     * @param latitud                latitud en grados decimales, entre -90 y 90
     * @param longitud               longitud en grados decimales, entre -180 y 180
     * @param fechaHoraActualizacion fecha/hora de la última actualización informada
     */
    record Ubicacion(int numeroBolsin, double latitud, double longitud, LocalDateTime fechaHoraActualizacion)
            implements ResultadoLocalizacion {
    }

    /** El GPS Tracker no informó una ubicación utilizable para el bolsín (A3, RF-017). */
    record SinUbicacion(int numeroBolsin, Motivo motivo) implements ResultadoLocalizacion {
    }

    /** Motivos por los que un bolsín queda sin ubicación (RF-017, RF-037, RF-038, CL-007, CL-008). */
    enum Motivo {

        /** El GPS Tracker no respondió o la respuesta no se pudo interpretar. */
        SIN_DATOS,

        /** La respuesta llegó incompleta, no numérica o fuera de rango (RF-017, CL-007). */
        DATOS_INVALIDOS,

        /** La consulta superó {@code app.gps.timeout-ms} (CL-008). */
        TIEMPO_AGOTADO,

        /** El número de bolsín no tiene un modelo de GPS asignado (regla P-1). */
        MODELO_DESCONOCIDO
    }
}
