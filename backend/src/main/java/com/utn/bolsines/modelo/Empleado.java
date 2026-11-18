package com.utn.bolsines.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.util.Objects;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Empleado ({@code <<Entity>> Empleado} del diagrama del RCU36).
 *
 * <p>Atributos del diagrama: {@code apellido}, {@code email} y {@code nombre}.
 * Relaciones: {@code rol} (1), {@code usuario} (1..1) y {@code asignadoA}
 * (comisión médica).</p>
 */
@Entity
@Table(name = "empleado")
@Getter
@Setter
@NoArgsConstructor
public class Empleado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String apellido;

    private String email;

    private String nombre;

    @ManyToOne(optional = false)
    @JoinColumn(name = "rol_id", nullable = false)
    private Rol rol;

    @OneToOne(optional = false)
    @JoinColumn(name = "usuario_id", nullable = false, unique = true)
    private Usuario usuario;

    @ManyToOne
    @JoinColumn(name = "asignado_a_id")
    private ComisionMedica asignadoA;

    public Empleado(String nombre, String apellido, String email, Rol rol, Usuario usuario, ComisionMedica asignadoA) {
        this.nombre = nombre;
        this.apellido = apellido;
        this.email = email;
        this.rol = rol;
        this.usuario = usuario;
        this.asignadoA = asignadoA;
    }

    /** Operación del diagrama (RF-030): correo electrónico del empleado. */
    public String getEmail() {
        return email;
    }

    /** Operación del diagrama (RF-030): indica si el empleado es Gerente de Comisión Médica. */
    public boolean sosGCM() {
        return rol != null && rol.esGCM();
    }

    /**
     * Operación del diagrama (RF-007, D-31): nombre y código de la CM a la que
     * está asignado, que pide a la comisión con {@code getNombre()} y
     * {@code getCodigo()} como en la dinámica del análisis.
     *
     * @return nombre y código de la CM, o {@code null} si no tiene asignación
     */
    public DatosCM obtenerNombreCM() {
        return asignadoA == null ? null : new DatosCM(asignadoA.getNombre(), asignadoA.getCodigo());
    }

    /** Nombre y código de la CM asignada, tal como los devuelve {@link #obtenerNombreCM()}. */
    public record DatosCM(String nombre, String codigo) {
    }

    /** Operación del diagrama (RF-001): indica si el empleado es el usuario indicado. */
    public boolean esTuUsuario(Usuario usuario) {
        return usuario != null && esTuUsuario(usuario.getNombre());
    }

    /** Operación del diagrama (RF-001): compara por nombre de usuario. */
    public boolean esTuUsuario(String nombreUsuario) {
        return usuario != null && usuario.getNombre() != null && usuario.getNombre().equals(nombreUsuario);
    }

    /** Operación del diagrama (RF-008): indica si el empleado está asignado a esa CM. */
    public boolean esTuCM(ComisionMedica comisionMedica) {
        if (asignadoA == null || comisionMedica == null) {
            return false;
        }
        return Objects.equals(asignadoA.getCodigo(), comisionMedica.getCodigo());
    }
}
