package com.utn.bolsines.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Rol de un empleado ({@code <<Entity>> Rol} del diagrama del RCU36).
 *
 * <p>Atributos del diagrama: {@code nombre} y {@code descripcion}.</p>
 */
@Entity
@Table(name = "rol")
@Getter
@Setter
@NoArgsConstructor
public class Rol {

    /**
     * Nombre del rol Encargado de Bolsines (RF-008, CL-001).
     *
     * <p>El diagrama solo declara {@code esGCM()}; el CU 36 compara el nombre de
     * este rol en el gestor, sin agregar una operación {@code esEB()} a la
     * entidad.</p>
     */
    public static final String EB = "EB";

    public static final String GCM = "GCM";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String nombre;

    private String descripcion;

    public Rol(String nombre, String descripcion) {
        this.nombre = nombre;
        this.descripcion = descripcion;
    }

    /** Operación del diagrama (RF-030): indica si es el rol Gerente de Comisión Médica. */
    public boolean esGCM() {
        return GCM.equals(nombre);
    }
}
