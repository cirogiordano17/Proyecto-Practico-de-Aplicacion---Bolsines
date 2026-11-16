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
 * Comisión médica ({@code <<Entity>> ComisionMedica} del diagrama del RCU36).
 *
 * <p>Atributos del diagrama: {@code codigo}, {@code direccion},
 * {@code correoElectronico}, {@code nombre} y {@code telefono} (5). No
 * almacena latitud ni longitud: las coordenadas solo existen en la respuesta
 * del GPS (plan §5).</p>
 */
@Entity
@Table(name = "comision_medica")
@Getter
@Setter
@NoArgsConstructor
public class ComisionMedica {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String codigo;

    private String direccion;

    private String correoElectronico;

    @Column(nullable = false)
    private String nombre;

    private String telefono;

    public ComisionMedica(String codigo, String nombre, String direccion, String telefono, String correoElectronico) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.direccion = direccion;
        this.telefono = telefono;
        this.correoElectronico = correoElectronico;
    }

    /** Operación del diagrama (RF-009): nombre de la comisión médica. */
    public String getNombre() {
        return nombre;
    }

    /** Operación del diagrama: indica si este es el nombre de la comisión médica. */
    public boolean esTuNombre(String nombre) {
        return nombre != null && nombre.equals(this.nombre);
    }

    /** Operación del diagrama (RF-009, RF-024): código de la comisión médica. */
    public String getCodigo() {
        return codigo;
    }
}
