package com.utn.bolsines.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Estado posible de un bolsín o de un remito ({@code <<Entity>> Estado} del
 * diagrama del RCU36).
 *
 * <p>Atributos del diagrama: {@code ambito}, {@code descripcion} y
 * {@code nombre}. El ámbito separa los estados de bolsín de los de remito
 * (plan §5, P-5).</p>
 */
@Entity
@Table(name = "estado", uniqueConstraints = @UniqueConstraint(columnNames = {"nombre", "ambito"}))
@Getter
@Setter
@NoArgsConstructor
public class Estado {

    public static final String AMBITO_BOLSIN = "BOLSON";
    public static final String AMBITO_REMITO = "REMITO";

    /** Estados del bolsín de {@code docs/domain.md}: única fuente de los nombres. */
    public static final String BOLSON_CREADO = "Creado";
    public static final String BOLSON_CERRADO = "Cerrado";
    public static final String BOLSON_ENVIADO = "Enviado";
    public static final String BOLSON_RECIBIDO_EN_CM_DESTINO = "RecibidoEnCMDestino";
    public static final String BOLSON_DE_BAJA = "DeBaja";

    /** Estados del remito de {@code docs/domain.md} (D-9). */
    public static final String REMITO_CREADO = "Creado";
    public static final String REMITO_EN_BOLSON_SALIENTE = "EnBolsinSaliente";
    public static final String REMITO_EN_BOLSON_ENVIADO = "EnBolsinEnviado";
    public static final String REMITO_RECIBIDO_ACEPTADO = "RecibidoYAceptado";
    public static final String REMITO_RECIBIDO_ACEPTADO_PARCIAL = "RecibidoYAceptadoParcial";
    public static final String REMITO_RECIBIDO_RECHAZADO = "RecibidoYRechazado";
    public static final String REMITO_CANCELADO = "Cancelado";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String ambito;

    private String descripcion;

    @Column(nullable = false)
    private String nombre;

    public Estado(String nombre, String ambito, String descripcion) {
        this.nombre = nombre;
        this.ambito = ambito;
        this.descripcion = descripcion;
    }

    /** Operación del diagrama (RF-010): indica si el estado es el {@code Enviado} del bolsín. */
    public boolean esEnviado() {
        return BOLSON_ENVIADO.equals(nombre);
    }
}
