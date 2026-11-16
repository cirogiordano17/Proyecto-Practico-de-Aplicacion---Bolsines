package com.utn.bolsines.modelo.excepciones;

/**
 * Errores de negocio del dominio.
 *
 * <p>Se lanzan desde las entidades y los gestores cuando una operación no puede
 * completarse; la capa de API los traduce a un código HTTP (ver plan de la
 * spec 001). No dependen de Spring.</p>
 */
public final class ErroresDeNegocio {

    private ErroresDeNegocio() {
    }

    /** Error de negocio genérico: la operación no puede completarse. */
    public static class ErrorDeNegocioException extends RuntimeException {

        public ErrorDeNegocioException(String mensaje) {
            super(mensaje);
        }
    }

    /** Transición de estado rechazada por la máquina de estados de la entidad. */
    public static class TransicionInvalidaException extends ErrorDeNegocioException {

        public TransicionInvalidaException(String mensaje) {
            super(mensaje);
        }
    }
}
