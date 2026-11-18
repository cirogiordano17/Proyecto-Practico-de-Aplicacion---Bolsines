package com.utn.bolsines.patrones;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.utn.bolsines.modelo.Bolsin;
import com.utn.bolsines.servicio.ClienteApiGps;
import com.utn.bolsines.servicio.ServicioModeloGeoPulseMTR900;
import com.utn.bolsines.servicio.ClienteApiGps.ConsultaGpsFallidaException;

/**
 * Adaptador del modelo GeoPulse MTR-900: matriz de valores sin código de CM
 * (RF-014b, RF-015, RF-016, RF-017; CL-007, CL-008, CL-018, CL-019).
 */
class AdaptadorGeoPulseMTR900Test {

    private static final String CLAVE = "clave-geo";

    private ClienteApiGps clienteApiGps;
    private ClienteApiGps anterior;
    private AdaptadorGeoPulseMTR900 adaptador;

    @BeforeEach
    void preparar() {
        anterior = ClienteApiGps.actualONulo();
        clienteApiGps = mock(ClienteApiGps.class);
        ClienteApiGps.usar(clienteApiGps);
        adaptador = new AdaptadorGeoPulseMTR900(CLAVE);
    }

    @AfterEach
    void restaurar() {
        ClienteApiGps.usar(anterior);
    }

    private static Bolsin bolsin(int numero) {
        Bolsin bolsin = mock(Bolsin.class);
        when(bolsin.getNumeroBolsin()).thenReturn(numero);
        return bolsin;
    }

    private void responder(int numero, String cuerpo) {
        when(clienteApiGps.consultar(eq(ServicioModeloGeoPulseMTR900.RUTA), eq(Map.of("numeroBolsin", numero)), eq(CLAVE)))
                .thenReturn(cuerpo);
    }

    @Test
    void adaptaLaMatrizAUnaFilaDeCuatroDatos() {
        responder(101, "[[101,-31.4201,-64.1888,\"2026-03-07T12:30\"]]");

        String[][] filas = adaptador.obtenerDatosLocalizacion(new Bolsin[] {bolsin(101)});

        assertThat(filas).isDeepEqualTo(new String[][] {{"101", "-31.4201", "-64.1888", "2026-03-07T12:30"}});
    }

    @Test
    void aceptaLaFechaConSegundos() {
        responder(101, "[[101,-31.4201,-64.1888,\"2026-03-07T12:30:45\"]]");

        String[][] filas = adaptador.obtenerDatosLocalizacion(new Bolsin[] {bolsin(101)});

        assertThat(filas[0][3]).isEqualTo("2026-03-07T12:30:45");
    }

    @Test
    void omiteElBolsinInexistenteYElTiempoAgotadoSinCortarElRecorrido() {
        when(clienteApiGps.consultar(eq(ServicioModeloGeoPulseMTR900.RUTA), eq(Map.of("numeroBolsin", 111)), eq(CLAVE)))
                .thenThrow(new ConsultaGpsFallidaException("HTTP 404"));
        when(clienteApiGps.consultar(eq(ServicioModeloGeoPulseMTR900.RUTA), eq(Map.of("numeroBolsin", 112)), eq(CLAVE)))
                .thenThrow(new ConsultaGpsFallidaException("tiempo de espera agotado"));
        responder(101, "[[101,-31.4201,-64.1888,\"2026-03-07T12:30\"]]");

        String[][] filas = adaptador.obtenerDatosLocalizacion(new Bolsin[] {bolsin(111), bolsin(112), bolsin(101)});

        assertThat(filas).hasNumberOfRows(1);
        assertThat(filas[0][0]).isEqualTo("101");
    }

    @Test
    void omiteMatricesVaciasIncompletasONoValidas() {
        responder(101, "[]");
        responder(102, "[[102,-31.4201,-64.1888]]");
        responder(103, "{\"items\":[]}");
        responder(104, "[[104,null,-64.1888,\"2026-03-07T12:30\"]]");

        assertThat(adaptador.obtenerDatosLocalizacion(
                new Bolsin[] {bolsin(101), bolsin(102), bolsin(103), bolsin(104)})).isEmpty();
    }

    @Test
    void omiteLatitudFueraDeRango() {
        responder(101, "[[101,200,-64.1888,\"2026-03-07T12:30\"]]");

        assertThat(adaptador.obtenerDatosLocalizacion(new Bolsin[] {bolsin(101)})).isEmpty();
    }

    @Test
    void cadaConsultaEmpiezaSinFilasDeLaAnterior() {
        responder(101, "[[101,-31.4201,-64.1888,\"2026-03-07T12:30\"]]");
        adaptador.obtenerDatosLocalizacion(new Bolsin[] {bolsin(101)});

        assertThat(adaptador.obtenerDatosLocalizacion(new Bolsin[0])).isEmpty();
    }

    @Test
    void guardaElNumeroDeCadaBolsinRecorridoEnNroBolsines() {
        responder(101, "[[101,-31.4201,-64.1888,\"2026-03-07T12:30\"]]");
        responder(102, "[[102,-32.9468,-60.6393,\"2026-03-07T12:31\"]]");

        adaptador.obtenerDatosLocalizacion(new Bolsin[] {bolsin(101), bolsin(102)});

        assertThat(adaptador.nroBolsines()).containsExactly(101, 102);
    }
}
