package com.utn.bolsines.config;

import java.util.Arrays;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CORS restringido al frontend (NRF-006).
 *
 * <p>Solo se aceptan los orígenes configurados en {@code app.cors.origenes}
 * (por defecto el servidor de desarrollo de Vite) y los métodos que expone la
 * API: {@code GET}, {@code POST} y {@code DELETE}, más el preflight
 * {@code OPTIONS}.</p>
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    /** Encabezado con el identificador de sesión (P-4). */
    public static final String HEADER_SESION = "X-Sesion-Id";

    private final String[] origenesPermitidos;

    public WebConfig(@Value("${app.cors.origenes:http://localhost:5173}") String origenes) {
        this.origenesPermitidos = Arrays.stream(origenes.split(","))
                .map(String::trim)
                .filter(origen -> !origen.isEmpty())
                .toArray(String[]::new);
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins(origenesPermitidos)
                .allowedMethods("GET", "POST", "DELETE", "OPTIONS")
                .allowedHeaders("Content-Type", HEADER_SESION)
                .maxAge(3600);
    }
}
