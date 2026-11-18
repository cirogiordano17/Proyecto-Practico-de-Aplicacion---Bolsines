package com.utn.bolsines.aceptacion;

import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;

import com.utn.bolsines.gestor.GestorConsultarSeguimientoBolsines;
import com.utn.bolsines.gestor.GestorConsultarSeguimientoBolsines.ResultadoConsulta;
import com.utn.bolsines.gestor.GestorConsultarSeguimientoBolsines.ResultadoUbicaciones;
import com.utn.bolsines.gestor.GestorSesion;
import com.utn.bolsines.modelo.Bolsin;
import com.utn.bolsines.modelo.ComisionMedica;
import com.utn.bolsines.modelo.Empleado;
import com.utn.bolsines.modelo.Estado;
import com.utn.bolsines.repositorio.BolsinRepository;
import com.utn.bolsines.repositorio.ComisionMedicaRepository;
import com.utn.bolsines.repositorio.EmpleadoRepository;
import com.utn.bolsines.repositorio.EstadoRepository;
import com.utn.bolsines.config.WebConfig;
import com.utn.bolsines.servicio.ClienteApiGps;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

/**
 * Rendimiento de la consulta con 100 bolsines (NRF-001, criterio 12).
 *
 * <p>Mide diez ejecuciones de listado + ubicaciones con GPS simulado y exige
 * una mediana inferior a 2 segundos del backend.</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("test")
@TestPropertySource(properties =
        "spring.datasource.url=jdbc:h2:mem:rendimiento-test;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE")
class RendimientoConsultaTest {

    private static final int BOLSINES_GENERADOS = 100;

    /** HTTP de la API de la cátedra simulado; los adaptadores son los reales (D-18). */
    @MockBean
    private ClienteApiGps clienteApiGps;

    private ClienteApiGps clienteAnterior;

    /** Los servicios de cada modelo obtienen el cliente con {@code ClienteApiGps.actual()} (P-22). */
    @BeforeEach
    void registrarClienteSimulado() {
        clienteAnterior = ClienteApiGps.actualONulo();
        ClienteApiGps.usar(clienteApiGps);
    }

    @AfterEach
    void restaurarCliente() {
        ClienteApiGps.usar(clienteAnterior);
        RequestContextHolder.resetRequestAttributes();
    }

    @Autowired
    private ObjectProvider<GestorConsultarSeguimientoBolsines> gestores;

    @Autowired
    private GestorSesion gestorSesion;

    @Autowired
    private BolsinRepository bolsinRepository;

    @Autowired
    private ComisionMedicaRepository comisionMedicaRepository;

    @Autowired
    private EmpleadoRepository empleadoRepository;

    @Autowired
    private EstadoRepository estadoRepository;

    @Test
    void laConsultaConCienBolsinesTieneUnaMedianaMenorADosSegundos() {
        generarBolsines();
        when(clienteApiGps.consultar(anyString(), anyMap(), anyString()))
                .thenAnswer(invocacion -> {
                    Map<String, Object> parametros = invocacion.getArgument(1);
                    return "{\"items\":[{\"numeroBolsin\":" + parametros.get("numeroBolsin")
                            + ",\"latitud\":-34.6037,\"longitud\":-58.3816,"
                            + "\"fechaHoraUltimaActualizacion\":\"" + LocalDateTime.of(2026, 11, 15, 10, 5) + "\"}]}";
                });

        String sesion = gestorSesion.iniciarSesion("eb.cm-cba-01", "CM-CBA-01").sesionId();
        MockHttpServletRequest pedido = new MockHttpServletRequest();
        pedido.addHeader(WebConfig.HEADER_SESION, sesion);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(pedido));
        long[] tiempos = new long[10];

        for (int i = 0; i < tiempos.length; i++) {
            long inicio = System.nanoTime();
            GestorConsultarSeguimientoBolsines gestor = gestores.getObject();
            ResultadoConsulta listado = gestor.tomarOpcionConsultarUbicacionBolsines();
            ResultadoUbicaciones ubicaciones = listado.ubicaciones();
            tiempos[i] = System.nanoTime() - inicio;

            assertEquals(BOLSINES_GENERADOS + 3, listado.total(), "los 100 generados más 101, 111 y 112");
            assertEquals(BOLSINES_GENERADOS + 3, ubicaciones.ubicaciones().size());
            assertNotNull(ubicaciones.mapa());
        }

        long mediana = Arrays.stream(tiempos).sorted().skip(tiempos.length / 2).findFirst().orElseThrow();
        assertTrue(mediana < 2_000_000_000L,
                "la mediana del backend fue " + mediana / 1_000_000 + " ms; debe ser menor a 2000 ms");
    }

    private void generarBolsines() {
        if (bolsinRepository.findByNumeroBolsin(2001).isPresent()) {
            return;
        }
        ComisionMedica cmc = comisionMedicaRepository.findByCodigo("CM-CBA-01").orElseThrow();
        ComisionMedica cmj1 = comisionMedicaRepository.findByCodigo("CM-ROS-02").orElseThrow();
        Empleado responsable = empleadoRepository.findByUsuarioNombre("eb.cm-cba-01").orElseThrow();
        Estado cerrado = estadoRepository
                .findByNombreAndAmbito(Estado.BOLSON_CERRADO, Estado.AMBITO_BOLSIN).orElseThrow();
        Estado enviado = estadoRepository
                .findByNombreAndAmbito(Estado.BOLSON_ENVIADO, Estado.AMBITO_BOLSIN).orElseThrow();
        LocalDate fecha = LocalDate.now();
        LocalDateTime base = LocalDateTime.now().minusDays(1);

        List<Bolsin> bolsines = java.util.stream.IntStream.range(0, BOLSINES_GENERADOS)
                .mapToObj(indice -> {
                    int numero = 2001 + indice;
                    LocalDateTime inicio = base.plusMinutes(indice);
                    Bolsin bolsin = new Bolsin(numero, fecha, 2.0f, cmc, cmj1,
                            estadoRepository, responsable, inicio);
                    bolsin.cerrar(Integer.valueOf("9" + numero), cerrado, responsable, inicio.plusMinutes(1));
                    bolsin.enviar(enviado, responsable, inicio.plusMinutes(2));
                    return bolsin;
                })
                .toList();
        bolsinRepository.saveAll(bolsines);
    }
}
