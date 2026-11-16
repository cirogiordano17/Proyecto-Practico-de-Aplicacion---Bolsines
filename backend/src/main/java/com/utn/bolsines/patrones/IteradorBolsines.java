package com.utn.bolsines.patrones;

import com.utn.bolsines.modelo.Bolsin;
import java.util.Arrays;

/**
 * Iterador concreto sobre bolsines (RF-022 a RF-027).
 *
 * <p>Recorre el arreglo que le entrega el gestor y resuelve los dos filtros
 * opcionales en {@link #comprobarFiltro()}: número de precinto vigente con
 * coincidencia exacta, normalizando espacios y ceros a la izquierda (D-10), y
 * CM destino por código. Con los dos filtros activos se combinan con Y lógico
 * (RF-025) y, sin filtros, se recorren todos los bolsines (RF-026).</p>
 *
 * <p>Un precinto no numérico no coincide con nada y no lanza excepción: el
 * formato inválido lo informa la API (CL-006, T7). Un bolsín sin precinto no
 * aparece al filtrar por precinto (CL-009), pero sí se recorre sin ese
 * filtro.</p>
 */
public class IteradorBolsines implements IIterador {

    private final Object[] elementos;
    private final boolean hayFiltroPrecinto;
    private final String precintoBuscado;
    private final boolean hayFiltroDestino;
    private final String codigoCMDestinoBuscado;

    private int posicion = -1;

    /** Iterador sin filtros: recorre todos los bolsines recibidos (RF-026). */
    public IteradorBolsines(Object[] elementos) {
        this(elementos, null, null);
    }

    /**
     * Iterador con filtros opcionales; un filtro nulo o en blanco queda
     * desactivado.
     *
     * @param elementos        bolsines ya materializados por el gestor
     * @param numeroPrecinto   precinto a filtrar, con o sin espacios y ceros a la izquierda
     * @param codigoCMDestino  código de la CM destino a filtrar
     */
    public IteradorBolsines(Object[] elementos, String numeroPrecinto, String codigoCMDestino) {
        this.elementos = elementos == null ? new Object[0] : Arrays.copyOf(elementos, elementos.length);
        this.hayFiltroPrecinto = numeroPrecinto != null && !numeroPrecinto.isBlank();
        this.precintoBuscado = hayFiltroPrecinto ? normalizarPrecinto(numeroPrecinto) : null;
        this.hayFiltroDestino = codigoCMDestino != null && !codigoCMDestino.isBlank();
        this.codigoCMDestinoBuscado = hayFiltroDestino ? codigoCMDestino.trim() : null;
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
        if (!(elementos[posicion] instanceof Bolsin bolsin)) {
            return false;
        }
        if (hayFiltroPrecinto && !coincidePrecinto(bolsin)) {
            return false;
        }
        return !hayFiltroDestino || coincideCMDestino(bolsin);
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

    private boolean coincidePrecinto(Bolsin bolsin) {
        if (precintoBuscado == null) {
            // El valor ingresado no es numérico: no coincide con ningún bolsín (CL-006).
            return false;
        }
        String precintoDelBolsin = normalizarPrecinto(bolsin.getNumeroPrecinto());
        return precintoBuscado.equals(precintoDelBolsin);
    }

    private boolean coincideCMDestino(Bolsin bolsin) {
        return bolsin.getDestino() != null && codigoCMDestinoBuscado.equals(bolsin.getDestino().getCodigo());
    }

    /**
     * Normaliza un precinto: sin espacios exteriores y sin ceros a la izquierda.
     *
     * @return el número normalizado, o {@code null} si está vacío o no es numérico
     */
    private static String normalizarPrecinto(String precinto) {
        if (precinto == null) {
            return null;
        }
        String sinEspacios = precinto.trim();
        if (sinEspacios.isEmpty()) {
            return null;
        }
        int inicio = 0;
        while (inicio < sinEspacios.length() - 1 && sinEspacios.charAt(inicio) == '0') {
            inicio++;
        }
        String sinCeros = sinEspacios.substring(inicio);
        return sinCeros.matches("[0-9]+") ? sinCeros : null;
    }
}
