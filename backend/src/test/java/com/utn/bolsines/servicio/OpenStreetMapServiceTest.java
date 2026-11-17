package com.utn.bolsines.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Parámetros del mapa calculados por {@link OpenStreetMapService} (RF-019,
 * RF-020, RF-049, CL-014).
 */
class OpenStreetMapServiceTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 15, 10, 5);

    private final OpenStreetMapService servicio = new OpenStreetMapService();

    @Test
    void sinUbicacionesNoHayMapa() {
        assertNull(servicio.obtenerMapa(List.of()));
        assertNull(servicio.obtenerMapa(null));
    }

    @Test
    void conUnaUbicacionElCentroEsEsePuntoYElZoomEsElMaximo() {
        InterfazGoogleMaps.Mapa mapa = servicio.obtenerMapa(List.of(ubicacion(1001, -34.6037, -58.3816)));

        assertNotNull(mapa);
        assertEquals(-34.6037, mapa.centro().latitud(), 0.0001);
        assertEquals(-58.3816, mapa.centro().longitud(), 0.0001);
        assertEquals(OpenStreetMapService.ZOOM_UNA_UBICACION, mapa.zoom());
        assertEquals(1, mapa.marcadores().size());
        assertEquals(1001, mapa.marcadores().get(0).numeroBolsin());
    }

    @Test
    void conVariasUbicacionesElCentroEsElPromedioYHayUnMarcadorPorBolsín() {
        InterfazGoogleMaps.Mapa mapa = servicio.obtenerMapa(List.of(
                ubicacion(1001, -34.6037, -58.3816),
                ubicacion(1002, -34.6137, -58.3916)));

        assertNotNull(mapa);
        assertEquals(-34.6087, mapa.centro().latitud(), 0.0001);
        assertEquals(-58.3866, mapa.centro().longitud(), 0.0001);
        assertEquals(2, mapa.marcadores().size());
    }

    @Test
    void elZoomSeAcotaSegunLaDispersionYSeMantieneEnElRango() {
        assertEquals(14, servicio.obtenerMapa(List.of(
                ubicacion(1001, -34.6037, -58.3816),
                ubicacion(1002, -34.6047, -58.3826))).zoom(), "conjunto concentrado");
        assertEquals(10, servicio.obtenerMapa(List.of(
                ubicacion(1001, -34.6037, -58.3816),
                ubicacion(1002, -34.7037, -58.4816))).zoom(), "conjunto intermedio");
        assertEquals(OpenStreetMapService.ZOOM_MINIMO, servicio.obtenerMapa(List.of(
                ubicacion(1001, -34.6037, -58.3816),
                ubicacion(1002, -38.6037, -62.3816))).zoom(), "conjunto disperso");
    }

    @Test
    void dosBolsinesEnLasMismasCoordenadasConservanSusDosMarcadores() {
        InterfazGoogleMaps.Mapa mapa = servicio.obtenerMapa(List.of(
                ubicacion(1001, -34.6037, -58.3816),
                ubicacion(1002, -34.6037, -58.3816)));

        assertNotNull(mapa);
        assertEquals(2, mapa.marcadores().size(), "CL-014: no se agrupan en el backend");
        assertEquals(2, mapa.marcadores().stream()
                .map(InterfazGoogleMaps.Marcador::numeroBolsin).distinct().count());
    }

    private static InterfazGoogleMaps.Ubicacion ubicacion(int numero, double latitud, double longitud) {
        return new InterfazGoogleMaps.Ubicacion(numero, latitud, longitud, AHORA);
    }
}
