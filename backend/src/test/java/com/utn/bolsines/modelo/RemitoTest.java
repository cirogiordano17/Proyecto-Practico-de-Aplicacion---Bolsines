package com.utn.bolsines.modelo;

import static com.utn.bolsines.modelo.DominioFixtures.FECHA;
import static com.utn.bolsines.modelo.DominioFixtures.bolsinCreado;
import static com.utn.bolsines.modelo.DominioFixtures.estadoBolson;
import static com.utn.bolsines.modelo.DominioFixtures.estadoRemito;
import static com.utn.bolsines.modelo.DominioFixtures.estadoRepository;
import static com.utn.bolsines.modelo.DominioFixtures.estadoRepositoryVacio;
import static com.utn.bolsines.modelo.DominioFixtures.remitoCreado;
import static com.utn.bolsines.modelo.DominioFixtures.remitoEnBolsin;
import static com.utn.bolsines.modelo.DominioFixtures.remitoEnBolsinEnviado;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;

import com.utn.bolsines.modelo.excepciones.ErroresDeNegocio.ErrorDeNegocioException;
import com.utn.bolsines.modelo.excepciones.ErroresDeNegocio.TransicionInvalidaException;
import com.utn.bolsines.repositorio.EstadoRepository;
import org.junit.jupiter.api.Test;

/**
 * Máquina de estados de {@link Remito} (los siete estados de
 * {@code docs/domain.md}, D-9 y D-11). No levanta Spring.
 */
class RemitoTest {

    @Test
    void seCreaEnEstadoCreado() {
        Remito remito = remitoCreado("R-7001");

        assertEquals("R-7001", remito.getNumero());
        assertEquals(Estado.REMITO_CREADO, remito.getEstado().getNombre());
        assertNull(remito.getBolsin());
    }

    @Test
    void agregarABolsinLoDejaEnBolsinSaliente() {
        Remito remito = remitoCreado("R-7001");
        Bolsin bolsin = bolsinCreado(1001);

        remito.agregarABolsin(bolsin, estadoRemito(Estado.REMITO_EN_BOLSON_SALIENTE));

        assertEquals(Estado.REMITO_EN_BOLSON_SALIENTE, remito.getEstado().getNombre());
        assertSame(bolsin, remito.getBolsin());
        assertTrue(bolsin.getRemitos().contains(remito), "el bolsín conoce a su remito");
    }

    @Test
    void agregarABolsinSinBolsilFalla() {
        Remito remito = remitoCreado("R-7001");

        TransicionInvalidaException error = assertThrows(TransicionInvalidaException.class,
                () -> remito.agregarABolsin(null, estadoRemito(Estado.REMITO_EN_BOLSON_SALIENTE)));

        assertEquals("El remito debe indicar el bolsín al que se agrega.", error.getMessage());
        assertEquals(Estado.REMITO_CREADO, remito.getEstado().getNombre());
    }

    @Test
    void agregarABolsinUnRemitoQueYaEstaEnUnBolsilFalla() {
        Remito remito = remitoEnBolsin("R-7001");

        TransicionInvalidaException error = assertThrows(TransicionInvalidaException.class,
                () -> remito.agregarABolsin(bolsinCreado(1002),
                        estadoRemito(Estado.REMITO_EN_BOLSON_SALIENTE)));

        assertEquals("No se puede agregar el remito a un bolsín: su estado actual es EnBolsinSaliente.",
                error.getMessage());
    }

    @Test
    void quitarDeBolsinLoDevuelveACreado() {
        Remito remito = remitoEnBolsin("R-7001");

        remito.quitarDeBolsin(estadoRemito(Estado.REMITO_CREADO));

        assertEquals(Estado.REMITO_CREADO, remito.getEstado().getNombre());
        assertNull(remito.getBolsin());
    }

    @Test
    void quitarDeBolsinUnRemitoQueNoEstaEnUnBolsilFalla() {
        Remito remito = remitoCreado("R-7001");

        TransicionInvalidaException error = assertThrows(TransicionInvalidaException.class,
                () -> remito.quitarDeBolsin(estadoRemito(Estado.REMITO_CREADO)));

        assertEquals("No se puede quitar el remito del bolsín: su estado actual es Creado.", error.getMessage());
    }

    @Test
    void enviarBolsinLoDejaEnBolsinEnviado() {
        Remito remito = remitoEnBolsin("R-7001");

        remito.enviarBolsin(estadoRemito(Estado.REMITO_EN_BOLSON_ENVIADO));

        assertEquals(Estado.REMITO_EN_BOLSON_ENVIADO, remito.getEstado().getNombre());
    }

    @Test
    void enviarBolsinUnRemitoCreadoFalla() {
        Remito remito = remitoCreado("R-7001");

        TransicionInvalidaException error = assertThrows(TransicionInvalidaException.class,
                () -> remito.enviarBolsin(estadoRemito(Estado.REMITO_EN_BOLSON_ENVIADO)));

        assertEquals("No se puede enviar el remito dentro del bolsín: su estado actual es Creado.",
                error.getMessage());
    }

    @Test
    void recibirYAceptarUnRemitoEnviadoLoDejaAceptado() {
        Remito remito = remitoEnBolsinEnviado("R-7001");

        remito.recibirYAceptar(estadoRemito(Estado.REMITO_RECIBIDO_ACEPTADO));

        assertEquals(Estado.REMITO_RECIBIDO_ACEPTADO, remito.getEstado().getNombre());
    }

    @Test
    void recibirYAceptarUnRemitoQueNoEstaEnviadoFalla() {
        Remito remito = remitoEnBolsin("R-7001");

        TransicionInvalidaException error = assertThrows(TransicionInvalidaException.class,
                () -> remito.recibirYAceptar(estadoRemito(Estado.REMITO_RECIBIDO_ACEPTADO)));

        assertEquals("No se puede recibir y aceptar el remito: su estado actual es EnBolsinSaliente.",
                error.getMessage());
    }

    @Test
    void recibirYAceptarParcialmenteUnRemitoEnviadoLoDejaAceptadoParcial() {
        Remito remito = remitoEnBolsinEnviado("R-7001");

        remito.recibirYAceptarParcialmente(estadoRemito(Estado.REMITO_RECIBIDO_ACEPTADO_PARCIAL));

        assertEquals(Estado.REMITO_RECIBIDO_ACEPTADO_PARCIAL, remito.getEstado().getNombre());
    }

    @Test
    void recibirYAceptarParcialmenteUnRemitoCreadoFalla() {
        Remito remito = remitoCreado("R-7001");

        TransicionInvalidaException error = assertThrows(TransicionInvalidaException.class,
                () -> remito.recibirYAceptarParcialmente(
                        estadoRemito(Estado.REMITO_RECIBIDO_ACEPTADO_PARCIAL)));

        assertEquals("No se puede recibir parcialmente el remito: su estado actual es Creado.",
                error.getMessage());
    }

    @Test
    void recibirYRechazarUnRemitoEnviadoLoDejaRechazado() {
        Remito remito = remitoEnBolsinEnviado("R-7001");

        remito.recibirYRechazar(estadoRemito(Estado.REMITO_RECIBIDO_RECHAZADO));

        assertEquals(Estado.REMITO_RECIBIDO_RECHAZADO, remito.getEstado().getNombre());
    }

    @Test
    void recibirYRechazarUnRemitoEnBolsinSalienteFalla() {
        Remito remito = remitoEnBolsin("R-7001");

        TransicionInvalidaException error = assertThrows(TransicionInvalidaException.class,
                () -> remito.recibirYRechazar(estadoRemito(Estado.REMITO_RECIBIDO_RECHAZADO)));

        assertEquals("No se puede recibir y rechazar el remito: su estado actual es EnBolsinSaliente.",
                error.getMessage());
    }

    @Test
    void cancelarUnRemitoCreadoLoDejaCancelado() {
        Remito remito = remitoCreado("R-7001");

        remito.cancelar(estadoRemito(Estado.REMITO_CANCELADO));

        assertEquals(Estado.REMITO_CANCELADO, remito.getEstado().getNombre());
    }

    @Test
    void cancelarUnRemitoEnviadoFalla() {
        Remito remito = remitoEnBolsinEnviado("R-7001");

        TransicionInvalidaException error = assertThrows(TransicionInvalidaException.class,
                () -> remito.cancelar(estadoRemito(Estado.REMITO_CANCELADO)));

        assertEquals("No se puede cancelar el remito: su estado actual es EnBolsinEnviado.", error.getMessage());
    }

    @Test
    void cancelarUnRemitoQueEstaDentroDeUnBolsilFalla() {
        Remito remito = remitoCreado("R-7001");
        remito.setBolsin(bolsinCreado(1001));

        TransicionInvalidaException error = assertThrows(TransicionInvalidaException.class,
                () -> remito.cancelar(estadoRemito(Estado.REMITO_CANCELADO)));

        assertEquals("No se puede cancelar un remito que está dentro de un bolsín.", error.getMessage());
    }

    @Test
    void unaTransicionConEstadoDeOtroAmbitoFalla() {
        Remito remito = remitoCreado("R-7001");

        TransicionInvalidaException error = assertThrows(TransicionInvalidaException.class,
                () -> remito.cancelar(estadoBolson(Estado.REMITO_CANCELADO)));

        assertEquals("El estado Cancelado no pertenece al ámbito del remito.", error.getMessage());
    }

    @Test
    void unaTransicionConEstadoDestinoEquivocadoFalla() {
        Remito remito = remitoCreado("R-7001");

        TransicionInvalidaException error = assertThrows(TransicionInvalidaException.class,
                () -> remito.cancelar(estadoRemito(Estado.REMITO_EN_BOLSON_SALIENTE)));

        assertEquals("El estado destino no corresponde a la transición de Cancelado del remito.",
                error.getMessage());
    }

    @Test
    void crearUnRemitoResuelveElEstadoCreadoDelRepositorio() {
        EstadoRepository estadoRepository = estadoRepository();

        Remito remito = new Remito("R-7001", FECHA, estadoRepository);

        assertEquals(Estado.REMITO_CREADO, remito.getEstado().getNombre());
        assertEquals(Estado.AMBITO_REMITO, remito.getEstado().getAmbito());
        verify(estadoRepository).findByNombreAndAmbito(Estado.REMITO_CREADO, Estado.AMBITO_REMITO);
    }

    @Test
    void crearUnRemitoSinElEstadoCreadoEnElCatalogoFalla() {
        EstadoRepository estadoRepository = estadoRepositoryVacio();

        ErrorDeNegocioException error = assertThrows(ErrorDeNegocioException.class,
                () -> new Remito("R-7001", FECHA, estadoRepository));

        assertEquals("No existe el estado Creado del ámbito REMITO para crear el remito.",
                error.getMessage());
        verify(estadoRepository).findByNombreAndAmbito(Estado.REMITO_CREADO, Estado.AMBITO_REMITO);
    }
}
