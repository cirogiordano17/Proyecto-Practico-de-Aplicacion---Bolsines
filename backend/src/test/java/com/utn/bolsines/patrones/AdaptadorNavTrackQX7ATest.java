package com.utn.bolsines.patrones;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.utn.bolsines.servicio.ClienteApiGps;
import com.utn.bolsines.servicio.ServicioModeloNavTrackQX7A;
import com.utn.bolsines.servicio.ClienteApiGps.ConsultaGpsFallidaException;

/**
 * Adaptador del modelo NavTrack QX-7A: texto plano separado por comas y código
 * de CM destino pedido a cada bolsín (RF-014b, RF-015, RF-016, RF-017; CL-017,
 * CL-018, CL-019).
 */
class AdaptadorNavTrackQX7ATest {

    private static final String CLAVE = "clave-nav";

    private ClienteApiGps clienteApiGps;
    private ClienteApiGps anterior;
    private AdaptadorNavTrackQX7A adaptador;

    @BeforeEach
    void preparar() {
        anterior = ClienteApiGps.actualONulo();
        clienteApiGps = mock(ClienteApiGps.class);
        ClienteApiGps.usar(clienteApiGps);
        adaptador = new AdaptadorNavTrackQX7A(CLAVE, new String[0]);
    }

    @AfterEach
    void restaurar() {
        ClienteApiGps.usar(anterior);
    }

    /** Crea el adaptador con los destinos alineados con los números y consulta (D-32). */
    private String[][] consultar(int[] nroBolsines, String... codigosCMDestino) {
        adaptador = new AdaptadorNavTrackQX7A(CLAVE, codigosCMDestino);
        return adaptador.obtenerDatosLocalizacion(nroBolsines);
    }

    private void responder(int numero, String cmDestino, String cuerpo) {
        when(clienteApiGps.consultar(eq(ServicioModeloNavTrackQX7A.RUTA),
                eq(Map.of("numeroBolsin", numero, "codigoComisionMedicaDestino", cmDestino)), eq(CLAVE)))
                .thenReturn(cuerpo);
    }

    @Test
    void adaptaElTextoSinSegundosAUnaFilaDeCuatroDatos() {
        responder(101, "CM-ROS-02", "101,-31.4201,-64.1888,2026-03-07T12:30");

        String[][] filas = consultar(new int[] {101}, "CM-ROS-02");

        assertThat(filas).isDeepEqualTo(new String[][] {{"101", "-31.4201", "-64.1888", "2026-03-07T12:30"}});
    }

    @Test
    void usaElCodigoDeCMDestinoDeLaMismaPosicionQueElNumero() {
        responder(101, "CM-ROS-02", "101,-31.4201,-64.1888,2026-03-07T12:30");
        responder(102, "CM-MDZ-03", "102,-32.9468,-60.6393,2026-03-07T12:32:15");

        String[][] filas = consultar(new int[] {101, 102}, "CM-ROS-02", "CM-MDZ-03");

        assertThat(filas).hasNumberOfRows(2);
        verify(clienteApiGps).consultar(ServicioModeloNavTrackQX7A.RUTA,
                Map.of("numeroBolsin", 102, "codigoComisionMedicaDestino", "CM-MDZ-03"), CLAVE);
    }

    @Test
    void omiteElBolsinCuyaCMNoCoincideYSigueConElResto() {
        when(clienteApiGps.consultar(eq(ServicioModeloNavTrackQX7A.RUTA),
                eq(Map.of("numeroBolsin", 101, "codigoComisionMedicaDestino", "CM-MDZ-03")), eq(CLAVE)))
                .thenThrow(new ConsultaGpsFallidaException("HTTP 404"));
        responder(102, "CM-MDZ-03", "102,-32.9468,-60.6393,2026-03-07T12:32:15");

        String[][] filas = consultar(new int[] {101, 102}, "CM-MDZ-03", "CM-MDZ-03");

        assertThat(filas).hasNumberOfRows(1);
        assertThat(filas[0][0]).isEqualTo("102");
    }

    @Test
    void omiteTextosConCantidadDeValoresDistintaDeCuatroOVacios() {
        responder(101, "CM-ROS-02", "101,-31.4201,-64.1888");
        responder(102, "CM-ROS-02", "102,-31.4201,-64.1888,2026-03-07T12:30,extra");
        responder(103, "CM-ROS-02", "   ");

        assertThat(consultar(new int[] {101, 102, 103}, "CM-ROS-02", "CM-ROS-02", "CM-ROS-02")).isEmpty();
    }

    @Test
    void omiteLongitudFueraDeRangoYNumeroDeOtroBolsin() {
        responder(101, "CM-ROS-02", "101,-31.4201,-200,2026-03-07T12:30");
        responder(102, "CM-ROS-02", "999,-31.4201,-64.1888,2026-03-07T12:30");

        assertThat(consultar(new int[] {101, 102}, "CM-ROS-02", "CM-ROS-02")).isEmpty();
    }

    @Test
    void cadaConsultaEmpiezaSinFilasDeLaAnterior() {
        responder(101, "CM-ROS-02", "101,-31.4201,-64.1888,2026-03-07T12:30");
        consultar(new int[] {101}, "CM-ROS-02");

        assertThat(adaptador.obtenerDatosLocalizacion(new int[0])).isEmpty();
    }

    @Test
    void unNumeroSinCodigoDeCMDestinoNoSeConsultaYQuedaSinUbicacion() {
        responder(101, "CM-ROS-02", "101,-31.4201,-64.1888,2026-03-07T12:30");

        String[][] filas = consultar(new int[] {101, 102}, "CM-ROS-02");

        assertThat(filas).hasNumberOfRows(1);
        assertThat(filas[0][0]).isEqualTo("101");
        assertThat(adaptador.nroBolsines()).containsExactly(101, 102);
    }

    @Test
    void guardaLosNumerosRecorridosYLosCodigosDeCMDestinoRecibidos() {
        responder(101, "CM-ROS-02", "101,-31.4201,-64.1888,2026-03-07T12:30");
        responder(102, "CM-MDZ-03", "102,-32.8895,-68.8458,2026-03-07T12:31");

        consultar(new int[] {101, 102}, "CM-ROS-02", "CM-MDZ-03");

        assertThat(adaptador.nroBolsines()).containsExactly(101, 102);
        assertThat(adaptador.codigoCMDestino()).containsExactly("CM-ROS-02", "CM-MDZ-03");
    }
}
