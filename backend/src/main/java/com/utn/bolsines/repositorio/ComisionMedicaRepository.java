package com.utn.bolsines.repositorio;

import com.utn.bolsines.modelo.ComisionMedica;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso a las comisiones médicas (RF-009, RF-024). */
public interface ComisionMedicaRepository extends JpaRepository<ComisionMedica, Long> {

    /** Comisión médica por su código (clave natural de la semilla, P-8). */
    Optional<ComisionMedica> findByCodigo(String codigo);

    /** Todas las comisiones médicas ordenadas por nombre. */
    List<ComisionMedica> findAllByOrderByNombreAsc();
}
