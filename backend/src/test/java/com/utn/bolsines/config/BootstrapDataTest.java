package com.utn.bolsines.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.utn.bolsines.modelo.Bolsin;
import com.utn.bolsines.modelo.CambioEstadoBolsin;
import com.utn.bolsines.modelo.Empleado;
import com.utn.bolsines.modelo.Estado;
import com.utn.bolsines.modelo.Remito;
import com.utn.bolsines.modelo.Rol;
import com.utn.bolsines.repositorio.BolsinRepository;
import com.utn.bolsines.repositorio.CambioEstadoBolsinRepository;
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
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

/**
 * Semilla idempotente del CU 36 (RF-044 a RF-046, RF-010b, NRF-008).
 *
 * <p>Usa una base en memoria propia para que los conteos exactos no dependan de
 * otros tests de integración.</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("test")
@TestPropertySource(properties =
        "spring.datasource.url=jdbc:h2:mem:semilla-test;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE")
class BootstrapDataTest {

    @Autowired
    private BootstrapData bootstrapData;

    @Autowired
    private ComisionMedicaRepository comisionMedicaRepository;

    @Autowired
    private RolRepository rolRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private EmpleadoRepository empleadoRepository;

    @Autowired
    private EstadoRepository estadoRepository;

    @Autowired
    private TipoDocumentoRepository tipoDocumentoRepository;

    @Autowired
    private DocumentacionRepository documentacionRepository;

    @Autowired
    private BolsinRepository bolsinRepository;

    @Autowired
    private RemitoRepository remitoRepository;

    @Autowired
    private DetalleRemitoRepository detalleRemitoRepository;

    @Autowired
    private CambioEstadoBolsinRepository cambioEstadoBolsinRepository;

    @Autowired
    private PasswordHasher passwordHasher;

    @Test
    void cargaElContenidoMinimoYNoDuplicaAlEjecutarseDosVeces() {
        bootstrapData.cargar();
        bootstrapData.cargar();

        assertEquals(11, comisionMedicaRepository.count(), "las once CM de la API de la cátedra");
        assertEquals(3, rolRepository.count(), "roles EB, ED y GCM");
        assertEquals(19, usuarioRepository.count(), "10 EB de origen, el EB de A1, 7 GCM y el ED");
        assertEquals(19, empleadoRepository.count(), "un empleado por usuario");
        assertEquals(12, estadoRepository.count(), "cinco estados de bolsín y siete de remito");
        assertEquals(2, tipoDocumentoRepository.count(), "tipos EXP y OFI");
        assertEquals(15, documentacionRepository.count(), "trece expedientes y dos oficios");
        assertEquals(13, bolsinRepository.count(), "bolsines 101 a 113");
        assertEquals(13, remitoRepository.count(), "un remito por bolsín");
        assertEquals(15, detalleRemitoRepository.count(), "cada documentación en su remito");
        assertEquals(38, cambioEstadoBolsinRepository.count(),
                "tres cambios por cada uno de los 12 bolsines enviados y dos por el cerrado");
    }

    @Test
    void losBolsinesDeLaApiTienenElMismoOrigenYDestinoQueLaApi() {
        bootstrapData.cargar();

        String[][] esperados = {
                {"101", "CM-CBA-01", "CM-ROS-02"}, {"102", "CM-ROS-02", "CM-MDZ-03"},
                {"103", "CM-MDZ-03", "CM-BA-01"}, {"104", "CM-BA-01", "CM-CBA-01"},
                {"105", "CM-TUC-01", "CM-SLA-01"}, {"106", "CM-SLA-01", "CM-JUJ-01"},
                {"107", "CM-NQN-01", "CM-MDQ-01"}, {"108", "CM-MDQ-01", "CM-BA-01"},
                {"109", "CM-LPL-01", "CM-CBA-01"}, {"110", "CM-CBA-02", "CM-ROS-02"}};
        for (String[] esperado : esperados) {
            Bolsin bolsin = bolsin(Integer.parseInt(esperado[0]));
            assertTrue(bolsin.obtenerBolsinesEnviado(), "el bolsín " + esperado[0] + " debe estar Enviado");
            assertEquals(3, bolsin.getCambioEstado().size());
            assertEquals(esperado[1], bolsin.getOrigen().getCodigo(), "origen de " + esperado[0]);
            assertEquals(esperado[2], bolsin.obtenerCodigoCMDestino(), "destino de " + esperado[0]);
            assertEquals(Integer.valueOf("600" + esperado[0]), bolsin.getNumeroPrecinto());
        }
    }

    @Test
    void losBolsinesPropiosDemuestranA3FiltrosYExclusionPorEstado() {
        bootstrapData.cargar();

        assertTrue(bolsin(111).obtenerBolsinesEnviado());
        assertEquals("CM-CBA-01", bolsin(111).getOrigen().getCodigo());
        assertEquals("CM-MDZ-03", bolsin(111).obtenerCodigoCMDestino());
        assertTrue(bolsin(112).obtenerBolsinesEnviado());
        assertEquals("CM-CBA-01", bolsin(112).getOrigen().getCodigo());
        assertEquals("CM-ROS-02", bolsin(112).obtenerCodigoCMDestino());

        Bolsin cerrado = bolsin(113);
        assertFalse(cerrado.obtenerBolsinesEnviado(), "el bolsín 113 queda Cerrado para la exclusión por estado");
        CambioEstadoBolsin actual = cerrado.buscarCambioEstadoActual(cerrado.getCambioEstado());
        assertEquals(Estado.BOLSON_CERRADO, actual.getEstado().getNombre());
        assertEquals("CM-CBA-01", cerrado.getOrigen().getCodigo());
    }

    @Test
    void losRemitosLlevanLaDocumentacionDeSuBolsin() {
        bootstrapData.cargar();

        Remito remito101 = remitoRepository.findByBolsinNumeroBolsin(101).get(0);
        assertEquals("R-7101", remito101.getNumero());
        assertEquals(Estado.REMITO_EN_BOLSON_ENVIADO, remito101.getEstado().getNombre());
        assertEquals(2, remito101.getDetalles().size(), "EXP-2026-0101 y OFI-2026-0101");

        Remito remito113 = remitoRepository.findByNumero("R-7113").orElseThrow();
        assertEquals(Estado.REMITO_EN_BOLSON_SALIENTE, remito113.getEstado().getNombre());
        assertTrue(detalleRemitoRepository.findByRemitoNumeroAndDocumentacionNumero("R-7112", "OFI-2026-0112")
                .isPresent(), "el bolsín 112 lleva también un oficio");
        assertEquals("CM-TUC-01", documentacionRepository.findByNumero("EXP-2026-0105").orElseThrow()
                .getCmOrigen().getCodigo());
    }

    @Test
    void cadaCmOrigenTieneSuEbYCadaCmDestinoSuGcmConCorreo() {
        bootstrapData.cargar();

        for (String origen : new String[] {"CM-CBA-01", "CM-ROS-02", "CM-MDZ-03", "CM-BA-01", "CM-TUC-01",
                "CM-SLA-01", "CM-NQN-01", "CM-MDQ-01", "CM-LPL-01", "CM-CBA-02", "CM-JUJ-01"}) {
            Empleado eb = empleadoRepository.findByUsuarioNombre("eb." + origen.toLowerCase()).orElseThrow();
            assertEquals(Rol.EB, eb.getRol().getNombre());
            assertEquals(origen, eb.getAsignadoA().getCodigo());
        }
        for (String destino : new String[] {"CM-ROS-02", "CM-MDZ-03", "CM-BA-01", "CM-CBA-01", "CM-SLA-01",
                "CM-JUJ-01", "CM-MDQ-01"}) {
            Empleado gcm = empleadoRepository.findFirstByAsignadoACodigoAndRolNombre(destino, Rol.GCM)
                    .orElseThrow();
            String usuario = "gcm." + destino.toLowerCase();
            assertEquals(usuario, gcm.getUsuario().getNombre());
            assertEquals(usuario + "@" + destino.toLowerCase() + ".gob.ar", gcm.getEmail());
        }
        assertEquals("ED", empleadoRepository.findByUsuarioNombre("ed.cm-cba-01").orElseThrow()
                .getRol().getNombre());
    }

    @Test
    void lasCredencialesDeDemostracionSeGuardanHasheadas() {
        bootstrapData.cargar();

        com.utn.bolsines.modelo.Usuario usuario = usuarioRepository.findByNombre("eb.cm-cba-01").orElseThrow();
        assertNotEquals("CM-CBA-01", usuario.getPassword(), "la contraseña nunca se guarda en claro");
        assertTrue(passwordHasher.matches("CM-CBA-01", usuario.getPassword()));
        assertFalse(passwordHasher.matches("OtraClave", usuario.getPassword()));
        assertTrue(passwordHasher.matches("CM-JUJ-01",
                usuarioRepository.findByNombre("eb.cm-juj-01").orElseThrow().getPassword()));
    }

    @Test
    void noQuedanDatosDeLaSemillaDeLaRevisionUno() {
        bootstrapData.cargar();

        assertTrue(comisionMedicaRepository.findByCodigo("CMC").isEmpty());
        assertTrue(usuarioRepository.findByNombre("eb").isEmpty());
        assertTrue(bolsinRepository.findByNumeroBolsin(1001).isEmpty());
    }

    private Bolsin bolsin(int numero) {
        return bolsinRepository.findByNumeroBolsin(numero).orElseThrow();
    }
}
