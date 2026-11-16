package com.utn.bolsines.modelo;

import com.utn.bolsines.modelo.excepciones.ErroresDeNegocio.ErrorDeNegocioException;
import com.utn.bolsines.modelo.excepciones.ErroresDeNegocio.TransicionInvalidaException;
import com.utn.bolsines.repositorio.EstadoRepository;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Remito ({@code <<Entity>> Remito} del diagrama del RCU36): agrupa la
 * documentación dirigida a una única comisión médica destino.
 *
 * <p>Atributos del diagrama: {@code fecha} y {@code numero}. Relaciones:
 * {@code estado} (1), {@code bolsin} (navegable, a lo sumo uno) y
 * {@code detalles} (1..*, cada uno apunta a una documentación).</p>
 *
 * <p>La máquina de estados de {@code docs/domain.md} se valida en la entidad y
 * rechaza las transiciones inválidas con una excepción de negocio (D-11). El CU
 * 36 solo lee el estado: no invoca ninguna de estas operaciones (RF-042).</p>
 */
@Entity
@Table(name = "remito")
@Getter
@Setter
@NoArgsConstructor
public class Remito {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDate fecha;

    @Column(nullable = false, unique = true)
    private String numero;

    @ManyToOne(optional = false)
    @JoinColumn(name = "estado_id", nullable = false)
    private Estado estado;

    @ManyToOne
    @JoinColumn(name = "bolsin_id")
    private Bolsin bolsin;

    @OneToMany(mappedBy = "remito", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    private List<DetalleRemito> detalles = new ArrayList<>();

    /**
     * {@code new()}: crea un remito en estado {@code Creado} del ámbito
     * {@code REMITO}, resuelto desde el catálogo de estados (RF-010c, D-16).
     *
     * @throws ErrorDeNegocioException si el catálogo no está disponible o no
     *                                 tiene el estado inicial
     */
    public Remito(String numero, LocalDate fecha, EstadoRepository estadoRepository) {
        if (numero == null || numero.isBlank()) {
            throw new ErrorDeNegocioException("El remito debe tener un número.");
        }
        if (fecha == null) {
            throw new ErrorDeNegocioException("El remito debe registrar su fecha.");
        }
        Estado estadoCreado = resolverEstadoCreado(estadoRepository);
        this.numero = numero;
        this.fecha = fecha;
        this.estado = estadoCreado;
    }

    private static Estado resolverEstadoCreado(EstadoRepository estadoRepository) {
        if (estadoRepository == null) {
            throw new ErrorDeNegocioException("No se puede crear el remito sin el catálogo de estados.");
        }
        return estadoRepository.findByNombreAndAmbito(Estado.REMITO_CREADO, Estado.AMBITO_REMITO)
                .orElseThrow(() -> new ErrorDeNegocioException(
                        "No existe el estado Creado del ámbito REMITO para crear el remito."));
    }

    /** {@code agregarABolsin()}: {@code Creado → EnBolsinSaliente}. */
    public void agregarABolsin(Bolsin bolsin, Estado estadoEnBolsinSaliente) {
        exigirEstadoActual(Estado.REMITO_CREADO, "agregar el remito a un bolsín");
        if (bolsin == null) {
            throw new TransicionInvalidaException("El remito debe indicar el bolsín al que se agrega.");
        }
        validarEstadoDestino(estadoEnBolsinSaliente, Estado.REMITO_EN_BOLSON_SALIENTE);
        this.bolsin = bolsin;
        bolsin.getRemitos().add(this);
        this.estado = estadoEnBolsinSaliente;
    }

    /** {@code quitarDeBolsin()}: {@code EnBolsinSaliente → Creado}. */
    public void quitarDeBolsin(Estado estadoCreado) {
        exigirEstadoActual(Estado.REMITO_EN_BOLSON_SALIENTE, "quitar el remito del bolsín");
        if (bolsin == null) {
            throw new TransicionInvalidaException("El remito no está dentro de un bolsín.");
        }
        validarEstadoDestino(estadoCreado, Estado.REMITO_CREADO);
        bolsin.getRemitos().remove(this);
        this.bolsin = null;
        this.estado = estadoCreado;
    }

    /** {@code enviarBolsin()}: {@code EnBolsinSaliente → EnBolsinEnviado}. */
    public void enviarBolsin(Estado estadoEnBolsinEnviado) {
        exigirEstadoActual(Estado.REMITO_EN_BOLSON_SALIENTE, "enviar el remito dentro del bolsín");
        if (bolsin == null) {
            throw new TransicionInvalidaException("El remito no está dentro de un bolsín.");
        }
        validarEstadoDestino(estadoEnBolsinEnviado, Estado.REMITO_EN_BOLSON_ENVIADO);
        this.estado = estadoEnBolsinEnviado;
    }

    /** {@code recibirYAceptar()}: {@code EnBolsinEnviado → RecibidoYAceptado}. */
    public void recibirYAceptar(Estado estadoRecibidoYAceptado) {
        exigirEstadoActual(Estado.REMITO_EN_BOLSON_ENVIADO, "recibir y aceptar el remito");
        validarEstadoDestino(estadoRecibidoYAceptado, Estado.REMITO_RECIBIDO_ACEPTADO);
        this.estado = estadoRecibidoYAceptado;
    }

    /** {@code recibirYAceptarParcialmente()}: {@code EnBolsinEnviado → RecibidoYAceptadoParcial}. */
    public void recibirYAceptarParcialmente(Estado estadoRecibidoYAceptadoParcial) {
        exigirEstadoActual(Estado.REMITO_EN_BOLSON_ENVIADO, "recibir parcialmente el remito");
        validarEstadoDestino(estadoRecibidoYAceptadoParcial, Estado.REMITO_RECIBIDO_ACEPTADO_PARCIAL);
        this.estado = estadoRecibidoYAceptadoParcial;
    }

    /**
     * {@code recibirYRechazar()}: {@code EnBolsinEnviado → RecibidoYRechazado}.
     *
     * <p>El diagrama transcrito del RCU36 no incluye esta operación porque
     * muestra seis estados de remito, pero {@code docs/domain.md} y el ERS
     * exigen el séptimo ({@code Recibido y rechazado}, D-9). Se agrega solo esta
     * operación para que la transición sea alcanzable; es la desviación
     * documentada en el informe de la tarea T2.</p>
     */
    public void recibirYRechazar(Estado estadoRecibidoYRechazado) {
        exigirEstadoActual(Estado.REMITO_EN_BOLSON_ENVIADO, "recibir y rechazar el remito");
        validarEstadoDestino(estadoRecibidoYRechazado, Estado.REMITO_RECIBIDO_RECHAZADO);
        this.estado = estadoRecibidoYRechazado;
    }

    /** {@code cancelar()}: {@code Creado → Cancelado}; prohibido si está dentro de un bolsín. */
    public void cancelar(Estado estadoCancelado) {
        exigirEstadoActual(Estado.REMITO_CREADO, "cancelar el remito");
        if (bolsin != null) {
            throw new TransicionInvalidaException("No se puede cancelar un remito que está dentro de un bolsín.");
        }
        validarEstadoDestino(estadoCancelado, Estado.REMITO_CANCELADO);
        this.estado = estadoCancelado;
    }

    private void exigirEstadoActual(String esperado, String accion) {
        String actual = estado == null ? null : estado.getNombre();
        if (!esperado.equals(actual)) {
            throw new TransicionInvalidaException(
                    "No se puede " + accion + ": su estado actual es " + actual + ".");
        }
    }

    private void validarEstadoDestino(Estado destino, String nombreEsperado) {
        if (destino == null) {
            throw new TransicionInvalidaException("El estado destino es obligatorio.");
        }
        if (!Estado.AMBITO_REMITO.equals(destino.getAmbito())) {
            throw new TransicionInvalidaException(
                    "El estado " + destino.getNombre() + " no pertenece al ámbito del remito.");
        }
        if (!nombreEsperado.equals(destino.getNombre())) {
            throw new TransicionInvalidaException(
                    "El estado destino no corresponde a la transición de " + nombreEsperado + " del remito.");
        }
    }
}
