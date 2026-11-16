package com.utn.bolsines.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Cambio de estado de un bolsín ({@code <<Entity>> CambioEstadoBolsin} del
 * diagrama del RCU36).
 *
 * <p>Atributos del diagrama: {@code fechaHoraInicio} y {@code fechaHoraFin}
 * (nula mientras el cambio es el vigente). El texto del diagrama dice
 * {@code fecharHoraInicio}/{@code fecharHoraFin}: es un error de tipeo y se
 * implementa con el nombre legible (spec 001, convención de nombres).</p>
 *
 * <p>Relaciones: {@code estado} (1) y {@code responsableCE} (empleado, 1).
 * El vínculo con el bolsín no es un atributo de esta entidad: lo administra
 * {@link Bolsin#getCambioEstado()} con la columna {@code bolsin_id}.</p>
 */
@Entity
@Table(name = "cambio_estado_bolsin")
@Getter
@Setter
@NoArgsConstructor
public class CambioEstadoBolsin {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime fechaHoraInicio;

    private LocalDateTime fechaHoraFin;

    @ManyToOne(optional = false)
    @JoinColumn(name = "estado_id", nullable = false)
    private Estado estado;

    @ManyToOne(optional = false)
    @JoinColumn(name = "responsable_id", nullable = false)
    private Empleado responsableCE;

    public CambioEstadoBolsin(Estado estado, Empleado responsableCE, LocalDateTime fechaHoraInicio) {
        this.estado = estado;
        this.responsableCE = responsableCE;
        this.fechaHoraInicio = fechaHoraInicio;
    }

    /** Operación del diagrama (RF-010, NRF-005): indica si es el cambio vigente. */
    public boolean sosActual() {
        return fechaHoraFin == null;
    }

    /** Operación del diagrama (RF-010): indica si es el cambio vigente y su estado es "Enviado". */
    public boolean sosEnviado() {
        return sosActual() && estado != null && estado.esEnviado();
    }
}
