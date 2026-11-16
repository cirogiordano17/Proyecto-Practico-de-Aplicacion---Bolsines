package com.utn.bolsines.repositorio;

import com.utn.bolsines.modelo.Rol;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso a los roles (RF-008, RF-044). */
public interface RolRepository extends JpaRepository<Rol, Long> {

    /** Rol por su nombre ({@code EB}, {@code GCM}, {@code ED}). */
    Optional<Rol> findByNombre(String nombre);
}
