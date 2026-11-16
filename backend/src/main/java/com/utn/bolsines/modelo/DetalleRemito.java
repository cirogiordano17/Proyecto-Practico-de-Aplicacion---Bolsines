package com.utn.bolsines.modelo;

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
 * Detalle de un remito ({@code DetalleRemito} del modelo de dominio).
 *
 * <p>Entidad mínima incorporada por D-12 que vincula un {@link Remito} con una
 * {@link Documentacion}. No tiene operaciones del diagrama del RCU36 ni CU de
 * registro: existe para el modelo y los datos semilla.</p>
 */
@Entity
@Table(name = "detalle_remito")
@Getter
@Setter
@NoArgsConstructor
public class DetalleRemito {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "remito_id", nullable = false)
    private Remito remito;

    @ManyToOne(optional = false)
    @JoinColumn(name = "documentacion_id", nullable = false)
    private Documentacion documentacion;

    public DetalleRemito(Remito remito, Documentacion documentacion) {
        this.remito = remito;
        this.documentacion = documentacion;
    }
}
