package com.utn.bolsines.modelo;

import static com.utn.bolsines.modelo.DominioFixtures.ahora;
import static com.utn.bolsines.modelo.DominioFixtures.bolsinCreado;
import static com.utn.bolsines.modelo.DominioFixtures.bolsinEnviado;
import static com.utn.bolsines.modelo.DominioFixtures.comision;
import static com.utn.bolsines.modelo.DominioFixtures.empleado;
import static com.utn.bolsines.modelo.DominioFixtures.estadoBolson;
import static com.utn.bolsines.modelo.DominioFixtures.enHoras;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Historial de estados del bolsín: {@code sosActual()}, {@code sosEnviado()} y
 * la obtención del cambio vigente (RF-010, RF-022, NRF-005, CL-003).
 */
class CambioEstadoBolsinTest {

    private final Empleado responsable = empleado("eb", comision("CMC"));

    @Test
    void sosActualEsVerdaderoCuandoNoTieneFechaHoraDeFin() {
        CambioEstadoBolsin cambio = new CambioEstadoBolsin(
                estadoBolson(Estado.BOLSON_CREADO), responsable, ahora());

        assertTrue(cambio.sosActual());
        assertNull(cambio.getFechaHoraFin());
    }

    @Test
    void sosActualEsFalsoCuandoYaTieneFechaHoraDeFin() {
        CambioEstadoBolsin cambio = new CambioEstadoBolsin(
                estadoBolson(Estado.BOLSON_CREADO), responsable, ahora());
        cambio.setFechaHoraFin(enHoras(1));

        assertFalse(cambio.sosActual());
    }

    @Test
    void sosEnviadoRequiereSerActualYEstarEnviado() {
        CambioEstadoBolsin enviadoVigente = new CambioEstadoBolsin(
                estadoBolson(Estado.BOLSON_ENVIADO), responsable, ahora());
        CambioEstadoBolsin cerradoVigente = new CambioEstadoBolsin(
                estadoBolson(Estado.BOLSON_CERRADO), responsable, ahora());
        CambioEstadoBolsin enviadoCerrado = new CambioEstadoBolsin(
                estadoBolson(Estado.BOLSON_ENVIADO), responsable, ahora());
        enviadoCerrado.setFechaHoraFin(enHoras(1));

        assertTrue(enviadoVigente.sosEnviado());
        assertFalse(cerradoVigente.sosEnviado());
        assertFalse(enviadoCerrado.sosEnviado());
    }

    @Test
    void buscarCambioEstadoActualDevuelveElUnicoVigente() {
        Bolsin bolsin = bolsinEnviado(1001, "500101");

        CambioEstadoBolsin actual = bolsin.buscarCambioEstadoActual(bolsin.getCambioEstado());

        assertEquals(Estado.BOLSON_ENVIADO, actual.getEstado().getNombre());
    }

    @Test
    void buscarCambioEstadoActualIgnoraLosCerrados() {
        Bolsin bolsin = bolsinCreado(1001);

        CambioEstadoBolsin actual = bolsin.buscarCambioEstadoActual(bolsin.getCambioEstado());

        assertEquals(Estado.BOLSON_CREADO, actual.getEstado().getNombre());
        assertTrue(actual.sosActual());
    }

    @Test
    void buscarCambioEstadoActualConVariosVigentesDevuelveElMasReciente() {
        // Dato inconsistente (CL-003): dos cambios sin fecha de fin.
        Bolsin bolsin = bolsinCreado(1001);
        CambioEstadoBolsin vigente = bolsin.buscarCambioEstadoActual(bolsin.getCambioEstado());
        CambioEstadoBolsin enviadoMasAntiguo = new CambioEstadoBolsin(
                estadoBolson(Estado.BOLSON_ENVIADO), responsable, enHoras(1));
        CambioEstadoBolsin cerradoMasReciente = new CambioEstadoBolsin(
                estadoBolson(Estado.BOLSON_CERRADO), responsable, enHoras(2));
        bolsin.getCambioEstado().add(enviadoMasAntiguo);
        bolsin.getCambioEstado().add(cerradoMasReciente);

        CambioEstadoBolsin actual = bolsin.buscarCambioEstadoActual(bolsin.getCambioEstado());

        assertEquals(Estado.BOLSON_CERRADO, actual.getEstado().getNombre());
        assertEquals(enHoras(2), actual.getFechaHoraInicio());
        assertTrue(vigente.sosActual(), "el cambio original sigue sin fecha de fin");
    }

    @Test
    void buscarCambioEstadoActualConColeccionVaciaDevuelveNulo() {
        Bolsin bolsin = bolsinCreado(1001);

        assertNull(bolsin.buscarCambioEstadoActual(List.of()));
        assertNull(bolsin.buscarCambioEstadoActual(null));
    }
}
