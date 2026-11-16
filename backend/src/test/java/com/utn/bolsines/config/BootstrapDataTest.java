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

        assertEquals(4, comisionMedicaRepository.count(), "cuatro comisiones médicas");
        assertEquals(3, rolRepository.count(), "roles EB, ED y GCM");
        assertEquals(5, usuarioRepository.count(), "cinco usuarios de demostración");
        assertEquals(5, empleadoRepository.count(), "un empleado por usuario");
        assertEquals(12, estadoRepository.count(), "cinco estados de bolsín y siete de remito");
        assertEquals(2, tipoDocumentoRepository.count(), "tipos EXP y OFI");
        assertEquals(8, documentacionRepository.count(), "seis expedientes y dos oficios");
        assertEquals(6, bolsinRepository.count(), "bolsines 1001 a 1006");
        assertEquals(6, remitoRepository.count(), "remitos R-7001 a R-7006");
        assertEquals(8, detalleRemitoRepository.count(), "cada documentación en su remito");
        assertEquals(17, cambioEstadoBolsinRepository.count(),
                "tres cambios por bolsín enviado y dos por el cerrado");
    }

    @Test
    void losBolsinesDeLaSemillaTienenElEstadoYLaComisionEsperados() {
        bootstrapData.cargar();

        for (int numero : new int[] {1001, 1002, 1003, 1004, 1005}) {
            Bolsin bolsin = bolsin(numero);
            assertTrue(bolsin.esEnviado(), "el bolsín " + numero + " debe estar Enviado");
            assertEquals(3, bolsin.getCambioEstado().size());
        }

        Bolsin cerrado = bolsin(1006);
        assertFalse(cerrado.esEnviado(), "el bolsín 1006 queda Cerrado para CL-004");
        CambioEstadoBolsin actual = cerrado.buscarCambioEstadoActual(cerrado.getCambioEstado());
        assertEquals(Estado.BOLSON_CERRADO, actual.getEstado().getNombre());

        assertEquals("CMJ1", bolsin(1005).getOrigen().getCodigo());
        assertEquals("CMJ3", bolsin(1005).getDestino().getCodigo());
        assertEquals("CMC", bolsin(1001).getOrigen().getCodigo());
        assertEquals("CMJ1", bolsin(1001).getDestino().getCodigo());
    }

    @Test
    void losRemitosLlevanLaDocumentacionQueSeNotificaAlGcm() {
        bootstrapData.cargar();

        Remito remito1001 = remitoRepository.findByBolsinNumeroBolsin(1001).get(0);
        assertEquals(Estado.REMITO_EN_BOLSON_ENVIADO, remito1001.getEstado().getNombre());
        assertEquals(2, remito1001.getDetalles().size());

        Remito remito1006 = remitoRepository.findByNumero("R-7006").orElseThrow();
        assertEquals(Estado.REMITO_EN_BOLSON_SALIENTE, remito1006.getEstado().getNombre());

        assertEquals(1, remitoRepository.findByBolsinNumeroBolsin(1001).size(),
                "el bolsín 1001 tiene un remito");
        assertEquals(2, remito1001.getDetalles().size(), "ese remito lleva dos documentaciones");
        assertEquals("EXP-2026-0005",
                documentacionRepository.findByNumero("EXP-2026-0005").orElseThrow().getNumero());
        assertEquals("CMJ1", documentacionRepository.findByNumero("EXP-2026-0005").orElseThrow()
                .getCmOrigen().getCodigo());
    }

    @Test
    void lasCredencialesDeDemostracionSeGuardanHasheadasYElGcmTieneCorreo() {
        bootstrapData.cargar();

        com.utn.bolsines.modelo.Usuario usuario = usuarioRepository.findByNombre("eb").orElseThrow();
        assertNotEquals("CMC", usuario.getPassword(), "la contraseña nunca se guarda en claro");
        assertTrue(passwordHasher.matches("CMC", usuario.getPassword()));
        assertFalse(passwordHasher.matches("OtraClave", usuario.getPassword()));

        Empleado gcm = empleadoRepository
                .findFirstByAsignadoACodigoAndRolNombre("CMJ1", Rol.GCM).orElseThrow();
        assertEquals("gcm.cmj1@cmj1.gob.ar", gcm.getEmail());
        assertEquals("gcm.cmj1", gcm.getUsuario().getNombre());
    }

    private Bolsin bolsin(int numero) {
        return bolsinRepository.findByNumeroBolsin(numero).orElseThrow();
    }
}
