package com.utn.bolsines.patrones;

/**
 * Agregado del diagrama con patrones (Anexo A.2, RF-022): crea el iterador de
 * sus elementos.
 *
 * <p>La firma es la literal del diagrama: {@code crearIterador(elementos:
 * Object[]): IIterador}. Los elementos tienen que llegar ya materializados,
 * dentro de la transacción del gestor: un iterador nunca recorre una colección
 * JPA perezosa fuera de la sesión (ADR-005).</p>
 */
public interface IAgregado {

    IIterador crearIterador(Object[] elementos);
}
