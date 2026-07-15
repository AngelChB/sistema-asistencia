package com.asistencia.sistema.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SeguridadConfig {

    @Bean
    public SecurityFilterChain seguridad(
            HttpSecurity http) throws Exception {

        http
                .authorizeHttpRequests(autorizacion -> autorizacion

                        // La marcación debe funcionar sin iniciar sesión.
                        .requestMatchers(
                                "/marcacion",
                                "/marcacion/**",
                                "/error",
                                "/favicon.ico",
                                "/css/**",
                                "/js/**",
                                "/images/**"
                        )
                        .permitAll()

                        // El resto del sistema requiere administrador.
                        .anyRequest()
                        .hasRole("ADMIN")
                )

                // Por ahora utilizaremos la pantalla de login de Spring.
                .formLogin(formulario -> formulario
                        .defaultSuccessUrl("/", true)
                )

                .logout(cerrarSesion -> cerrarSesion
                        .logoutSuccessUrl("/login?logout")
                )

                .httpBasic(Customizer.withDefaults());

        return http.build();
    }
}