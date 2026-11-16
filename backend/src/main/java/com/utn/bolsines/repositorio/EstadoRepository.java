package com.utn.bolsines.repositorio;

import com.utn.bolsines.modelo.Estado;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso al catálogo de estados (RF-010, RF-044). */
public interface EstadoRepository extends JpaRepository<Estado, Long> {

    /** Estado por nombre dentro de su ámbito ({@code BOLSON} o {@code REMITO}). */
    Optional<Estado> findByNombreAndAmbito(String nombre, String ambito);
}
