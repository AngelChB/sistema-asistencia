package com.asistencia.sistema.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.validation.autoconfigure.ValidationConfigurationCustomizer;

@Configuration
public class RelojConfig {
    @Bean
    public Clock reloj(@Value("${app.time-zone:America/Lima}") String zona) {
        return Clock.system(ZoneId.of(zona));
    }

    @Bean
    public ValidationConfigurationCustomizer relojValidacion(Clock reloj) {
        return configuracion -> configuracion.clockProvider(() -> reloj);
    }
}
