package com.utn.bolsines.modelo;

import com.utn.bolsines.modelo.excepciones.ErroresDeNegocio.ErrorDeNegocioException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Sesión de un usuario ({@code <<Entity>> Sesion} del diagrama del RCU36).
 *
 * <p>Atributos del diagrama: {@code fechaHoraInicio} y {@code fechaHoraFin}
 * (nula mientras la sesión está activa). La creación y el cierre de la sesión
 * no figuran en el diagrama: los incorpora la decisión D-7 de la spec 001
 * (login mínimo, ADR-006). El identificador es un UUID que genera el servidor
 * y que el frontend conserva solo en memoria.</p>
 */
@Entity
@Table(name = "sesion")
@Getter
@NoArgsConstructor
public class Sesion {

    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false)
    private LocalDateTime fechaHoraInicio;

    private LocalDateTime fechaHoraFin;

    @ManyToOne(optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    /**
     * Inicia una sesión activa para el usuario.
     *
     * @param usuario          usuario que inicia la sesión
     * @param fechaHoraInicio  instante entregado por el reloj del servidor
     */
    public Sesion(Usuario usuario, LocalDateTime fechaHoraInicio) {
        if (usuario == null) {
            throw new ErrorDeNegocioException("La sesión debe indicar el usuario que la inicia.");
        }
        if (fechaHoraInicio == null) {
            throw new ErrorDeNegocioException("La sesión debe registrar la fecha y hora de inicio.");
        }
        this.id = UUID.randomUUID().toString();
        this.usuario = usuario;
        this.fechaHoraInicio = fechaHoraInicio;
    }

    /** Operación del diagrama (RF-004, RF-007): usuario logueado, o nulo si la sesión está cerrada. */
    public Usuario getUsuarioLogueado() {
        return fechaHoraFin == null ? usuario : null;
    }

    /** Cierra la sesión (RF-005): registra la fecha/hora de fin y deja el identificador inválido. */
    public void cerrar(LocalDateTime fechaHoraFin) {
        if (this.fechaHoraFin != null) {
            throw new ErrorDeNegocioException("La sesión ya está cerrada.");
        }
        if (fechaHoraFin == null) {
            throw new ErrorDeNegocioException("El cierre de la sesión debe registrar la fecha y hora.");
        }
        if (fechaHoraFin.isBefore(this.fechaHoraInicio)) {
            throw new ErrorDeNegocioException("El cierre de la sesión no puede ser anterior a su inicio.");
        }
        this.fechaHoraFin = fechaHoraFin;
    }
}
