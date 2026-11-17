package com.utn.bolsines.config;

import java.util.Locale;
import java.util.Optional;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración del GPS Tracker de la cátedra (D-19, D-22).
 *
 * <p>El modelo se guarda como texto y se interpreta al usarlo: un valor inválido
 * no impide arrancar la aplicación, solo deja la consulta de ubicaciones con el
 * error de configuración de RF-016b (CL-020). Las claves no tienen valor por
 * defecto y nunca se muestran en {@link #toString()} (NRF-006).</p>
 */
@ConfigurationProperties(prefix = "app.gps")
public class GpsProperties {

    /** Modelos de GPS Tracker del ERS que expone la API de la cátedra. */
    public enum ModeloGps {
        XTR_4500L,
        NAVTRACK_QX_7A,
        GEOPULSE_MTR_900
    }

    /** Clave de API de un modelo. */
    public static class Clave {
        private String apiKey;

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }
    }

    private String modelo;
    private String urlBase = "http://localhost:8080";
    private int timeoutMs = 3000;
    private final Clave xtr = new Clave();
    private final Clave navtrack = new Clave();
    private final Clave geopulse = new Clave();

    /** Modelo configurado, o vacío si falta o no es uno de los tres admitidos. */
    public Optional<ModeloGps> modeloConfigurado() {
        if (modelo == null || modelo.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(ModeloGps.valueOf(modelo.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException modeloDesconocido) {
            return Optional.empty();
        }
    }

    /** Clave de API de un modelo, o vacío si no está configurada. */
    public Optional<String> apiKeyDe(ModeloGps modeloGps) {
        String apiKey = switch (modeloGps) {
            case XTR_4500L -> xtr.getApiKey();
            case NAVTRACK_QX_7A -> navtrack.getApiKey();
            case GEOPULSE_MTR_900 -> geopulse.getApiKey();
        };
        return apiKey == null || apiKey.isBlank() ? Optional.empty() : Optional.of(apiKey.trim());
    }

    /** Clave del modelo configurado; vacío si falta el modelo o su clave (RF-016b). */
    public Optional<String> claveDelModeloConfigurado() {
        return modeloConfigurado().flatMap(this::apiKeyDe);
    }

    public String getModelo() {
        return modelo;
    }

    public void setModelo(String modelo) {
        this.modelo = modelo;
    }

    public String getUrlBase() {
        return urlBase;
    }

    public void setUrlBase(String urlBase) {
        this.urlBase = urlBase;
    }

    public int getTimeoutMs() {
        return timeoutMs;
    }

    public void setTimeoutMs(int timeoutMs) {
        this.timeoutMs = timeoutMs;
    }

    public Clave getXtr() {
        return xtr;
    }

    public Clave getNavtrack() {
        return navtrack;
    }

    public Clave getGeopulse() {
        return geopulse;
    }

    @Override
    public String toString() {
        return "GpsProperties[modelo=" + modelo + ", urlBase=" + urlBase + ", timeoutMs=" + timeoutMs + "]";
    }
}
