package com.utn.bolsines.repositorio;

import com.utn.bolsines.modelo.CambioEstadoBolsin;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Acceso al historial de estados de los bolsines (RF-010, RF-022).
 *
 * <p>El historial es unidireccional: {@link CambioEstadoBolsin} no tiene un
 * atributo que apunte al bolsín, la FK {@code bolsin_id} la administra
 * {@code Bolsin.cambioEstado}. Por eso las consultas se escriben en JPQL sobre
 * el agregado y no como consultas derivadas por {@code bolsinId}.</p>
 *
 * <p>El cambio vigente es el que no tiene {@code fechaHoraFin}. Si hubiera más
 * de uno —dato inconsistente, CL-003— se toma el más reciente por
 * {@code fechaHoraInicio}, por eso las consultas ordenan descendente.</p>
 */
public interface CambioEstadoBolsinRepository extends JpaRepository<CambioEstadoBolsin, Long> {

    /** Historial completo de un bolsín, del cambio más reciente al más antiguo (RF-010, CL-003). */
    @Query("select c from Bolsin b join b.cambioEstado c where b.id = :bolsinId order by c.fechaHoraInicio desc")
    List<CambioEstadoBolsin> findByBolsinIdOrderByFechaHoraInicioDesc(@Param("bolsinId") Long bolsinId);

    /** Cambios vigentes de un bolsín, del más reciente al más antiguo (NRF-005, CL-003). */
    @Query("select c from Bolsin b join b.cambioEstado c "
            + "where b.id = :bolsinId and c.fechaHoraFin is null order by c.fechaHoraInicio desc")
    List<CambioEstadoBolsin> findVigentesPorBolsin(@Param("bolsinId") Long bolsinId);

    /**
     * Cambio vigente de un bolsín. Es un método por defecto —no una consulta
     * derivada— porque el agregado puede tener más de un vigente (CL-003) y se
     * toma el primero de la lista ordenada.
     */
    default Optional<CambioEstadoBolsin> findFirstByBolsinIdAndFechaHoraFinIsNullOrderByFechaHoraInicioDesc(
            Long bolsinId) {
        return findVigentesPorBolsin(bolsinId).stream().findFirst();
    }
}
