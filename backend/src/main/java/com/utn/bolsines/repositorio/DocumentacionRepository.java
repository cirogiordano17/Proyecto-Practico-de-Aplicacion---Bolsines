package com.utn.bolsines.repositorio;

import com.utn.bolsines.modelo.Documentacion;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso a la documentación (RF-031b, RF-044). */
public interface DocumentacionRepository extends JpaRepository<Documentacion, Long> {

    /** Documentación por su número (clave natural de la semilla, P-8). */
    Optional<Documentacion> findByNumero(String numero);
}
