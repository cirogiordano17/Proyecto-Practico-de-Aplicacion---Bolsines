package com.utn.bolsines.repositorio;

import com.utn.bolsines.modelo.Empleado;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso a los empleados y a su asignación (RF-001, RF-007, RF-008, RF-030). */
public interface EmpleadoRepository extends JpaRepository<Empleado, Long> {

    /** Empleado por el nombre de su usuario (RF-001). */
    Optional<Empleado> findByUsuarioNombre(String nombreUsuario);

    /** Empleados asignados a una comisión médica (RF-007, RF-008). */
    List<Empleado> findByAsignadoACodigo(String codigo);

    /**
     * Gerente de Comisión Médica de una comisión destino (RF-030).
     *
     * <p>La relación funcional es uno a uno; {@code findFirst} evita que una
     * semilla con dos GCM en la misma comisión rompa la consulta.</p>
     */
    Optional<Empleado> findFirstByAsignadoACodigoAndRolNombre(String codigo, String rolNombre);
}
