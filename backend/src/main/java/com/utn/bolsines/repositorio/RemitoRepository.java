package com.utn.bolsines.repositorio;

import com.utn.bolsines.modelo.Remito;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso a los remitos de un bolsín (RF-031b, RF-042). */
public interface RemitoRepository extends JpaRepository<Remito, Long> {

    /**
     * Remitos que viajan en un bolsín, con su detalle de documentación en una
     * sola consulta: la notificación al GCM (RF-031b) recorre cada detalle y la
     * documentación con su tipo, y sin el grafo habría una consulta por remito.
     */
    @EntityGraph(attributePaths = {"detalles"})
    List<Remito> findByBolsinNumeroBolsin(int numeroBolsin);
}
