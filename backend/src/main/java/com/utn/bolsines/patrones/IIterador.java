package com.utn.bolsines.patrones;

/**
 * Iterador del diagrama con patrones (Anexo A.2, RF-022).
 *
 * <p>El diagrama declara el atributo {@code posicion: int}; una interfaz Java no
 * tiene estado, así que cada iterador concreto lo mantiene como campo propio y
 * la entidad nunca guarda la posición (D-P2).</p>
 *
 * <p>Protocolo de uso: {@code primero()} y después {@code while
 * (!haFinalizado()) { elementoActual(); ...; siguiente(); }}. Antes de
 * {@code primero()} no hay posición actual y {@code haFinalizado()} devuelve
 * verdadero.</p>
 */
public interface IIterador {

    /** Ubica el iterador en el primer elemento que cumpla los filtros activos. */
    void primero();

    /** Avanza al siguiente elemento que cumpla los filtros activos. */
    void siguiente();

    /** Indica si el recorrido terminó (no queda ningún elemento por visitar). */
    boolean haFinalizado();

    /**
     * Decide si el elemento de la posición actual cumple los filtros activos.
     *
     * <p>Es el único lugar donde vive el filtro (RF-023, RF-024, RF-025): el
     * iterador lo evalúa al avanzar y saltea los elementos que no lo cumplen.
     * Sin filtros activos devuelve verdadero.</p>
     */
    boolean comprobarFiltro();

    /** Devuelve el elemento de la posición actual, o {@code null} si no hay uno. */
    Object elementoActual();
}
