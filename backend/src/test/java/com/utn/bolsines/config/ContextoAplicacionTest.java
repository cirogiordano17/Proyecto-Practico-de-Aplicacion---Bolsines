package com.utn.bolsines.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.utn.bolsines.repositorio.BolsinRepository;
import com.utn.bolsines.repositorio.CambioEstadoBolsinRepository;
import com.utn.bolsines.repositorio.ComisionMedicaRepository;
import com.utn.bolsines.repositorio.DetalleRemitoRepository;
import com.utn.bolsines.repositorio.DocumentacionRepository;
import com.utn.bolsines.repositorio.EmpleadoRepository;
import com.utn.bolsines.repositorio.EstadoRepository;
import com.utn.bolsines.repositorio.RemitoRepository;
import com.utn.bolsines.repositorio.RolRepository;
import com.utn.bolsines.repositorio.SesionRepository;
import com.utn.bolsines.repositorio.TipoDocumentoRepository;
import com.utn.bolsines.repositorio.UsuarioRepository;
import java.time.Clock;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.test.context.ActiveProfiles;

/**
 * Verifica que el contexto arranque con los 12 repositorios del CU 36 y un
 * único {@link Clock} en la zona del dominio (RF-048, NRF-005, NRF-006).
 *
 * <p>Sin servidor web y con H2 en memoria (perfil {@code test}).</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("test")
class ContextoAplicacionTest {

    private static final List<Class<?>> REPOSITORIOS = List.of(
            BolsinRepository.class,
            CambioEstadoBolsinRepository.class,
            RemitoRepository.class,
            EstadoRepository.class,
            ComisionMedicaRepository.class,
            EmpleadoRepository.class,
            RolRepository.class,
            UsuarioRepository.class,
            SesionRepository.class,
            DocumentacionRepository.class,
            DetalleRemitoRepository.class,
            TipoDocumentoRepository.class);

    @Autowired
    private ApplicationContext contexto;

    @Test
    void arrancaConLosDoceRepositoriosDelCasoDeUso() {
        assertEquals(12, REPOSITORIOS.size());

        REPOSITORIOS.forEach(tipo ->
                assertNotNull(contexto.getBean(tipo), "falta el repositorio " + tipo.getSimpleName()));

        assertEquals(12, contexto.getBeansOfType(JpaRepository.class).size(),
                "no debe haber repositorios de más");
    }

    @Test
    void publicaUnUnicoRelojEnLaZonaDelDominio() {
        Map<String, Clock> relojes = contexto.getBeansOfType(Clock.class);

        assertEquals(1, relojes.size(), "debe haber un único bean Clock");
        Clock reloj = relojes.values().iterator().next();
        assertEquals(ZoneId.of("America/Argentina/Buenos_Aires"), reloj.getZone());
        assertNotNull(reloj.instant());
    }

    @Test
    void registraLaConfiguracionDeCors() {
        assertNotNull(contexto.getBean(WebConfig.class));
        assertNotNull(contexto.getBean(ClockConfig.class));
    }
}
