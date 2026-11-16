package com.utn.bolsines.repositorio;

import com.utn.bolsines.modelo.Usuario;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso a los usuarios (RF-001, RF-002). */
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    /** Usuario por su nombre de login. */
    Optional<Usuario> findByNombre(String nombre);
}
