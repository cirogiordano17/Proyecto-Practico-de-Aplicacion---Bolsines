package com.utn.bolsines.servicio;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Frontera con el servidor de mapas (RF-019, RF-020, RF-049, D-4).
 *
 * <p>No devuelve un objeto de un proveedor concreto ni HTML: entrega los
 * parámetros de visualización que el frontend usa para dibujar el mapa con
 * Leaflet y OpenStreetMap (P-9). Así el backend no queda acoplado al servidor
 * de mapas y la interfaz puede seguir operando si el fondo no carga
 * (RF-049).</p>
 */
public interface InterfazGoogleMaps {

    /**
     * Operación del diagrama (RF-019): calcula los parámetros del mapa a partir
     * de las ubicaciones obtenidas.
     *
     * @param ubicaciones ubicaciones válidas que armó el gestor a partir de las
     *                    filas del adaptador de GPS; puede ser vacía
     * @return centro, zoom y marcadores, o {@code null} si no hay ninguna
     *         ubicación (el gestor informa A3 total, RF-038)
     */
    Mapa obtenerMapa(List<Ubicacion> ubicaciones);

    /**
     * Ubicación de un bolsín ya validada: número, coordenadas y fecha/hora de la
     * última actualización informada por el GPS (RF-015). La arma el gestor a
     * partir de las filas que devuelve {@code IAdaptadorGPS} (D-18).
     */
    record Ubicacion(int numeroBolsin, double latitud, double longitud, LocalDateTime fechaHoraActualizacion) {
    }

    /**
     * Parámetros de visualización del mapa.
     *
     * @param centro     centro geográfico del conjunto de ubicaciones
     * @param zoom       nivel de zoom sugerido, en un rango acotado
     * @param marcadores un marcador por cada bolsín ubicado
     */
    record Mapa(Centro centro, int zoom, List<Marcador> marcadores) {

        public Mapa {
            marcadores = marcadores == null ? List.of() : List.copyOf(marcadores);
        }
    }

    /**
     * Centro del mapa.
     *
     * @param latitud  latitud en grados decimales
     * @param longitud longitud en grados decimales
     */
    record Centro(double latitud, double longitud) {
    }

    /**
     * Marcador de un bolsín ubicado (RF-019, CL-014).
     *
     * @param numeroBolsin número del bolsín
     * @param latitud      latitud en grados decimales
     * @param longitud     longitud en grados decimales
     */
    record Marcador(int numeroBolsin, double latitud, double longitud) {
    }
}
