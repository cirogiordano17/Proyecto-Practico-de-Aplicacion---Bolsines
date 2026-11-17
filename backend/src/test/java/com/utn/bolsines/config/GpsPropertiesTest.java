package com.utn.bolsines.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

/**
 * Enlace de la configuración del GPS (RF-016b, D-22, CL-020) sin levantar Spring.
 */
class GpsPropertiesTest {

    private static GpsProperties enlazar(Map<String, String> valores) {
        Map<String, String> fuente = new HashMap<>(valores);
        return new Binder(new MapConfigurationPropertySource(fuente))
                .bindOrCreate("app.gps", GpsProperties.class);
    }

    @Test
    void enlazaModeloUrlTiempoDeEsperaYLasTresClaves() {
        GpsProperties propiedades = enlazar(Map.of(
                "app.gps.modelo", "NAVTRACK_QX_7A",
                "app.gps.url-base", "http://localhost:8080",
                "app.gps.timeout-ms", "1500",
                "app.gps.xtr.api-key", "clave-xtr",
                "app.gps.navtrack.api-key", "clave-nav",
                "app.gps.geopulse.api-key", "clave-geo"));

        assertThat(propiedades.modeloConfigurado()).contains(GpsProperties.ModeloGps.NAVTRACK_QX_7A);
        assertThat(propiedades.getUrlBase()).isEqualTo("http://localhost:8080");
        assertThat(propiedades.getTimeoutMs()).isEqualTo(1500);
        assertThat(propiedades.apiKeyDe(GpsProperties.ModeloGps.XTR_4500L)).contains("clave-xtr");
        assertThat(propiedades.apiKeyDe(GpsProperties.ModeloGps.NAVTRACK_QX_7A)).contains("clave-nav");
        assertThat(propiedades.apiKeyDe(GpsProperties.ModeloGps.GEOPULSE_MTR_900)).contains("clave-geo");
    }

    @Test
    void unModeloInvalidoNoRompeElArranqueYQuedaSinModelo() {
        GpsProperties propiedades = enlazar(Map.of("app.gps.modelo", "TOMTOM"));

        assertThat(propiedades.modeloConfigurado()).isEmpty();
        assertThat(propiedades.claveDelModeloConfigurado()).isEmpty();
    }

    @Test
    void elModeloSeAceptaSinDistinguirMayusculasNiEspacios() {
        GpsProperties propiedades = enlazar(Map.of("app.gps.modelo", "  geopulse_mtr_900 "));

        assertThat(propiedades.modeloConfigurado()).contains(GpsProperties.ModeloGps.GEOPULSE_MTR_900);
    }

    @Test
    void unaClaveVaciaSeTrataComoFaltante() {
        GpsProperties propiedades = enlazar(Map.of(
                "app.gps.modelo", "XTR_4500L",
                "app.gps.xtr.api-key", "   "));

        assertThat(propiedades.modeloConfigurado()).contains(GpsProperties.ModeloGps.XTR_4500L);
        assertThat(propiedades.claveDelModeloConfigurado()).isEmpty();
    }

    @Test
    void laClaveDelModeloConfiguradoEsLaDeEseModelo() {
        GpsProperties propiedades = enlazar(Map.of(
                "app.gps.modelo", "GEOPULSE_MTR_900",
                "app.gps.xtr.api-key", "clave-xtr",
                "app.gps.geopulse.api-key", "clave-geo"));

        assertThat(propiedades.claveDelModeloConfigurado()).contains("clave-geo");
    }

    @Test
    void sinConfiguracionUsaLosValoresPorDefecto() {
        GpsProperties propiedades = enlazar(Map.of());

        assertThat(propiedades.modeloConfigurado()).isEmpty();
        assertThat(propiedades.getUrlBase()).isEqualTo("http://localhost:8080");
        assertThat(propiedades.getTimeoutMs()).isEqualTo(3000);
    }

    @Test
    void elTextoDeLaConfiguracionNoExponeLasClaves() {
        GpsProperties propiedades = enlazar(Map.of(
                "app.gps.modelo", "XTR_4500L",
                "app.gps.xtr.api-key", "sk_secreta"));

        assertThat(propiedades.toString()).doesNotContain("sk_secreta");
    }
}
