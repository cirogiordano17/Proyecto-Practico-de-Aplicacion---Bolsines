package com.utn.bolsines.modelo;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.utn.bolsines.repositorio.EstadoRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

/**
 * Datos de prueba compartidos por los tests de dominio.
 *
 * <p>Todas las fechas se obtienen de un {@link Clock} fijo en la zona
 * {@code America/Argentina/Buenos_Aires}: las entidades nunca leen el reloj
 * por su cuenta.</p>
 *
 * <p>Los constructores de {@link Bolsin} y {@link Remito} resuelven su estado
 * inicial desde el catálogo (D-16), así que los tests usan un doble de
 * {@link EstadoRepository} creado acá, sin levantar Spring.</p>
 */
final class DominioFixtures {

    static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");

    /** 15/11/2026 07:00 en Buenos Aires. */
    static final Clock RELOJ = Clock.fixed(Instant.parse("2026-11-15T10:00:00Z"), ZONA);

    static final LocalDate FECHA = LocalDate.of(2026, 11, 15);

    static final BigDecimal PESO = new BigDecimal("1.500");

    private DominioFixtures() {
    }

    static LocalDateTime ahora() {
        return LocalDateTime.now(RELOJ);
    }

    static LocalDateTime enHoras(long horas) {
        return ahora().plusHours(horas);
    }

    /**
     * Doble del catálogo de estados: responde cualquier nombre y ámbito con un
     * estado nuevo (el constructor solo pide el {@code Creado} de su ámbito).
     */
    static EstadoRepository estadoRepository() {
        EstadoRepository estadoRepository = mock(EstadoRepository.class);
        when(estadoRepository.findByNombreAndAmbito(anyString(), anyString()))
                .thenAnswer(invocacion -> Optional.of(new Estado(invocacion.getArgument(0),
                        invocacion.getArgument(1), invocacion.getArgument(0))));
        return estadoRepository;
    }

    /** Doble del catálogo sin estados: toda búsqueda devuelve vacío. */
    static EstadoRepository estadoRepositoryVacio() {
        return mock(EstadoRepository.class);
    }

    static ComisionMedica comision(String codigo) {
        return new ComisionMedica(codigo, "Comisión " + codigo, "Calle 1", "1234",
                codigo.toLowerCase() + "@ejemplo.gob.ar");
    }

    static Usuario usuario(String nombre) {
        return new Usuario(nombre, "hash-" + nombre);
    }

    static Rol rolEB() {
        return new Rol("EB", "Encargado de Bolsines");
    }

    static Rol rolGCM() {
        return new Rol("GCM", "Gerente de Comisión Médica");
    }

    static Empleado empleado(String usuario, ComisionMedica comisionMedica) {
        return new Empleado("Ana", "Pérez", usuario + "@ejemplo.gob.ar", rolEB(),
                new Usuario(usuario, "hash-" + usuario), comisionMedica);
    }

    static Empleado empleadoGCM(String usuario, ComisionMedica comisionMedica) {
        return new Empleado("Gerardo", "Gómez", usuario + "@ejemplo.gob.ar", rolGCM(),
                new Usuario(usuario, "hash-" + usuario), comisionMedica);
    }

    static Estado estadoBolson(String nombre) {
        return new Estado(nombre, Estado.AMBITO_BOLSIN, nombre);
    }

    static Estado estadoRemito(String nombre) {
        return new Estado(nombre, Estado.AMBITO_REMITO, nombre);
    }

    static Bolsin bolsinCreado(int numero) {
        return bolsinCreado(numero, comision("CMC"), comision("CMJ1"));
    }

    static Bolsin bolsinCreado(int numero, ComisionMedica origen, ComisionMedica destino) {
        return new Bolsin(numero, FECHA, PESO, origen, destino, estadoRepository(),
                empleado("eb", origen), ahora());
    }

    static Bolsin bolsinCerrado(int numero, String precinto) {
        Bolsin bolsin = bolsinCreado(numero);
        bolsin.cerrar(precinto, estadoBolson(Estado.BOLSON_CERRADO), empleado("eb", comision("CMC")), ahora());
        return bolsin;
    }

    static Bolsin bolsinEnviado(int numero, String precinto) {
        Bolsin bolsin = bolsinCerrado(numero, precinto);
        bolsin.enviar(estadoBolson(Estado.BOLSON_ENVIADO), empleado("eb", comision("CMC")), ahora());
        return bolsin;
    }

    static Remito remitoCreado(String numero) {
        return new Remito(numero, FECHA, estadoRepository());
    }

    static Remito remitoEnBolsin(String numero) {
        Remito remito = remitoCreado(numero);
        remito.agregarABolsin(bolsinCreado(2000), estadoRemito(Estado.REMITO_EN_BOLSON_SALIENTE));
        return remito;
    }

    static Remito remitoEnBolsinEnviado(String numero) {
        Remito remito = remitoEnBolsin(numero);
        remito.enviarBolsin(estadoRemito(Estado.REMITO_EN_BOLSON_ENVIADO));
        return remito;
    }
}
