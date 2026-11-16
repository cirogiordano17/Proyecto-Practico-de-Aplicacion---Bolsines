package com.utn.bolsines.config;

import com.utn.bolsines.modelo.Bolsin;
import com.utn.bolsines.modelo.ComisionMedica;
import com.utn.bolsines.modelo.DetalleRemito;
import com.utn.bolsines.modelo.Documentacion;
import com.utn.bolsines.modelo.Empleado;
import com.utn.bolsines.modelo.Estado;
import com.utn.bolsines.modelo.Remito;
import com.utn.bolsines.modelo.Rol;
import com.utn.bolsines.modelo.TipoDocumento;
import com.utn.bolsines.modelo.Usuario;
import com.utn.bolsines.repositorio.BolsinRepository;
import com.utn.bolsines.repositorio.ComisionMedicaRepository;
import com.utn.bolsines.repositorio.DetalleRemitoRepository;
import com.utn.bolsines.repositorio.DocumentacionRepository;
import com.utn.bolsines.repositorio.EmpleadoRepository;
import com.utn.bolsines.repositorio.EstadoRepository;
import com.utn.bolsines.repositorio.RemitoRepository;
import com.utn.bolsines.repositorio.RolRepository;
import com.utn.bolsines.repositorio.TipoDocumentoRepository;
import com.utn.bolsines.repositorio.UsuarioRepository;
import com.utn.bolsines.servicio.PasswordHasher;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Carga los datos de demostración del CU 36 (RF-044 a RF-046, NRF-008).
 *
 * <p>La semilla se busca por clave natural antes de crear cada entidad. Nunca
 * borra ni recrea: dos ejecuciones dejan exactamente las mismas filas, y las
 * fechas se calculan con el {@link Clock} inyectado solo la primera vez.</p>
 */
@Component
public class BootstrapData implements ApplicationRunner {

    private static final BigDecimal PESO = new BigDecimal("1.500");

    private final ComisionMedicaRepository comisionMedicaRepository;
    private final RolRepository rolRepository;
    private final UsuarioRepository usuarioRepository;
    private final EmpleadoRepository empleadoRepository;
    private final EstadoRepository estadoRepository;
    private final TipoDocumentoRepository tipoDocumentoRepository;
    private final DocumentacionRepository documentacionRepository;
    private final BolsinRepository bolsinRepository;
    private final RemitoRepository remitoRepository;
    private final DetalleRemitoRepository detalleRemitoRepository;
    private final PasswordHasher passwordHasher;
    private final Clock clock;

    public BootstrapData(ComisionMedicaRepository comisionMedicaRepository, RolRepository rolRepository,
                         UsuarioRepository usuarioRepository, EmpleadoRepository empleadoRepository,
                         EstadoRepository estadoRepository, TipoDocumentoRepository tipoDocumentoRepository,
                         DocumentacionRepository documentacionRepository, BolsinRepository bolsinRepository,
                         RemitoRepository remitoRepository, DetalleRemitoRepository detalleRemitoRepository,
                         PasswordHasher passwordHasher, Clock clock) {
        this.comisionMedicaRepository = comisionMedicaRepository;
        this.rolRepository = rolRepository;
        this.usuarioRepository = usuarioRepository;
        this.empleadoRepository = empleadoRepository;
        this.estadoRepository = estadoRepository;
        this.tipoDocumentoRepository = tipoDocumentoRepository;
        this.documentacionRepository = documentacionRepository;
        this.bolsinRepository = bolsinRepository;
        this.remitoRepository = remitoRepository;
        this.detalleRemitoRepository = detalleRemitoRepository;
        this.passwordHasher = passwordHasher;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        cargar();
    }

    /** Ejecuta la semilla completa dentro de la transacción del llamador. */
    @Transactional
    public void cargar() {
        LocalDateTime ahora = LocalDateTime.now(clock).withSecond(0).withNano(0);
        LocalDate hoy = LocalDate.now(clock);

        ComisionMedica cmc = comision("CMC", "Comisión Médica Central",
                "Av. Caseros 2100, CABA", "011-4304-0000", "cmc@cmc.gob.ar");
        ComisionMedica cmj1 = comision("CMJ1", "Comisión Médica Jurisdiccional 1",
                "Av. Calchaquí 3900, Quilmes", "011-4257-0001", "cmj1@cmj1.gob.ar");
        ComisionMedica cmj2 = comision("CMJ2", "Comisión Médica Jurisdiccional 2",
                "Av. Luro 3200, Mar del Plata", "0223-495-0002", "cmj2@cmj2.gob.ar");
        ComisionMedica cmj3 = comision("CMJ3", "Comisión Médica Jurisdiccional 3",
                "Bv. Oroño 1200, Rosario", "0341-472-0003", "cmj3@cmj3.gob.ar");

        Rol eb = rol(Rol.EB, "Encargado de Bolsines");
        Rol ed = rol("ED", "Encargado de Documentación");
        Rol gcm = rol(Rol.GCM, "Gerente de Comisión Médica");

        Usuario usuarioEb = usuario("eb", "CMC");
        Usuario usuarioGcmCmj1 = usuario("gcm.cmj1", "CMJ1");
        Usuario usuarioGcmCmj2 = usuario("gcm.cmj2", "CMJ2");
        Usuario usuarioEbCmj3 = usuario("eb.cmj3", "CMJ3");
        Usuario usuarioEdCmc = usuario("ed.cmc", "CMC");

        Empleado ebCmc = empleado("Ana", "Pérez", "eb@cmc.gob.ar", eb, usuarioEb, cmc);
        Empleado gcmCmj1 = empleado("Gerardo", "Gómez", "gcm.cmj1@cmj1.gob.ar", gcm, usuarioGcmCmj1, cmj1);
        Empleado gcmCmj2 = empleado("Gabriela", "Martínez", "gcm.cmj2@cmj2.gob.ar", gcm, usuarioGcmCmj2, cmj2);
        Empleado ebCmj3 = empleado("Elena", "Benítez", "eb.cmj3@cmj3.gob.ar", eb, usuarioEbCmj3, cmj3);
        empleado("Eduardo", "Díaz", "ed.cmc@cmc.gob.ar", ed, usuarioEdCmc, cmc);

        Map<String, Estado> estados = estadosBolson();
        Map<String, Estado> estadosRemito = estadosRemito();
        TipoDocumento expediente = tipoDocumento("EXP", "Expediente");
        TipoDocumento oficio = tipoDocumento("OFI", "Oficio");

        Documentacion exp1 = documentacion("EXP-2026-0001", expediente, cmc);
        Documentacion exp2 = documentacion("EXP-2026-0002", expediente, cmc);
        Documentacion exp3 = documentacion("EXP-2026-0003", expediente, cmc);
        Documentacion exp4 = documentacion("EXP-2026-0004", expediente, cmc);
        Documentacion exp5 = documentacion("EXP-2026-0005", expediente, cmj1);
        Documentacion exp6 = documentacion("EXP-2026-0006", expediente, cmc);
        Documentacion ofi7 = documentacion("OFI-2026-0007", oficio, cmc);
        Documentacion ofi8 = documentacion("OFI-2026-0008", oficio, cmc);

        LocalDateTime base = ahora.minusDays(3);
        Bolsin b1001 = bolsin(1001, "500101", cmc, cmj1, ebCmc, true, base, estados, hoy);
        Bolsin b1002 = bolsin(1002, "500102", cmc, cmj2, ebCmc, true, base, estados, hoy);
        Bolsin b1003 = bolsin(1003, "500103", cmc, cmj1, ebCmc, true, base, estados, hoy);
        Bolsin b1004 = bolsin(1004, "500104", cmc, cmj2, ebCmc, true, base, estados, hoy);
        Bolsin b1005 = bolsin(1005, "500201", cmj1, cmj3, gcmCmj1, true, base, estados, hoy);
        Bolsin b1006 = bolsin(1006, "500301", cmc, cmj1, ebCmc, false, base, estados, hoy);

        remito("R-7001", b1001, List.of(exp1, ofi7), estadosRemito, hoy);
        remito("R-7002", b1002, List.of(exp2), estadosRemito, hoy);
        remito("R-7003", b1003, List.of(exp3, ofi8), estadosRemito, hoy);
        remito("R-7004", b1004, List.of(exp4), estadosRemito, hoy);
        remito("R-7005", b1005, List.of(exp5), estadosRemito, hoy);
        remito("R-7006", b1006, List.of(exp6), estadosRemito, hoy);
    }

    private ComisionMedica comision(String codigo, String nombre, String direccion, String telefono,
                                    String correo) {
        return comisionMedicaRepository.findByCodigo(codigo)
                .orElseGet(() -> comisionMedicaRepository.save(
                        new ComisionMedica(codigo, nombre, direccion, telefono, correo)));
    }

    private Rol rol(String nombre, String descripcion) {
        return rolRepository.findByNombre(nombre)
                .orElseGet(() -> rolRepository.save(new Rol(nombre, descripcion)));
    }

    private Usuario usuario(String nombre, String clave) {
        return usuarioRepository.findByNombre(nombre)
                .orElseGet(() -> usuarioRepository.save(new Usuario(nombre, passwordHasher.hash(clave))));
    }

    private Empleado empleado(String nombre, String apellido, String email, Rol rol, Usuario usuario,
                              ComisionMedica comision) {
        return empleadoRepository.findByUsuarioNombre(usuario.getNombre())
                .orElseGet(() -> empleadoRepository.save(
                        new Empleado(nombre, apellido, email, rol, usuario, comision)));
    }

    private Map<String, Estado> estadosBolson() {
        return List.of(
                        new Estado(Estado.BOLSON_CREADO, Estado.AMBITO_BOLSIN, "Bolsín creado"),
                        new Estado(Estado.BOLSON_CERRADO, Estado.AMBITO_BOLSIN, "Bolsín cerrado y precintado"),
                        new Estado(Estado.BOLSON_ENVIADO, Estado.AMBITO_BOLSIN, "Bolsín retirado por el correo"),
                        new Estado(Estado.BOLSON_RECIBIDO_EN_CM_DESTINO, Estado.AMBITO_BOLSIN,
                                "Bolsín recibido en la CM destino"),
                        new Estado(Estado.BOLSON_DE_BAJA, Estado.AMBITO_BOLSIN, "Bolsín dado de baja"))
                .stream()
                .map(estado -> estadoRepository.findByNombreAndAmbito(estado.getNombre(), estado.getAmbito())
                        .orElseGet(() -> estadoRepository.save(estado)))
                .collect(Collectors.toMap(Estado::getNombre, Function.identity()));
    }

    private Map<String, Estado> estadosRemito() {
        return List.of(
                        new Estado(Estado.REMITO_CREADO, Estado.AMBITO_REMITO, "Remito creado"),
                        new Estado(Estado.REMITO_EN_BOLSON_SALIENTE, Estado.AMBITO_REMITO,
                                "Remito en bolsín saliente"),
                        new Estado(Estado.REMITO_EN_BOLSON_ENVIADO, Estado.AMBITO_REMITO, "Remito en bolsín enviado"),
                        new Estado(Estado.REMITO_RECIBIDO_ACEPTADO, Estado.AMBITO_REMITO, "Remito recibido y aceptado"),
                        new Estado(Estado.REMITO_RECIBIDO_ACEPTADO_PARCIAL, Estado.AMBITO_REMITO,
                                "Remito recibido y aceptado parcialmente"),
                        new Estado(Estado.REMITO_RECIBIDO_RECHAZADO, Estado.AMBITO_REMITO,
                                "Remito recibido y rechazado"),
                        new Estado(Estado.REMITO_CANCELADO, Estado.AMBITO_REMITO, "Remito cancelado"))
                .stream()
                .map(estado -> estadoRepository.findByNombreAndAmbito(estado.getNombre(), estado.getAmbito())
                        .orElseGet(() -> estadoRepository.save(estado)))
                .collect(Collectors.toMap(Estado::getNombre, Function.identity()));
    }

    private TipoDocumento tipoDocumento(String codigo, String nombre) {
        return tipoDocumentoRepository.findByCodigo(codigo)
                .orElseGet(() -> tipoDocumentoRepository.save(new TipoDocumento(codigo, nombre)));
    }

    private Documentacion documentacion(String numero, TipoDocumento tipo, ComisionMedica origen) {
        return documentacionRepository.findByNumero(numero)
                .orElseGet(() -> documentacionRepository.save(new Documentacion(numero, tipo, origen)));
    }

    private Bolsin bolsin(int numero, String precinto, ComisionMedica origen, ComisionMedica destino,
                          Empleado responsable, boolean enviado, LocalDateTime base,
                          Map<String, Estado> estados, LocalDate fecha) {
        return bolsinRepository.findByNumeroBolsin(numero).orElseGet(() -> {
            LocalDateTime inicio = base.plusMinutes(numero - 1001L);
            Bolsin bolsin = new Bolsin(numero, fecha, PESO, origen, destino, estadoRepository, responsable, inicio);
            bolsin.cerrar(precinto, estados.get(Estado.BOLSON_CERRADO), responsable, inicio.plusHours(1));
            if (enviado) {
                bolsin.enviar(estados.get(Estado.BOLSON_ENVIADO), responsable, inicio.plusHours(2));
            }
            return bolsinRepository.save(bolsin);
        });
    }

    private Remito remito(String numero, Bolsin bolsin, List<Documentacion> documentaciones,
                          Map<String, Estado> estados, LocalDate fecha) {
        Remito existente = remitoRepository.findByNumero(numero).orElse(null);
        if (existente != null) {
            return existente;
        }
        Remito remito = new Remito(numero, fecha, estadoRepository);
        remito.agregarABolsin(bolsin, estados.get(Estado.REMITO_EN_BOLSON_SALIENTE));
        if (bolsin.esEnviado()) {
            remito.enviarBolsin(estados.get(Estado.REMITO_EN_BOLSON_ENVIADO));
        }
        Remito guardado = remitoRepository.save(remito);
        for (Documentacion documentacion : documentaciones) {
            if (detalleRemitoRepository
                    .findByRemitoNumeroAndDocumentacionNumero(numero, documentacion.getNumero()).isEmpty()) {
                detalleRemitoRepository.save(new DetalleRemito(guardado, documentacion));
            }
        }
        return guardado;
    }
}
