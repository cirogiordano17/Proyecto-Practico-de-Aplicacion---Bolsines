package com.utn.bolsines.servicio;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Implementación de {@link InterfazGoogleMaps} para el mapa libre del frontend
 * (Leaflet + OpenStreetMap, ADR-003; RF-019, RF-020, RF-049).
 *
 * <p>No usa Google Maps ni ninguna clave de API. Calcula:</p>
 * <ul>
 *   <li><strong>centro:</strong> promedio de las latitudes y de las longitudes
 *       de las ubicaciones; con una sola ubicación es ese punto.</li>
 *   <li><strong>zoom:</strong> según la dispersión del conjunto, en un rango
 *       acotado de {@value #ZOOM_MINIMO} a {@value #ZOOM_MAXIMO}. Un conjunto
 *       disperso aleja el mapa y uno concentrado lo acerca; con una sola
 *       ubicación se usa {@value #ZOOM_UNA_UBICACION}.</li>
 *   <li><strong>marcadores:</strong> uno por ubicación recibida. Dos bolsines en
 *       las mismas coordenadas conservan los dos marcadores (CL-014).</li>
 * </ul>
 *
 * <p>Sin ubicaciones devuelve {@code null}: el gestor lo traduce a
 * {@code mapa: null} y al mensaje de A3 total (RF-038, RF-049).</p>
 */
@Service
public class OpenStreetMapService implements InterfazGoogleMaps {

    /** Zoom más cercano permitido. */
    public static final int ZOOM_MAXIMO = 14;

    /** Zoom más lejano permitido. */
    public static final int ZOOM_MINIMO = 6;

    /** Zoom cuando hay una sola ubicación: no hay dispersión que medir. */
    public static final int ZOOM_UNA_UBICACION = 14;

    @Override
    public Mapa obtenerMapa(List<InterfazGoogleMaps.Ubicacion> ubicaciones) {
        if (ubicaciones == null || ubicaciones.isEmpty()) {
            return null;
        }
        List<InterfazGoogleMaps.Ubicacion> validas = ubicaciones.stream()
                .filter(ubicacion -> ubicacion != null)
                .toList();
        if (validas.isEmpty()) {
            return null;
        }

        double sumaLatitud = 0;
        double sumaLongitud = 0;
        double minimoLatitud = Double.MAX_VALUE;
        double maximoLatitud = -Double.MAX_VALUE;
        double minimoLongitud = Double.MAX_VALUE;
        double maximoLongitud = -Double.MAX_VALUE;
        List<Marcador> marcadores = new ArrayList<>();
        for (InterfazGoogleMaps.Ubicacion ubicacion : validas) {
            sumaLatitud += ubicacion.latitud();
            sumaLongitud += ubicacion.longitud();
            minimoLatitud = Math.min(minimoLatitud, ubicacion.latitud());
            maximoLatitud = Math.max(maximoLatitud, ubicacion.latitud());
            minimoLongitud = Math.min(minimoLongitud, ubicacion.longitud());
            maximoLongitud = Math.max(maximoLongitud, ubicacion.longitud());
            marcadores.add(new Marcador(ubicacion.numeroBolsin(), ubicacion.latitud(), ubicacion.longitud()));
        }

        Centro centro = new Centro(sumaLatitud / validas.size(), sumaLongitud / validas.size());
        return new Mapa(centro, calcularZoom(validas.size(), maximoLatitud - minimoLatitud,
                maximoLongitud - minimoLongitud), marcadores);
    }

    /**
     * Traduce la dispersión del conjunto a un zoom acotado.
     *
     * <p>Se toma la mayor de las dos amplitudes (latitud y longitud), en grados
     * decimales: a menor amplitud, más zoom. Los umbrales están documentados y
     * el resultado nunca sale de [{@value #ZOOM_MINIMO}, {@value #ZOOM_MAXIMO}].</p>
     */
    static int calcularZoom(int cantidad, double amplitudLatitud, double amplitudLongitud) {
        if (cantidad <= 1) {
            return ZOOM_UNA_UBICACION;
        }
        double amplitud = Math.max(amplitudLatitud, amplitudLongitud);
        if (amplitud <= 0.01) {
            return 14;
        }
        if (amplitud <= 0.05) {
            return 12;
        }
        if (amplitud <= 0.2) {
            return 10;
        }
        if (amplitud <= 1.0) {
            return 8;
        }
        return ZOOM_MINIMO;
    }
}
