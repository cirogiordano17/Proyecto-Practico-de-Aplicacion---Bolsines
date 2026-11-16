package com.utn.bolsines.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Documentación que viaja en un bolsín ({@code Documentacion} del modelo de
 * dominio).
 *
 * <p>Entidad mínima incorporada por D-12: no tiene operaciones del diagrama del
 * RCU36 ni CU de registro. Sus relaciones son {@code tipoDocumento} y
 * {@code cmOrigen} (comisión médica de origen). Alimenta el detalle del correo
 * al GCM (RF-031b) y los datos semilla (RF-044).</p>
 */
@Entity
@Table(name = "documentacion")
@Getter
@Setter
@NoArgsConstructor
public class Documentacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String numero;

    @ManyToOne(optional = false)
    @JoinColumn(name = "tipo_documento_id", nullable = false)
    private TipoDocumento tipoDocumento;

    @ManyToOne(optional = false)
    @JoinColumn(name = "cm_origen_id", nullable = false)
    private ComisionMedica cmOrigen;

    public Documentacion(String numero, TipoDocumento tipoDocumento, ComisionMedica cmOrigen) {
        this.numero = numero;
        this.tipoDocumento = tipoDocumento;
        this.cmOrigen = cmOrigen;
    }
}
