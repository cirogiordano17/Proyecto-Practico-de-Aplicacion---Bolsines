package com.utn.bolsines.repositorio;

import com.utn.bolsines.modelo.Sesion;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a las sesiones (RF-004, RF-005). El identificador es el UUID que
 * genera el servidor (P-4), por eso la clave es {@link String}.
 */
public interface SesionRepository extends JpaRepository<Sesion, String> {

    /** Sesión activa (sin fecha/hora de fin) por su identificador. */
    Optional<Sesion> findByIdAndFechaHoraFinIsNull(String id);

    /** Sesión activa de un usuario. */
    Optional<Sesion> findByUsuarioNombreAndFechaHoraFinIsNull(String nombreUsuario);
}
