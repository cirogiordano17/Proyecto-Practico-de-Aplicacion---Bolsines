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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Carga los datos de demostración del CU 36 (RF-044 a RF-046, NRF-008),
 * alineados con la API de GPS de la cátedra (D-21).
 *
 * <p>La semilla se busca por clave natural antes de crear cada entidad. Nunca
 * borra ni recrea: dos ejecuciones dejan exactamente las mismas filas, y las
 * fechas se calculan con el {@link Clock} inyectado solo la primera vez. Para
 * pasar de la semilla de la revisión 1 se borra la base local una única vez
 * (RF-045b): esta clase no borra datos.</p>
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

    /**
     * Comisiones médicas de la API de GPS de la cátedra (D-21): código, nombre,
     * dirección y teléfono. Los códigos deben coincidir con los de la API.
     */
    private static final String[][] COMISIONES = {
            {"CM-CBA-01", "Comisión Médica Córdoba 1", "Av. Colón 1200, Córdoba", "0351-422-0101"},
            {"CM-ROS-02", "Comisión Médica Rosario 2", "Bv. Oroño 1200, Rosario", "0341-472-0202"},
            {"CM-MDZ-03", "Comisión Médica Mendoza 3", "Av. San Martín 900, Mendoza", "0261-423-0303"},
            {"CM-BA-01", "Comisión Médica Buenos Aires 1", "Av. Caseros 2100, CABA", "011-4304-0101"},
            {"CM-TUC-01", "Comisión Médica Tucumán 1", "Av. Mate de Luna 1800, San Miguel de Tucumán",
                    "0381-421-0101"},
            {"CM-SLA-01", "Comisión Médica Salta 1", "Av. Belgrano 700, Salta", "0387-431-0101"},
            {"CM-JUJ-01", "Comisión Médica Jujuy 1", "Av. 19 de Abril 500, San Salvador de Jujuy",
                    "0388-422-0101"},
            {"CM-NQN-01", "Comisión Médica Neuquén 1", "Av. Argentina 300, Neuquén", "0299-443-0101"},
            {"CM-MDQ-01", "Comisión Médica Mar del Plata 1", "Av. Luro 3200, Mar del Plata", "0223-495-0101"},
            {"CM-LPL-01", "Comisión Médica La Plata 1", "Calle 7 nro. 800, La Plata", "0221-421-0101"},
            {"CM-CBA-02", "Comisión Médica Córdoba 2", "Av. Vélez Sarsfield 1500, Córdoba", "0351-422-0202"}};

    /**
     * Bolsines: número, CM origen, CM destino y si quedan {@code Enviado}. Del
     * 101 al 110 son los de la API de la cátedra, con su mismo origen y destino;
     * 111 y 112 no existen en la API (A3 parcial y filtros) y 113 queda Cerrado.
     */
    private static final Object[][] BOLSINES = {
            {101, "CM-CBA-01", "CM-ROS-02", true}, {102, "CM-ROS-02", "CM-MDZ-03", true},
            {103, "CM-MDZ-03", "CM-BA-01", true}, {104, "CM-BA-01", "CM-CBA-01", true},
            {105, "CM-TUC-01", "CM-SLA-01", true}, {106, "CM-SLA-01", "CM-JUJ-01", true},
            {107, "CM-NQN-01", "CM-MDQ-01", true}, {108, "CM-MDQ-01", "CM-BA-01", true},
            {109, "CM-LPL-01", "CM-CBA-01", true}, {110, "CM-CBA-02", "CM-ROS-02", true},
            {111, "CM-CBA-01", "CM-MDZ-03", true}, {112, "CM-CBA-01", "CM-ROS-02", true},
            {113, "CM-CBA-01", "CM-ROS-02", false}};

    /** Bolsines que llevan además un oficio en su remito. */
    private static final List<Integer> CON_OFICIO = List.of(101, 112);

    /** CM sin bolsines de origen cuyo EB demuestra A1 (RF-046). */
    private static final String CM_A1 = "CM-JUJ-01";

    /** CM del Encargado de Documentación de CL-001. */
    private static final String CM_ED = "CM-CBA-01";

    /** Ejecuta la semilla completa dentro de la transacción del llamador. */
    @Transactional
    public void cargar() {
        LocalDateTime ahora = LocalDateTime.now(clock).withSecond(0).withNano(0);
        LocalDate hoy = LocalDate.now(clock);

        Map<String, ComisionMedica> comisiones = new LinkedHashMap<>();
        for (String[] datos : COMISIONES) {
            comisiones.put(datos[0], comision(datos[0], datos[1], datos[2], datos[3],
                    "mesa@" + datos[0].toLowerCase(Locale.ROOT) + ".gob.ar"));
        }

        Rol eb = rol(Rol.EB, "Encargado de Bolsines");
        Rol ed = rol("ED", "Encargado de Documentación");
        Rol gcm = rol(Rol.GCM, "Gerente de Comisión Médica");

        Set<String> origenes = new LinkedHashSet<>();
        Set<String> destinos = new LinkedHashSet<>();
        for (Object[] datos : BOLSINES) {
            origenes.add((String) datos[1]);
            destinos.add((String) datos[2]);
        }
        origenes.add(CM_A1);

        Map<String, Empleado> encargados = new LinkedHashMap<>();
        for (String codigo : origenes) {
            encargados.put(codigo, empleadoDeDemostracion("eb", "Encargado de Bolsines", eb, comisiones.get(codigo)));
        }
        for (String codigo : destinos) {
            empleadoDeDemostracion("gcm", "Gerente", gcm, comisiones.get(codigo));
        }
        empleadoDeDemostracion("ed", "Encargado de Documentación", ed, comisiones.get(CM_ED));

        Map<String, Estado> estados = estadosBolson();
        Map<String, Estado> estadosRemito = estadosRemito();
        TipoDocumento expediente = tipoDocumento("EXP", "Expediente");
        TipoDocumento oficio = tipoDocumento("OFI", "Oficio");

        LocalDateTime base = ahora.minusDays(3);
        for (Object[] datos : BOLSINES) {
            int numero = (Integer) datos[0];
            ComisionMedica origen = comisiones.get((String) datos[1]);
            ComisionMedica destino = comisiones.get((String) datos[2]);
            Bolsin bolsin = bolsin(numero, "600" + numero, origen, destino, encargados.get(origen.getCodigo()),
                    (Boolean) datos[3], base, estados, hoy);
            List<Documentacion> documentaciones = new ArrayList<>();
            documentaciones.add(documentacion("EXP-2026-0" + numero, expediente, origen));
            if (CON_OFICIO.contains(numero)) {
                documentaciones.add(documentacion("OFI-2026-0" + numero, oficio, origen));
            }
            remito("R-7" + numero, bolsin, documentaciones, estadosRemito, hoy);
        }
    }

    /**
     * Usuario y empleado de demostración: usuario = rol + código de CM en
     * minúsculas, contraseña = código de CM (regla de la spec) y correo
     * {@code usuario@codigo.gob.ar}.
     */
    private Empleado empleadoDeDemostracion(String prefijo, String nombre, Rol rol, ComisionMedica comision) {
        String codigo = comision.getCodigo();
        String nombreUsuario = prefijo + "." + codigo.toLowerCase(Locale.ROOT);
        Usuario usuario = usuario(nombreUsuario, codigo);
        return empleado(nombre, codigo, nombreUsuario + "@" + codigo.toLowerCase(Locale.ROOT) + ".gob.ar",
                rol, usuario, comision);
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
            LocalDateTime inicio = base.plusMinutes(numero - 101L);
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
