package com.utn.bolsines.api.dto;

/**
 * Cuerpo del interruptor de fallos del simulador de GPS (RF-046, D-4).
 *
 * <p>Permite demostrar A3 sin editar datos a mano: {@code NINGUNO} desactiva el
 * fallo, {@code UN_BOLSIN} deja sin respuesta solo al bolsín indicado en
 * {@code numeroBolsin} y {@code TODOS} deja sin respuesta a todos.</p>
 */
public record FalloGpsRequest(Modo modo, Integer numeroBolsin) {

    /** Modos del interruptor de fallos del simulador. */
    public enum Modo {
        NINGUNO,
        UN_BOLSIN,
        TODOS
    }
}
