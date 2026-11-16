package com.utn.bolsines.patrones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.utn.bolsines.modelo.Bolsin;
import com.utn.bolsines.modelo.ComisionMedica;
import com.utn.bolsines.modelo.Empleado;
import com.utn.bolsines.modelo.Estado;
import com.utn.bolsines.modelo.Rol;
import com.utn.bolsines.modelo.Usuario;
import com.utn.bolsines.repositorio.EstadoRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Recorrido y filtros de {@link IteradorBolsines} (RF-022 a RF-027; D-10,
 * CL-006, CL-009). Sin Spring.
 */
class IteradorBolsinesTest {

    private static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-11-15T10:00:00Z"), ZONA);
    private static final LocalDateTime AHORA = LocalDateTime.now(RELOJ);
    private static final LocalDate FECHA = LocalDate.of(2026, 11, 15);
    private static final BigDecimal PESO = new BigDecimal("1.500");

    private static final Bolsin DE_CMC_A_CMJ1 = bolsin(1001, "500101", "CMC", "CMJ1");
    private static final Bolsin SIN_PRECINTO_A_CMJ1 = bolsin(1002, null, "CMC", "CMJ1");
    private static final Bolsin DE_CMC_A_CMJ2 = bolsin(1003, "500101", "CMC", "CMJ2");
    private static final Bolsin DE_CMC_A_CMJ1_CON_OTRO_PRECINTO = bolsin(1004, "500102", "CMC", "CMJ1");

    private static final List<Bolsin> TODOS = List.of(
            DE_CMC_A_CMJ1, SIN_PRECINTO_A_CMJ1, DE_CMC_A_CMJ2, DE_CMC_A_CMJ1_CON_OTRO_PRECINTO);

    @Test
    void recorreUnaColeccionVacia() {
        IteradorBolsines iterador = new IteradorBolsines(new Object[0]);

        assertTrue(iterador.haFinalizado(), "antes de primero() no hay posición actual");
        iterador.primero();
        assertTrue(iterador.haFinalizado());
        assertNull(iterador.elementoActual());
        assertTrue(iterador.comprobarFiltro(), "sin filtros, comprobarFiltro() es verdadero");
    }

    @Test
    void recorreUnSoloElemento() {
        IteradorBolsines iterador = new IteradorBolsines(new Object[]{DE_CMC_A_CMJ1});

        iterador.primero();

        assertFalse(iterador.haFinalizado());
        assertEquals(0, iterador.getPosicion());
        assertSame(DE_CMC_A_CMJ1, iterador.elementoActual());

        iterador.siguiente();

        assertTrue(iterador.haFinalizado());
        assertNull(iterador.elementoActual());
    }

    @Test
    void recorreTodosLosElementosSinFiltros() {
        IteradorBolsines iterador = new IteradorBolsines(TODOS.toArray());

        assertEquals(List.of(1001, 1002, 1003, 1004), recorrer(iterador));
        assertTrue(iterador.haFinalizado());
    }

    @Test
    void comprobarFiltroSinFiltrosEsVerdaderoParaCadaElemento() {
        IteradorBolsines iterador = new IteradorBolsines(TODOS.toArray());

        iterador.primero();
        while (!iterador.haFinalizado()) {
            assertTrue(iterador.comprobarFiltro());
            iterador.siguiente();
        }
    }

    @Test
    void elFiltroPorPrecintoExigeCoincidenciaExacta() {
        assertEquals(List.of(1001, 1003), recorrer(new IteradorBolsines(TODOS.toArray(), "500101", null)));

        assertTrue(recorrer(new IteradorBolsines(TODOS.toArray(), "5001", null)).isEmpty(),
                "un prefijo no coincide");
        assertTrue(recorrer(new IteradorBolsines(TODOS.toArray(), "5001010", null)).isEmpty(),
                "un precinto más largo no coincide");
    }

    @Test
    void elFiltroPorPrecintoNormalizaEspaciosYCerosALaIzquierda() {
        assertEquals(List.of(1001, 1003), recorrer(new IteradorBolsines(TODOS.toArray(), " 500101 ", null)));
        assertEquals(List.of(1001, 1003), recorrer(new IteradorBolsines(TODOS.toArray(), "0500101", null)));
        assertEquals(List.of(1001, 1003), recorrer(new IteradorBolsines(TODOS.toArray(), "00500101 ", null)));
    }

    @Test
    void unPrecintoNoNumericoNoCoincideConNadaYNoLanzaExcepcion() {
        IteradorBolsines iterador = new IteradorBolsines(TODOS.toArray(), "abc", null);

        assertTrue(recorrer(iterador).isEmpty());
        assertTrue(iterador.haFinalizado());
    }

    @Test
    void unBolsilSinPrecintoNoApareceAlFiltrarPorPrecinto() {
        List<Integer> encontrados = recorrer(new IteradorBolsines(TODOS.toArray(), "500101", null));

        assertEquals(List.of(1001, 1003), encontrados);
        assertFalse(encontrados.contains(1002), "el bolsín sin precinto queda excluido del filtro");
    }

    @Test
    void unFiltroEnBlancoQuedaDesactivado() {
        assertEquals(List.of(1001, 1002, 1003, 1004),
                recorrer(new IteradorBolsines(TODOS.toArray(), "   ", null)));
    }

    @Test
    void elFiltroPorCMDestinoUsaElCodigo() {
        IteradorBolsines iterador = new IteradorBolsines(TODOS.toArray(), null, "CMJ1");

        assertEquals(List.of(1001, 1002, 1004), recorrer(iterador));
        assertTrue(recorrer(new IteradorBolsines(TODOS.toArray(), null, "CMJ3")).isEmpty());
    }

    @Test
    void losDosFiltrosSeCombinanConYLogico() {
        IteradorBolsines iterador = new IteradorBolsines(TODOS.toArray(), "500101", "CMJ1");

        assertEquals(List.of(1001), recorrer(iterador),
                "1003 comparte precinto pero su CM destino es CMJ2");
    }

    @Test
    void limpiarLosFiltrosDevuelveTodosSinTocarLaColeccionDeEntrada() {
        Object[] entrada = TODOS.toArray();

        assertEquals(List.of(1001), recorrer(new IteradorBolsines(entrada, "500101", "CMJ1")));
        assertEquals(List.of(1001, 1002, 1003, 1004), recorrer(new IteradorBolsines(entrada)));

        assertEquals(4, entrada.length, "el iterador no modifica el arreglo de entrada");
        assertSame(DE_CMC_A_CMJ1, entrada[0]);
        assertSame(DE_CMC_A_CMJ1_CON_OTRO_PRECINTO, entrada[3]);
        assertEquals(4, TODOS.size());
    }

    private static List<Integer> recorrer(IIterador iterador) {
        List<Integer> numeros = new ArrayList<>();
        iterador.primero();
        while (!iterador.haFinalizado()) {
            numeros.add(((Bolsin) iterador.elementoActual()).getNumeroBolsin());
            iterador.siguiente();
        }
        return numeros;
    }

    private static Bolsin bolsin(int numero, String precinto, String origen, String destino) {
        Bolsin bolsin = new Bolsin(numero, FECHA, PESO, comision(origen), comision(destino),
                estadoRepository(), responsable(), AHORA);
        if (precinto != null) {
            bolsin.cerrar(precinto, estadoBolson(Estado.BOLSON_CERRADO), responsable(), AHORA.plusMinutes(1));
        }
        return bolsin;
    }

    private static ComisionMedica comision(String codigo) {
        return new ComisionMedica(codigo, "Comisión " + codigo, "Calle 1", "1234",
                codigo.toLowerCase() + "@ejemplo.gob.ar");
    }

    private static Empleado responsable() {
        return new Empleado("Ana", "Pérez", "eb@ejemplo.gob.ar", new Rol("EB", "Encargado de Bolsines"),
                new Usuario("eb", "hash-eb"), comision("CMC"));
    }

    private static Estado estadoBolson(String nombre) {
        return new Estado(nombre, Estado.AMBITO_BOLSIN, nombre);
    }

    /** Doble del catálogo de estados para construir el bolsín en los tests. */
    private static EstadoRepository estadoRepository() {
        EstadoRepository estadoRepository = mock(EstadoRepository.class);
        when(estadoRepository.findByNombreAndAmbito(anyString(), anyString()))
                .thenAnswer(invocacion -> Optional.of(new Estado(invocacion.getArgument(0),
                        invocacion.getArgument(1), invocacion.getArgument(0))));
        return estadoRepository;
    }
}
