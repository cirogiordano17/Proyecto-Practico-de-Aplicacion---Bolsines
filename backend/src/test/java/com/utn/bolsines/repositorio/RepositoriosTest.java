package com.utn.bolsines.repositorio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.utn.bolsines.modelo.Bolsin;
import com.utn.bolsines.modelo.CambioEstadoBolsin;
import com.utn.bolsines.modelo.ComisionMedica;
import com.utn.bolsines.modelo.DetalleRemito;
import com.utn.bolsines.modelo.Documentacion;
import com.utn.bolsines.modelo.Empleado;
import com.utn.bolsines.modelo.Estado;
import com.utn.bolsines.modelo.Remito;
import com.utn.bolsines.modelo.Rol;
import com.utn.bolsines.modelo.Sesion;
import com.utn.bolsines.modelo.TipoDocumento;
import com.utn.bolsines.modelo.Usuario;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

/**
 * Consultas derivadas que sostienen el CU 36 (RF-011, RF-023, RF-028, RF-030,
 * RF-031b, RF-044) y el {@code @EntityGraph} del listado.
 *
 * <p>Usa H2 en memoria (perfil {@code test}): no toca {@code backend/data/}.</p>
 */
@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class RepositoriosTest {

    private static final LocalDate FECHA = LocalDate.of(2026, 11, 15);
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 15, 8, 0);
    private static final BigDecimal PESO = new BigDecimal("1.500");

    @Autowired
    private TestEntityManager em;

    @Autowired
    private BolsinRepository bolsinRepository;

    @Autowired
    private CambioEstadoBolsinRepository cambioEstadoBolsinRepository;

    @Autowired
    private RemitoRepository remitoRepository;

    @Autowired
    private EstadoRepository estadoRepository;

    @Autowired
    private ComisionMedicaRepository comisionMedicaRepository;

    @Autowired
    private EmpleadoRepository empleadoRepository;

    @Autowired
    private RolRepository rolRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private SesionRepository sesionRepository;

    @Autowired
    private DocumentacionRepository documentacionRepository;

    @Autowired
    private DetalleRemitoRepository detalleRemitoRepository;

    @Autowired
    private TipoDocumentoRepository tipoDocumentoRepository;

    private Bolsin bolsin1001;
    private Sesion sesionActiva;
    private Sesion sesionCerrada;

    @BeforeEach
    void prepararEscenario() {
        ComisionMedica cmc = persistirComision("CMC");
        ComisionMedica cmj1 = persistirComision("CMJ1");
        ComisionMedica cmj3 = persistirComision("CMJ3");

        Rol rolEB = persistirRol("EB", "Encargado de Bolsines");
        Rol rolGCM = persistirRol(Rol.GCM, "Gerente de Comisión Médica");

        Empleado eb = persistirEmpleado("Ana", "Pérez", "eb", rolEB, cmc);
        Empleado gerenteCmj1 = persistirEmpleado("Gerardo", "Gómez", "gcm.cmj1", rolGCM, cmj1);

        persistirEstado(Estado.BOLSON_CREADO, Estado.AMBITO_BOLSIN);
        Estado bolsonCerrado = persistirEstado(Estado.BOLSON_CERRADO, Estado.AMBITO_BOLSIN);
        Estado bolsonEnviado = persistirEstado(Estado.BOLSON_ENVIADO, Estado.AMBITO_BOLSIN);
        persistirEstado(Estado.REMITO_CREADO, Estado.AMBITO_REMITO);
        Estado remitoEnBolsinSaliente = persistirEstado(Estado.REMITO_EN_BOLSON_SALIENTE, Estado.AMBITO_REMITO);
        Estado remitoEnBolsinEnviado = persistirEstado(Estado.REMITO_EN_BOLSON_ENVIADO, Estado.AMBITO_REMITO);

        // Bolsín 1001: CMC → CMJ1, cerrado y enviado (tres cambios de estado).
        bolsin1001 = new Bolsin(1001, FECHA, PESO, cmc, cmj1, estadoRepository, eb, AHORA);
        bolsin1001.cerrar("500101", bolsonCerrado, eb, AHORA.plusHours(1));
        bolsin1001.enviar(bolsonEnviado, eb, AHORA.plusHours(2));
        bolsin1001 = bolsinRepository.save(bolsin1001);

        // Bolsín 1005: CMJ1 → CMJ3, todavía creado.
        bolsinRepository.save(new Bolsin(1005, FECHA, PESO, cmj1, cmj3, estadoRepository, eb, AHORA));

        TipoDocumento expediente = persistirTipoDocumento("EXP", "Expediente");
        Documentacion documentacion = persistirDocumentacion("EXP-2026-0001", expediente, cmc);

        Remito remito = new Remito("R-7001", FECHA, estadoRepository);
        remito.agregarABolsin(bolsin1001, remitoEnBolsinSaliente);
        remito.enviarBolsin(remitoEnBolsinEnviado);
        remito.getDetalles().add(new DetalleRemito(remito, documentacion));
        remitoRepository.save(remito);

        sesionActiva = sesionRepository.save(new Sesion(eb.getUsuario(), AHORA));
        Sesion cerrada = new Sesion(gerenteCmj1.getUsuario(), AHORA);
        cerrada.cerrar(AHORA.plusMinutes(30));
        sesionCerrada = sesionRepository.save(cerrada);

        em.flush();
        em.clear();
    }

    @Test
    void elListadoPorCMOrigenTraeElHistorialYLosDatosDeDestino() {
        List<Bolsin> deLaCmc = bolsinRepository.findByOrigenCodigo("CMC");

        assertEquals(1, deLaCmc.size());
        Bolsin bolsin = deLaCmc.get(0);
        assertEquals(1001, bolsin.getNumeroBolsin());
        assertTrue(Hibernate.isInitialized(bolsin.getCambioEstado()),
                "el historial debe venir cargado con el bolsín");
        assertEquals(3, bolsin.getCambioEstado().size());
        assertEquals("CMC", bolsin.getOrigen().getCodigo());
        assertEquals("CMJ1", bolsin.getDestino().getCodigo());

        CambioEstadoBolsin actual = bolsin.buscarCambioEstadoActual(bolsin.getCambioEstado());
        assertNotNull(actual);
        assertEquals(Estado.BOLSON_ENVIADO, actual.getEstado().getNombre());
        assertEquals(AHORA.plusHours(2), actual.getFechaHoraInicio());
        assertTrue(bolsin.esEnviado(), "el cambio vigente del bolsín 1001 es Enviado");

        List<Bolsin> deLaCmj1 = bolsinRepository.findByOrigenCodigo("CMJ1");
        assertEquals(1, deLaCmj1.size());
        assertEquals(1005, deLaCmj1.get(0).getNumeroBolsin());
        assertTrue(bolsinRepository.findByOrigenCodigo("CMJ3").isEmpty());
    }

    @Test
    void elBolsilSeBuscaPorSuNumero() {
        Optional<Bolsin> encontrado = bolsinRepository.findByNumeroBolsin(1001);

        assertTrue(encontrado.isPresent());
        assertTrue(Hibernate.isInitialized(encontrado.get().getCambioEstado()));
        assertEquals("CMJ1", encontrado.get().getDestino().getCodigo());
        assertTrue(bolsinRepository.findByNumeroBolsin(9999).isEmpty());
    }

    @Test
    void elHistorialSeLeeDelMasRecienteAlMasAntiguoYElVigenteNoTieneFin() {
        Long bolsinId = bolsin1001.getId();

        List<CambioEstadoBolsin> historial =
                cambioEstadoBolsinRepository.findByBolsinIdOrderByFechaHoraInicioDesc(bolsinId);

        assertEquals(3, historial.size());
        assertEquals(Estado.BOLSON_ENVIADO, historial.get(0).getEstado().getNombre());
        assertEquals(Estado.BOLSON_CREADO, historial.get(2).getEstado().getNombre());
        assertTrue(historial.get(0).sosActual());
        assertFalse(historial.get(2).sosActual());

        Optional<CambioEstadoBolsin> vigente = cambioEstadoBolsinRepository
                .findFirstByBolsinIdAndFechaHoraFinIsNullOrderByFechaHoraInicioDesc(bolsinId);
        assertTrue(vigente.isPresent());
        assertEquals(Estado.BOLSON_ENVIADO, vigente.get().getEstado().getNombre());
        assertEquals(AHORA.plusHours(2), vigente.get().getFechaHoraInicio());
    }

    @Test
    void cadaCambioDeEstadoGuardaLaFkDelBolsil() {
        Number cambios = (Number) em.getEntityManager()
                .createNativeQuery("select count(*) from cambio_estado_bolsin where bolsin_id = ?1")
                .setParameter(1, bolsin1001.getId())
                .getSingleResult();

        assertEquals(3, cambios.intValue(), "el historial unidireccional guarda el bolsin_id en cada cambio");
    }

    @Test
    void elVigenteDeUnBolsilInexistenteEsVacio() {
        assertTrue(cambioEstadoBolsinRepository
                .findFirstByBolsinIdAndFechaHoraFinIsNullOrderByFechaHoraInicioDesc(9999L).isEmpty());
        assertTrue(cambioEstadoBolsinRepository
                .findByBolsinIdOrderByFechaHoraInicioDesc(9999L).isEmpty());
    }

    @Test
    void elGcmSeBuscaPorSuComisionYLosEmpleadosPorUsuarioYAsignacion() {
        Optional<Empleado> gcm = empleadoRepository
                .findFirstByAsignadoACodigoAndRolNombre("CMJ1", Rol.GCM);

        assertTrue(gcm.isPresent());
        assertEquals("gcm.cmj1@ejemplo.gob.ar", gcm.get().getEmail());
        assertTrue(gcm.get().sosGCM());
        assertTrue(empleadoRepository
                .findFirstByAsignadoACodigoAndRolNombre("CMC", Rol.GCM).isEmpty());
        assertTrue(empleadoRepository
                .findFirstByAsignadoACodigoAndRolNombre("CMJ1", "EB").isEmpty());

        assertTrue(empleadoRepository.findByUsuarioNombre("eb").isPresent());
        assertTrue(empleadoRepository.findByUsuarioNombre("nadie").isEmpty());

        List<Empleado> asignadosALaCmc = empleadoRepository.findByAsignadoACodigo("CMC");
        assertEquals(1, asignadosALaCmc.size());
        assertEquals("eb", asignadosALaCmc.get(0).getUsuario().getNombre());
    }

    @Test
    void laSesionActivaSeBuscaPorIdYPorUsuario() {
        assertTrue(sesionRepository.findByIdAndFechaHoraFinIsNull(sesionActiva.getId()).isPresent());
        assertTrue(sesionRepository.findByIdAndFechaHoraFinIsNull(sesionCerrada.getId()).isEmpty());
        assertTrue(sesionRepository.findById(sesionCerrada.getId()).isPresent(),
                "el identificador de una sesión cerrada sigue existiendo");

        assertTrue(sesionRepository.findByUsuarioNombreAndFechaHoraFinIsNull("eb").isPresent());
        assertTrue(sesionRepository.findByUsuarioNombreAndFechaHoraFinIsNull("gcm.cmj1").isEmpty());
        assertTrue(sesionRepository.findByUsuarioNombreAndFechaHoraFinIsNull("nadie").isEmpty());
    }

    @Test
    void losEstadosSeBuscanPorNombreYAmbito() {
        Optional<Estado> enviadoBolson =
                estadoRepository.findByNombreAndAmbito(Estado.BOLSON_ENVIADO, Estado.AMBITO_BOLSIN);

        assertTrue(enviadoBolson.isPresent());
        assertTrue(enviadoBolson.get().esEnviado());

        Optional<Estado> creadoBolson =
                estadoRepository.findByNombreAndAmbito(Estado.BOLSON_CREADO, Estado.AMBITO_BOLSIN);
        Optional<Estado> creadoRemito =
                estadoRepository.findByNombreAndAmbito(Estado.REMITO_CREADO, Estado.AMBITO_REMITO);
        assertTrue(creadoBolson.isPresent());
        assertTrue(creadoRemito.isPresent());
        assertNotEquals(creadoBolson.get().getId(), creadoRemito.get().getId(),
                "el ámbito distingue los estados homónimos de bolsín y de remito");

        assertTrue(estadoRepository
                .findByNombreAndAmbito(Estado.BOLSON_ENVIADO, Estado.AMBITO_REMITO).isEmpty());
    }

    @Test
    void losRemitosDeUnBolsilTraenSuDetalleYLaDocumentacionSeBuscaPorNumero() {
        List<Remito> remitos = remitoRepository.findByBolsinNumeroBolsin(1001);

        assertEquals(1, remitos.size());
        Remito remito = remitos.get(0);
        assertEquals("R-7001", remito.getNumero());
        assertEquals(Estado.REMITO_EN_BOLSON_ENVIADO, remito.getEstado().getNombre());
        assertTrue(Hibernate.isInitialized(remito.getDetalles()),
                "el detalle debe venir cargado con el remito");
        assertEquals(1, remito.getDetalles().size());
        assertEquals("EXP-2026-0001", remito.getDetalles().get(0).getDocumentacion().getNumero());
        assertEquals("Expediente",
                remito.getDetalles().get(0).getDocumentacion().getTipoDocumento().getNombre());

        assertTrue(remitoRepository.findByBolsinNumeroBolsin(9999).isEmpty());

        List<DetalleRemito> detalles = detalleRemitoRepository.findByRemitoNumero("R-7001");
        assertEquals(1, detalles.size());
        assertEquals("EXP-2026-0001", detalles.get(0).getDocumentacion().getNumero());

        assertTrue(documentacionRepository.findByNumero("EXP-2026-0001").isPresent());
        assertTrue(documentacionRepository.findByNumero("NO-EXISTE").isEmpty());
        assertTrue(tipoDocumentoRepository.findByCodigo("EXP").isPresent());
        assertTrue(tipoDocumentoRepository.findByCodigo("OTRO").isEmpty());
    }

    @Test
    void lasComisionesYLosCatalogosSeBuscanPorSuClaveNatural() {
        assertTrue(comisionMedicaRepository.findByCodigo("CMJ1").isPresent());
        assertTrue(comisionMedicaRepository.findByCodigo("NO-EXISTE").isEmpty());

        List<String> codigos = comisionMedicaRepository.findAllByOrderByNombreAsc().stream()
                .map(ComisionMedica::getCodigo)
                .toList();
        assertEquals(List.of("CMC", "CMJ1", "CMJ3"), codigos);

        assertTrue(rolRepository.findByNombre(Rol.GCM).isPresent());
        assertTrue(rolRepository.findByNombre("ED").isEmpty());
        assertTrue(usuarioRepository.findByNombre("eb").isPresent());
        assertTrue(usuarioRepository.findByNombre("nadie").isEmpty());
    }

    private ComisionMedica persistirComision(String codigo) {
        return em.persist(new ComisionMedica(codigo, "Comisión " + codigo, "Calle 1", "1234",
                codigo.toLowerCase() + "@ejemplo.gob.ar"));
    }

    private Rol persistirRol(String nombre, String descripcion) {
        return em.persist(new Rol(nombre, descripcion));
    }

    private Empleado persistirEmpleado(String nombre, String apellido, String usuario, Rol rol,
                                       ComisionMedica asignadoA) {
        Usuario usuarioPersistido = persistirUsuario(usuario);
        return em.persist(new Empleado(nombre, apellido, usuario + "@ejemplo.gob.ar", rol,
                usuarioPersistido, asignadoA));
    }

    private Usuario persistirUsuario(String nombre) {
        return em.persist(new Usuario(nombre, "hash-" + nombre));
    }

    private Estado persistirEstado(String nombre, String ambito) {
        return em.persist(new Estado(nombre, ambito, nombre));
    }

    private TipoDocumento persistirTipoDocumento(String codigo, String nombre) {
        return em.persist(new TipoDocumento(codigo, nombre));
    }

    private Documentacion persistirDocumentacion(String numero, TipoDocumento tipoDocumento,
                                                 ComisionMedica cmOrigen) {
        return em.persist(new Documentacion(numero, tipoDocumento, cmOrigen));
    }
}
