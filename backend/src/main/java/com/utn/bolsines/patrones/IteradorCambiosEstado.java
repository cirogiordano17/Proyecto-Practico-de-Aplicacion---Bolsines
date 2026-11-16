package com.utn.bolsines.patrones;

import com.utn.bolsines.modelo.Bolsin;
import com.utn.bolsines.modelo.CambioEstadoBolsin;
import java.util.Arrays;
import java.util.List;

/**
 * Iterador concreto sobre cambios de estado (RF-010, RF-022, NRF-005).
 *
 * <p>Recorre el arreglo de {@link CambioEstadoBolsin} que le entrega el gestor y
 * permite dos filtros opcionales: solo los cambios vigentes (sin
 * {@code fechaHoraFin}) y, si se indica, los de un bolsín. El caso de datos
 * inconsistente —dos cambios sin fecha de fin— lo resuelve
 * {@link Bolsin#buscarCambioEstadoActual(java.util.List)} (CL-003): este
 * iterador solo informa los cambios que coinciden con el filtro, sin excepción.</p>
 */
public class IteradorCambiosEstado implements IIterador {

    private final Object[] elementos;
    private final boolean soloActuales;
    private final List<CambioEstadoBolsin> cambiosDelBolsil;

    private int posicion = -1;

    /** Iterador sin filtros: recorre todos los cambios recibidos. */
    public IteradorCambiosEstado(Object[] elementos) {
        this(elementos, false, null);
    }

    /** Iterador que puede limitarse a los cambios vigentes. */
    public IteradorCambiosEstado(Object[] elementos, boolean soloActuales) {
        this(elementos, soloActuales, null);
    }

    /**
     * Iterador con los dos filtros.
     *
     * <p>El filtro por bolsín compara la pertenencia al historial del agregado
     * ({@code bolsin.getCambioEstado()}), porque desde T5 {@link CambioEstadoBolsin}
     * ya no guarda una referencia al bolsín.</p>
     *
     * @param elementos      cambios ya materializados por el gestor
     * @param soloActuales   si es {@code true}, solo los cambios sin fecha de fin
     * @param bolsin         si no es nulo, solo los cambios de ese bolsín
     */
    public IteradorCambiosEstado(Object[] elementos, boolean soloActuales, Bolsin bolsin) {
        this.elementos = elementos == null ? new Object[0] : Arrays.copyOf(elementos, elementos.length);
        this.soloActuales = soloActuales;
        this.cambiosDelBolsil = bolsin == null ? null : List.copyOf(bolsin.getCambioEstado());
    }

    @Override
    public void primero() {
        posicion = 0;
        avanzarHastaCoincidencia();
    }

    @Override
    public void siguiente() {
        if (posicion < elementos.length) {
            posicion++;
            avanzarHastaCoincidencia();
        }
    }

    @Override
    public boolean haFinalizado() {
        return posicion < 0 || posicion >= elementos.length;
    }

    @Override
    public boolean comprobarFiltro() {
        if (posicion < 0 || posicion >= elementos.length) {
            return true;
        }
        if (!(elementos[posicion] instanceof CambioEstadoBolsin cambio)) {
            return false;
        }
        if (soloActuales && !cambio.sosActual()) {
            return false;
        }
        return cambiosDelBolsil == null || cambiosDelBolsil.contains(cambio);
    }

    @Override
    public Object elementoActual() {
        return posicion >= 0 && posicion < elementos.length ? elementos[posicion] : null;
    }

    /** Posición actual dentro del arreglo; negativa antes de {@code primero()}. */
    public int getPosicion() {
        return posicion;
    }

    private void avanzarHastaCoincidencia() {
        while (posicion < elementos.length && !comprobarFiltro()) {
            posicion++;
        }
    }
}
