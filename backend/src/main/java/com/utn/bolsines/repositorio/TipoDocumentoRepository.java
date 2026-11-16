package com.utn.bolsines.repositorio;

import com.utn.bolsines.modelo.TipoDocumento;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso al catálogo de tipos de documento (RF-031b, RF-044). */
public interface TipoDocumentoRepository extends JpaRepository<TipoDocumento, Long> {

    /** Tipo de documento por su código (clave natural de la semilla, P-8). */
    Optional<TipoDocumento> findByCodigo(String codigo);
}
