package com.utn.bolsines.repositorio;

import com.utn.bolsines.modelo.DetalleRemito;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso al detalle de los remitos (RF-031b). */
public interface DetalleRemitoRepository extends JpaRepository<DetalleRemito, Long> {

    /** Detalles de documentación de un remito. */
    List<DetalleRemito> findByRemitoNumero(String numero);

    /** Detalle por remito y documentación (clave natural de la semilla, P-8). */
    Optional<DetalleRemito> findByRemitoNumeroAndDocumentacionNumero(String numeroRemito, String numeroDocumentacion);
}
