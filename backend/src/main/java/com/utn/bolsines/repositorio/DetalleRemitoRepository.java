package com.utn.bolsines.repositorio;

import com.utn.bolsines.modelo.DetalleRemito;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso al detalle de los remitos (RF-031b). */
public interface DetalleRemitoRepository extends JpaRepository<DetalleRemito, Long> {

    /** Detalles de documentación de un remito. */
    List<DetalleRemito> findByRemitoNumero(String numero);
}
