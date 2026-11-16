package com.utn.bolsines.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Publica el reloj del sistema en la zona del dominio (RF-048, NRF-005).
 *
 * <p>Es el único {@link Clock} de la aplicación: los gestores se lo pasan a las
 * entidades que registran fecha/hora y nunca se usa {@code Instant.now()} ni la
 * hora del navegador. La zona sale de {@code app.zona-horaria} para que los
 * tests puedan fijarla.</p>
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock(@Value("${app.zona-horaria:America/Argentina/Buenos_Aires}") String zonaHoraria) {
        return Clock.system(ZoneId.of(zonaHoraria));
    }
}
