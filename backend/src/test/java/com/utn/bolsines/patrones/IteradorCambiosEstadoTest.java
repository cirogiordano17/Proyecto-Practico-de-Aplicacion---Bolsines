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
import com.utn.bolsines.modelo.CambioEstadoBolsin;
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
 * Recorrido y filtros de {@link IteradorCambiosEstado} sobre el historial de un
 * bolsín (RF-022b, NRF-005; CL-003). Sin Spring.
 */
class IteradorCambiosEstadoTest {

    private static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-11-15T10:00:00Z"), ZONA);
    private static final LocalDateTime AHORA = LocalDateTime.now(RELOJ);
    private static final LocalDate FECHA = LocalDate.of(2026, 11, 15);
    private static final BigDecimal PESO = new BigDecimal("1.500");

    /** Tres cambios: Creado, Cerrado y Enviado (solo el último vigente). */
    private static final Bolsin CON_TRES_CAMBIOS = bolsinEnviado(1001, "500101");

    /** Un único cambio: Creado. */
    private static final Bolsin CON_UN_CAMBIO = bolsin(1002);

    @Test
    void recorreUnaColeccionVacia() {
        IteradorCambiosEstado iterador = new IteradorCambiosEstado(new Object[0]);

        assertTrue(iterador.haFinalizado(), "antes de primero() no hay posición actual");
        iterador.primero();
        assertTrue(iterador.haFinalizado());
        assertNull(iterador.elementoActual());
        assertTrue(iterador.comprobarFiltro());
    }

    @Test
    void recorreUnSoloCambio() {
        IteradorCambiosEstado iterador = new IteradorCambiosEstado(CON_UN_CAMBIO.getCambioEstado().toArray());

        iterador.primero();
        assertFalse(iterador.haFinalizado());
        assertSame(CON_UN_CAMBIO.getCambioEstado().get(0), iterador.elementoActual());

        iterador.siguiente();
        assertTrue(iterador.haFinalizado());
        assertNull(iterador.elementoActual());
    }

    @Test
    void recorreTodosLosCambiosSinFiltros() {
        IteradorCambiosEstado iterador = new IteradorCambiosEstado(CON_TRES_CAMBIOS.getCambioEstado().toArray());

        List<CambioEstadoBolsin> cambios = recorrer(iterador);

        assertEquals(3, cambios.size());
        assertSame(CON_TRES_CAMBIOS.getCambioEstado().get(0), cambios.get(0));
        assertSame(CON_TRES_CAMBIOS.getCambioEstado().get(2), cambios.get(2));
        assertTrue(iterador.haFinalizado());
    }

    @Test
    void elFiltroDeActualesDejaSoloElCambioSinFechaHoraDeFin() {
        IteradorCambiosEstado iterador =
                new IteradorCambiosEstado(CON_TRES_CAMBIOS.getCambioEstado().toArray(), true);

        List<CambioEstadoBolsin> actuales = recorrer(iterador);

        assertEquals(1, actuales.size());
        assertSame(CON_TRES_CAMBIOS.getCambioEstado().get(2), actuales.get(0));
        assertTrue(actuales.get(0).sosActual());
    }

    @Test
    void elFiltroPorBolsilinDejaSoloLosCambiosDeEseBolsil() {
        IteradorCambiosEstado iterador =
                new IteradorCambiosEstado(cambiosDe(CON_TRES_CAMBIOS, CON_UN_CAMBIO), false, CON_UN_CAMBIO);

        List<CambioEstadoBolsin> cambios = recorrer(iterador);

        assertEquals(1, cambios.size());
        assertSame(CON_UN_CAMBIO.getCambioEstado().get(0), cambios.get(0));
    }

    @Test
    void losDosFiltrosSeCombinanConYLogico() {
        IteradorCambiosEstado iterador =
                new IteradorCambiosEstado(cambiosDe(CON_TRES_CAMBIOS, CON_UN_CAMBIO), true, CON_TRES_CAMBIOS);

        List<CambioEstadoBolsin> cambios = recorrer(iterador);

        assertEquals(1, cambios.size());
        assertSame(CON_TRES_CAMBIOS.getCambioEstado().get(2), cambios.get(0));
    }

    @Test
    void dosCambiosSinFechaHoraDeFinSeRecorrenSinExcepcion() {
        Bolsin bolsin = bolsinEnviado(1003, "500103");
        CambioEstadoBolsin otroVigente = new CambioEstadoBolsin(estadoBolson(Estado.BOLSON_ENVIADO),
                responsable(), AHORA.plusMinutes(5));
        bolsin.getCambioEstado().add(otroVigente);

        IteradorCambiosEstado iterador = new IteradorCambiosEstado(bolsin.getCambioEstado().toArray(), true);
        List<CambioEstadoBolsin> actuales = recorrer(iterador);

        assertEquals(2, actuales.size(), "el iterador informa los dos cambios vigentes sin fallar");
        assertSame(otroVigente, actuales.get(1));
        assertSame(otroVigente, bolsin.buscarCambioEstadoActual(bolsin.getCambioEstado()),
                "el modelo resuelve el dato inconsistente con el más reciente (CL-003)");
    }

    @Test
    void elIteradorNoModificaLaColeccionDeEntrada() {
        Object[] entrada = cambiosDe(CON_TRES_CAMBIOS, CON_UN_CAMBIO);

        recorrer(new IteradorCambiosEstado(entrada, true));
        recorrer(new IteradorCambiosEstado(entrada));

        assertEquals(4, entrada.length);
        assertSame(CON_TRES_CAMBIOS.getCambioEstado().get(0), entrada[0]);
        assertSame(CON_UN_CAMBIO.getCambioEstado().get(0), entrada[3]);
    }

    @Test
    void elHistorialDelBolsilSeRecorreConElIteradorConcreto() {
        IIterador iterador = new IteradorCambiosEstado(CON_TRES_CAMBIOS.getCambioEstado().toArray());

        iterador.primero();
        assertFalse(iterador.haFinalizado());
        assertSame(CON_TRES_CAMBIOS.getCambioEstado().get(0), iterador.elementoActual());
        assertEquals(3, recorrer(iterador).size(), "el iterador recorre todo el historial");
    }

    private static List<CambioEstadoBolsin> recorrer(IIterador iterador) {
        List<CambioEstadoBolsin> cambios = new ArrayList<>();
        iterador.primero();
        while (!iterador.haFinalizado()) {
            cambios.add((CambioEstadoBolsin) iterador.elementoActual());
            iterador.siguiente();
        }
        return cambios;
    }

    private static Object[] cambiosDe(Bolsin... bolsines) {
        List<CambioEstadoBolsin> cambios = new ArrayList<>();
        for (Bolsin bolsin : bolsines) {
            cambios.addAll(bolsin.getCambioEstado());
        }
        return cambios.toArray();
    }

    private static Bolsin bolsin(int numero) {
        return new Bolsin(numero, FECHA, PESO, comision("CMC"), comision("CMJ1"),
                estadoRepository(), responsable(), AHORA);
    }

    private static Bolsin bolsinEnviado(int numero, String precinto) {
        Bolsin bolsin = bolsin(numero);
        bolsin.cerrar(precinto, estadoBolson(Estado.BOLSON_CERRADO), responsable(), AHORA.plusMinutes(1));
        bolsin.enviar(estadoBolson(Estado.BOLSON_ENVIADO), responsable(), AHORA.plusMinutes(2));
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
