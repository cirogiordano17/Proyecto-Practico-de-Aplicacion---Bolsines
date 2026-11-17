package com.utn.bolsines.modelo;

import static com.utn.bolsines.modelo.DominioFixtures.FECHA;
import static com.utn.bolsines.modelo.DominioFixtures.PESO;
import static com.utn.bolsines.modelo.DominioFixtures.ahora;
import static com.utn.bolsines.modelo.DominioFixtures.bolsinCerrado;
import static com.utn.bolsines.modelo.DominioFixtures.bolsinCreado;
import static com.utn.bolsines.modelo.DominioFixtures.bolsinEnviado;
import static com.utn.bolsines.modelo.DominioFixtures.comision;
import static com.utn.bolsines.modelo.DominioFixtures.empleado;
import static com.utn.bolsines.modelo.DominioFixtures.estadoBolson;
import static com.utn.bolsines.modelo.DominioFixtures.estadoRemito;
import static com.utn.bolsines.modelo.DominioFixtures.estadoRepository;
import static com.utn.bolsines.modelo.DominioFixtures.estadoRepositoryVacio;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;

import com.utn.bolsines.modelo.excepciones.ErroresDeNegocio.ErrorDeNegocioException;
import com.utn.bolsines.modelo.excepciones.ErroresDeNegocio.TransicionInvalidaException;
import com.utn.bolsines.repositorio.EstadoRepository;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Máquina de estados de {@link Bolsin} y consultas del diagrama (RF-010,
 * RF-011, RF-012, RF-022; D-11). No levanta Spring.
 */
class BolsinTest {

    private final Empleado responsable = empleado("eb", comision("CMC"));

    @Test
    void seCreaEnEstadoCreadoConSuCambioVigente() {
        Bolsin bolsin = bolsinCreado(1001);

        assertEquals(1001, bolsin.getNumeroBolsin());
        assertNull(bolsin.getNumeroPrecinto(), "un bolsín creado todavía no tiene precinto");
        assertEquals(1, bolsin.getCambioEstado().size());

        CambioEstadoBolsin actual = bolsin.buscarCambioEstadoActual(bolsin.getCambioEstado());
        assertNotNull(actual);
        assertEquals(Estado.BOLSON_CREADO, actual.getEstado().getNombre());
        assertTrue(actual.sosActual());
        assertEquals(ahora(), actual.getFechaHoraInicio());
        assertEquals(responsable.getNombre(), actual.getResponsableCE().getNombre());
    }

    @Test
    void cerrarRegistraPrecintoYCambioDeEstado() {
        Bolsin bolsin = bolsinCreado(1001);

        bolsin.cerrar("500101", estadoBolson(Estado.BOLSON_CERRADO), responsable, ahora());

        assertEquals("500101", bolsin.getNumeroPrecinto());
        assertEquals(2, bolsin.getCambioEstado().size());

        CambioEstadoBolsin anterior = bolsin.getCambioEstado().get(0);
        assertFalse(anterior.sosActual(), "el cambio anterior queda cerrado");
        assertEquals(ahora(), anterior.getFechaHoraFin());

        CambioEstadoBolsin actual = bolsin.buscarCambioEstadoActual(bolsin.getCambioEstado());
        assertEquals(Estado.BOLSON_CERRADO, actual.getEstado().getNombre());
        assertTrue(actual.sosActual());
        assertEquals(ahora(), actual.getFechaHoraInicio());
    }

    @Test
    void cerrarSinPrecintoFalla() {
        Bolsin bolsin = bolsinCreado(1001);

        TransicionInvalidaException error = assertThrows(TransicionInvalidaException.class,
                () -> bolsin.cerrar("  ", estadoBolson(Estado.BOLSON_CERRADO), responsable, ahora()));

        assertEquals("Para cerrar el bolsín debe registrar el número de precinto.", error.getMessage());
        assertEquals(1, bolsin.getCambioEstado().size(), "la transición inválida no registra cambios");
    }

    @Test
    void cerrarUnBolsilQueNoEstaCreadoFalla() {
        Bolsin bolsin = bolsinCerrado(1001, "500101");

        TransicionInvalidaException error = assertThrows(TransicionInvalidaException.class,
                () -> bolsin.cerrar("500102", estadoBolson(Estado.BOLSON_CERRADO), responsable, ahora()));

        assertEquals("No se puede cerrar el bolsín: su estado actual es Cerrado.", error.getMessage());
    }

    @Test
    void cerrarConUnEstadoDeOtroAmbitoFalla() {
        Bolsin bolsin = bolsinCreado(1001);

        TransicionInvalidaException error = assertThrows(TransicionInvalidaException.class,
                () -> bolsin.cerrar("500101", estadoRemito(Estado.BOLSON_CERRADO), responsable, ahora()));

        assertEquals("El estado Cerrado no pertenece al ámbito del bolsín.", error.getMessage());
    }

    @Test
    void cerrarConUnEstadoDestinoEquivocadoFalla() {
        Bolsin bolsin = bolsinCreado(1001);

        TransicionInvalidaException error = assertThrows(TransicionInvalidaException.class,
                () -> bolsin.cerrar("500101", estadoBolson(Estado.BOLSON_ENVIADO), responsable, ahora()));

        assertEquals("El estado destino no corresponde a la transición de Cerrado del bolsín.",
                error.getMessage());
    }

    @Test
    void unaTransicionSinResponsableFalla() {
        Bolsin bolsin = bolsinCreado(1001);

        TransicionInvalidaException error = assertThrows(TransicionInvalidaException.class,
                () -> bolsin.cerrar("500101", estadoBolson(Estado.BOLSON_CERRADO), null, ahora()));

        assertEquals("La transición del bolsín debe registrar el empleado responsable.", error.getMessage());
    }

    @Test
    void unaTransicionSinFechaHoraFalla() {
        Bolsin bolsin = bolsinCreado(1001);

        TransicionInvalidaException error = assertThrows(TransicionInvalidaException.class,
                () -> bolsin.cerrar("500101", estadoBolson(Estado.BOLSON_CERRADO), responsable, null));

        assertEquals("La transición del bolsín debe registrar la fecha y hora.", error.getMessage());
    }

    @Test
    void unaTransicionAnteriorAlCambioVigenteFalla() {
        Bolsin bolsin = bolsinCreado(1001);

        TransicionInvalidaException error = assertThrows(TransicionInvalidaException.class,
                () -> bolsin.cerrar("500101", estadoBolson(Estado.BOLSON_CERRADO), responsable,
                        ahora().minusHours(1)));

        assertEquals("La fecha y hora de la transición no puede ser anterior al cambio de estado vigente.",
                error.getMessage());
    }

    @Test
    void reabrirVuelveACreadoConPrecintoNuevo() {
        Bolsin bolsin = bolsinCerrado(1001, "500101");

        bolsin.reabrir("500102", estadoBolson(Estado.BOLSON_CREADO), responsable, ahora());

        assertEquals("500102", bolsin.getNumeroPrecinto());
        assertEquals(Estado.BOLSON_CREADO,
                bolsin.buscarCambioEstadoActual(bolsin.getCambioEstado()).getEstado().getNombre());
        assertEquals(3, bolsin.getCambioEstado().size());
    }

    @Test
    void reabrirConElMismoPrecintoFalla() {
        Bolsin bolsin = bolsinCerrado(1001, "500101");

        TransicionInvalidaException error = assertThrows(TransicionInvalidaException.class,
                () -> bolsin.reabrir("500101", estadoBolson(Estado.BOLSON_CREADO), responsable, ahora()));

        assertEquals("El bolsín reabierto debe llevar un precinto nuevo y distinto de 500101.",
                error.getMessage());
        assertEquals(Estado.BOLSON_CERRADO,
                bolsin.buscarCambioEstadoActual(bolsin.getCambioEstado()).getEstado().getNombre());
    }

    @Test
    void reabrirSinPrecintoFalla() {
        Bolsin bolsin = bolsinCerrado(1001, "500101");

        TransicionInvalidaException error = assertThrows(TransicionInvalidaException.class,
                () -> bolsin.reabrir(null, estadoBolson(Estado.BOLSON_CREADO), responsable, ahora()));

        assertEquals("Para reabrir el bolsín debe registrar el número de precinto.", error.getMessage());
    }

    @Test
    void reabrirUnBolsilQueNoEstaCerradoFalla() {
        Bolsin bolsin = bolsinCreado(1001);

        TransicionInvalidaException error = assertThrows(TransicionInvalidaException.class,
                () -> bolsin.reabrir("500102", estadoBolson(Estado.BOLSON_CREADO), responsable, ahora()));

        assertEquals("No se puede reabrir el bolsín: su estado actual es Creado.", error.getMessage());
    }

    @Test
    void reabrirUnBolsilEnviadoFalla() {
        Bolsin bolsin = bolsinEnviado(1001, "500101");

        TransicionInvalidaException error = assertThrows(TransicionInvalidaException.class,
                () -> bolsin.reabrir("500102", estadoBolson(Estado.BOLSON_CREADO), responsable, ahora()));

        assertEquals("No se puede reabrir el bolsín: su estado actual es Enviado.", error.getMessage());
    }

    @Test
    void enviarUnBolsilCerradoLoDejaEnviado() {
        Bolsin bolsin = bolsinCerrado(1001, "500101");

        bolsin.enviar(estadoBolson(Estado.BOLSON_ENVIADO), responsable, ahora());

        CambioEstadoBolsin actual = bolsin.buscarCambioEstadoActual(bolsin.getCambioEstado());
        assertEquals(Estado.BOLSON_ENVIADO, actual.getEstado().getNombre());
        assertTrue(actual.sosEnviado());
    }

    @Test
    void enviarUnBolsilCreadoFalla() {
        Bolsin bolsin = bolsinCreado(1001);

        TransicionInvalidaException error = assertThrows(TransicionInvalidaException.class,
                () -> bolsin.enviar(estadoBolson(Estado.BOLSON_ENVIADO), responsable, ahora()));

        assertEquals("No se puede enviar el bolsín: su estado actual es Creado.", error.getMessage());
    }

    @Test
    void recibirUnBolsilEnviadoLoDejaRecibidoEnCMDestino() {
        Bolsin bolsin = bolsinEnviado(1001, "500101");

        bolsin.recibir(estadoBolson(Estado.BOLSON_RECIBIDO_EN_CM_DESTINO), responsable, ahora());

        assertEquals(Estado.BOLSON_RECIBIDO_EN_CM_DESTINO,
                bolsin.buscarCambioEstadoActual(bolsin.getCambioEstado()).getEstado().getNombre());
    }

    @Test
    void recibirUnBolsilQueNoEstaEnviadoFalla() {
        Bolsin bolsin = bolsinCerrado(1001, "500101");

        TransicionInvalidaException error = assertThrows(TransicionInvalidaException.class,
                () -> bolsin.recibir(estadoBolson(Estado.BOLSON_RECIBIDO_EN_CM_DESTINO), responsable, ahora()));

        assertEquals("No se puede recibir el bolsín: su estado actual es Cerrado.", error.getMessage());
    }

    @Test
    void darDeBajaUnBolsilCreadoYUnBolsilCerrado() {
        Bolsin creado = bolsinCreado(1001);
        Bolsin cerrado = bolsinCerrado(1002, "500102");

        creado.darDeBaja(estadoBolson(Estado.BOLSON_DE_BAJA), responsable, ahora());
        cerrado.darDeBaja(estadoBolson(Estado.BOLSON_DE_BAJA), responsable, ahora());

        assertEquals(Estado.BOLSON_DE_BAJA,
                creado.buscarCambioEstadoActual(creado.getCambioEstado()).getEstado().getNombre());
        assertEquals(Estado.BOLSON_DE_BAJA,
                cerrado.buscarCambioEstadoActual(cerrado.getCambioEstado()).getEstado().getNombre());
    }

    @Test
    void darDeBajaUnBolsilEnviadoFalla() {
        Bolsin bolsin = bolsinEnviado(1001, "500101");

        TransicionInvalidaException error = assertThrows(TransicionInvalidaException.class,
                () -> bolsin.darDeBaja(estadoBolson(Estado.BOLSON_DE_BAJA), responsable, ahora()));

        assertEquals("No se puede dar de baja el bolsín: su estado actual es Enviado.", error.getMessage());
    }

    @Test
    void unBolsilDadoDeBajaNoSeVuelveATocar() {
        Bolsin bolsin = bolsinCreado(1001);
        bolsin.darDeBaja(estadoBolson(Estado.BOLSON_DE_BAJA), responsable, ahora());

        TransicionInvalidaException error = assertThrows(TransicionInvalidaException.class,
                () -> bolsin.cerrar("500101", estadoBolson(Estado.BOLSON_CERRADO), responsable, ahora()));

        assertEquals("No se puede cerrar el bolsín: su estado actual es DeBaja.", error.getMessage());
    }

    @Test
    void modificarUnBolsilCreadoActualizaPesoYPrecinto() {
        Bolsin bolsin = bolsinCreado(1001);

        bolsin.modificarBolsin("500101", new BigDecimal("2.250"));

        assertEquals("500101", bolsin.getNumeroPrecinto());
        assertEquals(new BigDecimal("2.250"), bolsin.getPeso());
        assertEquals(Estado.BOLSON_CREADO,
                bolsin.buscarCambioEstadoActual(bolsin.getCambioEstado()).getEstado().getNombre());
    }

    @Test
    void modificarUnBolsilEnviadoFalla() {
        Bolsin bolsin = bolsinEnviado(1001, "500101");

        TransicionInvalidaException error = assertThrows(TransicionInvalidaException.class,
                () -> bolsin.modificarBolsin("500102", new BigDecimal("2.250")));

        assertEquals("No se puede modificar el bolsín: su estado actual es Enviado.", error.getMessage());
    }

    @Test
    void obtenerBolsinXCMOrigenConColeccionVaciaDevuelveVacio() {
        Bolsin bolsin = bolsinCreado(1001);

        assertTrue(bolsin.obtenerBolsinXCMOrigen(List.of(), comision("CMC")).isEmpty());
        assertTrue(bolsin.obtenerBolsinXCMOrigen(null, comision("CMC")).isEmpty());
    }

    @Test
    void obtenerBolsinXCMOrigenFiltraPorCodigoDeLaComision() {
        Bolsin deCmc = bolsinCreado(1001, comision("CMC"), comision("CMJ1"));
        Bolsin otroDeCmc = bolsinCreado(1002, comision("CMC"), comision("CMJ2"));
        Bolsin deCmj = bolsinCreado(1005, comision("CMJ1"), comision("CMJ3"));
        List<Bolsin> candidatos = List.of(deCmc, otroDeCmc, deCmj);

        List<Bolsin> deLaCmc = deCmc.obtenerBolsinXCMOrigen(candidatos, comision("CMC"));

        assertEquals(2, deLaCmc.size());
        assertEquals(List.of(1001, 1002), deLaCmc.stream().map(Bolsin::getNumeroBolsin).toList());
    }

    @Test
    void obtenerBolsinesEnviadoSoloDevuelveLosQueEstanEnTransito() {
        Bolsin enviado = bolsinEnviado(1001, "500101");
        Bolsin cerrado = bolsinCerrado(1002, "500102");
        Bolsin creado = bolsinCreado(1003);
        List<Bolsin> candidatos = List.of(enviado, cerrado, creado);

        List<Bolsin> enTransito = enviado.obtenerBolsinesEnviado(candidatos);

        assertEquals(1, enTransito.size());
        assertEquals(1001, enTransito.get(0).getNumeroBolsin());
    }

    @Test
    void obtenerBolsinesEnviadoConColeccionVaciaDevuelveVacio() {
        Bolsin bolsin = bolsinCreado(1001);

        assertTrue(bolsin.obtenerBolsinesEnviado(List.of()).isEmpty());
        assertTrue(bolsin.obtenerBolsinesEnviado(null).isEmpty());
    }

    @Test
    void obtenerCMDestinoDevuelveLaComisionDeDestino() {
        Bolsin bolsin = bolsinCreado(1001, comision("CMC"), comision("CMJ2"));

        assertEquals("CMJ2", bolsin.obtenerCMDestino().getCodigo());
    }

    @Test
    void crearUnBolsilResuelveElEstadoCreadoDelRepositorio() {
        EstadoRepository estadoRepository = estadoRepository();

        Bolsin bolsin = new Bolsin(1001, FECHA, PESO, comision("CMC"), comision("CMJ1"),
                estadoRepository, responsable, ahora());

        assertEquals(1, bolsin.getCambioEstado().size());
        CambioEstadoBolsin primerCambio = bolsin.getCambioEstado().get(0);
        assertEquals(Estado.BOLSON_CREADO, primerCambio.getEstado().getNombre());
        assertEquals(Estado.AMBITO_BOLSIN, primerCambio.getEstado().getAmbito());
        assertEquals(ahora(), primerCambio.getFechaHoraInicio());
        assertEquals(responsable.getNombre(), primerCambio.getResponsableCE().getNombre());
        verify(estadoRepository).findByNombreAndAmbito(Estado.BOLSON_CREADO, Estado.AMBITO_BOLSIN);
    }

    @Test
    void crearUnBolsilSinElEstadoCreadoEnElCatalogoFalla() {
        EstadoRepository estadoRepository = estadoRepositoryVacio();

        ErrorDeNegocioException error = assertThrows(ErrorDeNegocioException.class,
                () -> new Bolsin(1001, FECHA, PESO, comision("CMC"), comision("CMJ1"),
                        estadoRepository, responsable, ahora()));

        assertEquals("No existe el estado Creado del ámbito BOLSON para crear el bolsín.",
                error.getMessage());
        verify(estadoRepository).findByNombreAndAmbito(Estado.BOLSON_CREADO, Estado.AMBITO_BOLSIN);
    }

    @Test
    void esEnviadoSoloConElCambioVigenteEnviado() {
        assertTrue(bolsinEnviado(1001, "500101").esEnviado());
        assertFalse(bolsinCerrado(1002, "500102").esEnviado());
        assertFalse(bolsinCreado(1003).esEnviado());
    }

    @Test
    void unBolsilSinCambiosDeEstadoNoEstaEnviado() {
        Bolsin bolsin = new Bolsin();

        assertFalse(bolsin.esEnviado());
        assertNull(bolsin.buscarCambioEstadoActual(bolsin.getCambioEstado()));
    }

    @Test
    void unCambioEnviadoYaCerradoNoDejaAlBolsilEnviado() {
        Bolsin bolsin = bolsinEnviado(1001, "500101");
        bolsin.recibir(estadoBolson(Estado.BOLSON_RECIBIDO_EN_CM_DESTINO), responsable, ahora());

        assertFalse(bolsin.esEnviado());
        CambioEstadoBolsin enviadoCerrado = bolsin.getCambioEstado().get(2);
        assertEquals(Estado.BOLSON_ENVIADO, enviadoCerrado.getEstado().getNombre());
        assertFalse(enviadoCerrado.sosActual(), "el cambio Enviado quedó cerrado");
        assertFalse(enviadoCerrado.sosEnviado());
    }

    @Test
    void informaLosCodigosDeSusComisionesMedicasDeOrigenYDestino() {
        Bolsin bolsin = bolsinCreado(101, comision("CM-CBA-01"), comision("CM-ROS-02"));

        assertEquals("CM-CBA-01", bolsin.obtenerCodigoCMOrigen());
        assertEquals("CM-ROS-02", bolsin.obtenerCodigoCMDestino());
    }
}
