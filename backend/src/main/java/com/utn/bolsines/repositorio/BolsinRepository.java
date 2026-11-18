package com.utn.bolsines.repositorio;

import com.utn.bolsines.modelo.Bolsin;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a los bolsines (RF-011, RF-042).
 *
 * <p>El estado del bolsín no es una columna: se deriva del historial
 * {@code cambioEstado} (NRF-005). Por eso no hay una consulta derivada por
 * estado; el filtro por estado y por precinto se resuelve sobre la colección ya
 * cargada, durante el recorrido directo del gestor (RF-022b).</p>
 */
public interface BolsinRepository extends JpaRepository<Bolsin, Long> {

    /**
     * Bolsines de una comisión médica de origen (RF-011).
     *
     * <p>El grafo de entidades trae en una sola consulta el historial de
     * cambios, el estado de cada cambio y las comisiones de origen y destino:
     * el listado lee el cambio vigente de cada bolsín y, sin el grafo, cada
     * lectura dispararía una consulta extra por bolsín (N+1). No incluye
     * {@code remitos} porque solo lo necesita la notificación (RF-031b), que lo
     * obtiene con {@link RemitoRepository} para no encadenar dos colecciones en
     * el mismo grafo.</p>
     */
    @EntityGraph(attributePaths = {"cambioEstado", "cambioEstado.estado", "origen", "destino"})
    List<Bolsin> findByOrigenCodigo(String codigo);

    /**
     * Todos los bolsines, para el loop "Recorrer Bolsines" del análisis
     * (RF-011, D-31): el gestor le pregunta a cada uno si es de la CM del
     * usuario. Usa el mismo grafo que {@link #findByOrigenCodigo(String)} para
     * traer el historial en una sola consulta y evitar N+1.
     */
    @EntityGraph(attributePaths = {"cambioEstado", "cambioEstado.estado", "origen", "destino"})
    List<Bolsin> findAllByOrderByNumeroBolsinAsc();

    /** Bolsín por su número, con su historial y sus comisiones (RF-028, RF-042). */
    @EntityGraph(attributePaths = {"cambioEstado", "cambioEstado.estado", "origen", "destino"})
    Optional<Bolsin> findByNumeroBolsin(int numeroBolsin);
}
