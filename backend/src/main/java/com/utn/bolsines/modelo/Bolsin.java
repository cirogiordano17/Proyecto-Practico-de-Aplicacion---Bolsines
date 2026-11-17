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
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Bolsín ({@code <<Entity>> Bolsin} del diagrama del RCU36): unidad de
 * transporte que contiene documentación para una única CM destino.
 *
 * <p>Atributos del diagrama: {@code fecha}, {@code numeroBolsin},
 * {@code numeroPrecinto} y {@code peso}. Relaciones: {@code origen} y
 * {@code destino} (comisión médica), {@code cambioEstado} (historial de estados,
 * 1..*) y {@code remitos} (agregación, 1..*).</p>
 *
 * <p>El estado del bolsín se deriva del {@link CambioEstadoBolsin} vigente
 * (aquel sin {@code fechaHoraFin}); nunca se guarda un estado suelto
 * (NRF-005). Las transiciones de la máquina de estados de
 * {@code docs/domain.md} se validan acá, registran el empleado responsable y la
 * fecha/hora que entrega el llamador, y rechazan las transiciones inválidas con
 * una excepción de negocio (D-11). El CU 36 no invoca ninguna de ellas: solo
 * lee el estado actual (RF-042).</p>
 */
@Entity
@Table(name = "bolsin")
@Getter
@Setter
@NoArgsConstructor
public class Bolsin {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDate fecha;

    @Column(nullable = false, unique = true)
    private int numeroBolsin;

    private String numeroPrecinto;

    @Column(precision = 10, scale = 3)
    private BigDecimal peso;

    @ManyToOne(optional = false)
    @JoinColumn(name = "origen_id", nullable = false)
    private ComisionMedica origen;

    @ManyToOne(optional = false)
    @JoinColumn(name = "destino_id", nullable = false)
    private ComisionMedica destino;

    /**
     * Historial de estados del bolsín. La relación es unidireccional: la FK
     * {@code bolsin_id} vive en {@code cambio_estado_bolsin} y
     * {@link CambioEstadoBolsin} no tiene un atributo que apunte al bolsín.
     */
    @OneToMany(fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JoinColumn(name = "bolsin_id")
    private List<CambioEstadoBolsin> cambioEstado = new ArrayList<>();

    @OneToMany(mappedBy = "bolsin", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    private List<Remito> remitos = new ArrayList<>();

    /**
     * {@code new()}: crea un bolsín en estado {@code Creado} y registra el
     * primer cambio de estado con su responsable y fecha/hora.
     *
     * <p>El estado inicial se resuelve del catálogo persistido por nombre y
     * ámbito (RF-010b, D-16) y se asigna al primer cambio; si no existe, no se
     * construye el bolsín y se lanza un error de negocio.</p>
     */
    public Bolsin(int numeroBolsin, LocalDate fecha, BigDecimal peso, ComisionMedica origen,
                  ComisionMedica destino, EstadoRepository estadoRepository, Empleado responsableCE,
                  LocalDateTime fechaHoraInicio) {
        if (numeroBolsin <= 0) {
            throw new ErrorDeNegocioException("El bolsín debe tener un número mayor que cero.");
        }
        if (fecha == null) {
            throw new ErrorDeNegocioException("El bolsín debe registrar su fecha.");
        }
        if (origen == null || destino == null) {
            throw new ErrorDeNegocioException("El bolsín debe indicar la comisión médica de origen y la de destino.");
        }
        if (responsableCE == null) {
            throw new ErrorDeNegocioException("El bolsín debe registrar el empleado responsable de su creación.");
        }
        if (fechaHoraInicio == null) {
            throw new ErrorDeNegocioException("El bolsín debe registrar la fecha y hora de su creación.");
        }
        Estado estadoCreado = resolverEstadoCreado(estadoRepository);
        this.numeroBolsin = numeroBolsin;
        this.fecha = fecha;
        this.peso = peso;
        this.origen = origen;
        this.destino = destino;
        this.cambioEstado.add(new CambioEstadoBolsin(estadoCreado, responsableCE, fechaHoraInicio));
    }

    private static Estado resolverEstadoCreado(EstadoRepository estadoRepository) {
        if (estadoRepository == null) {
            throw new ErrorDeNegocioException("No se puede crear el bolsín sin el catálogo de estados.");
        }
        return estadoRepository.findByNombreAndAmbito(Estado.BOLSON_CREADO, Estado.AMBITO_BOLSIN)
                .orElseThrow(() -> new ErrorDeNegocioException(
                        "No existe el estado Creado del ámbito BOLSON para crear el bolsín."));
    }

    /**
     * Operación del diagrama (RF-010, RF-011): devuelve, de los candidatos
     * recibidos, los bolsines cuyo origen es la comisión médica indicada.
     */
    public List<Bolsin> obtenerBolsinXCMOrigen(List<Bolsin> candidatos, ComisionMedica comisionMedica) {
        if (candidatos == null || comisionMedica == null) {
            return List.of();
        }
        return candidatos.stream()
                .filter(bolsin -> bolsin != null && bolsin.origen != null)
                .filter(bolsin -> Objects.equals(bolsin.origen.getCodigo(), comisionMedica.getCodigo()))
                .toList();
    }

    /**
     * Operación del diagrama (RF-010): devuelve, de los candidatos recibidos,
     * los bolsines en tránsito, según {@link #esEnviado()}.
     */
    public List<Bolsin> obtenerBolsinesEnviado(List<Bolsin> candidatos) {
        if (candidatos == null) {
            return List.of();
        }
        return candidatos.stream()
                .filter(Objects::nonNull)
                .filter(Bolsin::esEnviado)
                .toList();
    }

    /**
     * Operación del diagrama (RF-022, NRF-005): devuelve el cambio de estado
     * vigente (sin fecha/hora de fin). Si hay más de uno —dato inconsistente—,
     * devuelve el más reciente por fecha/hora de inicio (CL-003).
     */
    public CambioEstadoBolsin buscarCambioEstadoActual(List<CambioEstadoBolsin> cambios) {
        if (cambios == null) {
            return null;
        }
        return cambios.stream()
                .filter(Objects::nonNull)
                .filter(CambioEstadoBolsin::sosActual)
                .max(Comparator.comparing(CambioEstadoBolsin::getFechaHoraInicio))
                .orElse(null);
    }

    /**
     * Operación agregada (RF-010d, D-17): indica si el bolsín está en tránsito.
     *
     * <p>No figura en el diagrama: resuelve el estado por la cadena
     * {@code buscarCambioEstadoActual() → sosActual() → sosEnviado() →
     * esEnviado()} sin que el bolsín guarde ni compare el nombre del estado.</p>
     */
    public boolean esEnviado() {
        CambioEstadoBolsin actual = buscarCambioEstadoActual(this.cambioEstado);
        return actual != null && actual.sosEnviado();
    }

    /** Operación del diagrama (RF-012): comisión médica de destino del bolsín. */
    public ComisionMedica obtenerCMDestino() {
        return destino;
    }

    /**
     * Código de la CM origen, que el adaptador XTR-4500L envía a la API de GPS
     * (agregada por D-18, Anexo A.4).
     */
    public String obtenerCodigoCMOrigen() {
        return origen == null ? null : origen.getCodigo();
    }

    /**
     * Código de la CM destino, que el adaptador NavTrack QX-7A pide a cada
     * bolsín (agregada por D-18, Anexo A.4).
     */
    public String obtenerCodigoCMDestino() {
        return destino == null ? null : destino.getCodigo();
    }

    /** {@code cerrar()}: {@code Creado → Cerrado}; exige el número de precinto. */
    public void cerrar(String numeroPrecinto, Estado estadoCerrado, Empleado responsableCE,
                       LocalDateTime fechaHora) {
        exigirEstadoActual(Estado.BOLSON_CREADO, "cerrar el bolsín");
        exigirPrecinto(numeroPrecinto, "cerrar el bolsín");
        validarEstadoDestino(estadoCerrado, Estado.BOLSON_CERRADO);
        this.numeroPrecinto = numeroPrecinto;
        registrarCambio(estadoCerrado, responsableCE, fechaHora);
    }

    /** {@code reabrir()}: {@code Cerrado → Creado}; exige un precinto nuevo y distinto. */
    public void reabrir(String numeroPrecinto, Estado estadoCreado, Empleado responsableCE,
                        LocalDateTime fechaHora) {
        exigirEstadoActual(Estado.BOLSON_CERRADO, "reabrir el bolsín");
        exigirPrecinto(numeroPrecinto, "reabrir el bolsín");
        if (numeroPrecinto.equals(this.numeroPrecinto)) {
            throw new TransicionInvalidaException(
                    "El bolsín reabierto debe llevar un precinto nuevo y distinto de " + numeroPrecinto + ".");
        }
        validarEstadoDestino(estadoCreado, Estado.BOLSON_CREADO);
        this.numeroPrecinto = numeroPrecinto;
        registrarCambio(estadoCreado, responsableCE, fechaHora);
    }

    /** {@code enviar()}: {@code Cerrado → Enviado}. */
    public void enviar(Estado estadoEnviado, Empleado responsableCE, LocalDateTime fechaHora) {
        exigirEstadoActual(Estado.BOLSON_CERRADO, "enviar el bolsín");
        if (numeroPrecinto == null || numeroPrecinto.isBlank()) {
            throw new TransicionInvalidaException("No se puede enviar el bolsín: no tiene precinto registrado.");
        }
        validarEstadoDestino(estadoEnviado, Estado.BOLSON_ENVIADO);
        registrarCambio(estadoEnviado, responsableCE, fechaHora);
    }

    /** {@code recibir()}: {@code Enviado → RecibidoEnCMDestino}. */
    public void recibir(Estado estadoRecibido, Empleado responsableCE, LocalDateTime fechaHora) {
        exigirEstadoActual(Estado.BOLSON_ENVIADO, "recibir el bolsín");
        validarEstadoDestino(estadoRecibido, Estado.BOLSON_RECIBIDO_EN_CM_DESTINO);
        registrarCambio(estadoRecibido, responsableCE, fechaHora);
    }

    /** {@code darDeBaja()}: {@code Creado → DeBaja} y {@code Cerrado → DeBaja}. */
    public void darDeBaja(Estado estadoDeBaja, Empleado responsableCE, LocalDateTime fechaHora) {
        String actual = nombreEstadoActual();
        boolean sePuedeDarDeBaja = Estado.BOLSON_CREADO.equals(actual) || Estado.BOLSON_CERRADO.equals(actual);
        if (!sePuedeDarDeBaja) {
            throw new TransicionInvalidaException(
                    "No se puede dar de baja el bolsín: su estado actual es " + actual + ".");
        }
        validarEstadoDestino(estadoDeBaja, Estado.BOLSON_DE_BAJA);
        registrarCambio(estadoDeBaja, responsableCE, fechaHora);
    }

    /**
     * {@code modificarBolsin()}: solo se modifica un bolsín {@code Creado} o
     * {@code Cerrado}. Un bolsín {@code Enviado} o {@code DeBaja} no se toca.
     * No cambia el estado, por lo que no registra un cambio de estado.
     */
    public void modificarBolsin(String numeroPrecinto, BigDecimal peso) {
        String actual = nombreEstadoActual();
        boolean sePuedeModificar = Estado.BOLSON_CREADO.equals(actual) || Estado.BOLSON_CERRADO.equals(actual);
        if (!sePuedeModificar) {
            throw new TransicionInvalidaException(
                    "No se puede modificar el bolsín: su estado actual es " + actual + ".");
        }
        if (Estado.BOLSON_CERRADO.equals(actual)) {
            exigirPrecinto(numeroPrecinto, "modificar el bolsín");
        }
        if (numeroPrecinto != null && !numeroPrecinto.isBlank()) {
            this.numeroPrecinto = numeroPrecinto;
        }
        if (peso != null) {
            this.peso = peso;
        }
    }

    private void registrarCambio(Estado destino, Empleado responsableCE, LocalDateTime fechaHora) {
        if (responsableCE == null) {
            throw new TransicionInvalidaException(
                    "La transición del bolsín debe registrar el empleado responsable.");
        }
        if (fechaHora == null) {
            throw new TransicionInvalidaException("La transición del bolsín debe registrar la fecha y hora.");
        }
        CambioEstadoBolsin actual = buscarCambioEstadoActual(cambioEstado);
        if (actual == null) {
            throw new TransicionInvalidaException("El bolsín no tiene un cambio de estado vigente.");
        }
        if (fechaHora.isBefore(actual.getFechaHoraInicio())) {
            throw new TransicionInvalidaException(
                    "La fecha y hora de la transición no puede ser anterior al cambio de estado vigente.");
        }
        actual.setFechaHoraFin(fechaHora);
        cambioEstado.add(new CambioEstadoBolsin(destino, responsableCE, fechaHora));
    }

    private void exigirEstadoActual(String esperado, String accion) {
        String actual = nombreEstadoActual();
        if (!esperado.equals(actual)) {
            throw new TransicionInvalidaException(
                    "No se puede " + accion + ": su estado actual es " + actual + ".");
        }
    }

    private String nombreEstadoActual() {
        Estado actual = estadoActual();
        if (actual == null) {
            throw new TransicionInvalidaException("El bolsín no tiene un cambio de estado vigente.");
        }
        return actual.getNombre();
    }

    private Estado estadoActual() {
        CambioEstadoBolsin actual = buscarCambioEstadoActual(cambioEstado);
        return actual == null ? null : actual.getEstado();
    }

    private void exigirPrecinto(String numeroPrecinto, String accion) {
        if (numeroPrecinto == null || numeroPrecinto.isBlank()) {
            throw new TransicionInvalidaException("Para " + accion + " debe registrar el número de precinto.");
        }
    }

    private void validarEstadoDestino(Estado destino, String nombreEsperado) {
        if (destino == null) {
            throw new TransicionInvalidaException("El estado destino es obligatorio.");
        }
        if (!Estado.AMBITO_BOLSIN.equals(destino.getAmbito())) {
            throw new TransicionInvalidaException(
                    "El estado " + destino.getNombre() + " no pertenece al ámbito del bolsín.");
        }
        exigirEstadoDestino(destino, nombreEsperado);
    }

    private void exigirEstadoDestino(Estado destino, String nombreEsperado) {
        if (destino == null) {
            throw new TransicionInvalidaException("El estado destino es obligatorio.");
        }
        if (!nombreEsperado.equals(destino.getNombre())) {
            throw new TransicionInvalidaException(
                    "El estado destino no corresponde a la transición de " + nombreEsperado + " del bolsín.");
        }
    }

    private boolean esTuCMOrigen(String cMOrigen) {
        return this.origen.esTuNombre(cMOrigen);
    }
}
