package com.asistencia.sistema.config;

import org.springframework.security.web.access.intercept.AuthorizationFilter;
import com.asistencia.sistema.repository.UsuarioRepository;
import com.asistencia.sistema.service.AuditoriaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;

@Configuration
public class SeguridadConfig {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(SeguridadConfig.class);

    @Bean
    public PasswordEncoder passwordEncoder() {

        return PasswordEncoderFactories
                .createDelegatingPasswordEncoder();
    }

    @Bean
    public AuthenticationSuccessHandler
    manejadorInicioSesionExitoso(
            AuditoriaService auditoriaService, UsuarioRepository usuarios) {

        return (request, response, authentication) -> {
            var cuenta = usuarios.findByNombreUsuarioIgnoreCaseAndActivoTrue(authentication.getName())
                    .orElseThrow();
            request.getSession().setAttribute(VigenciaSesionFilter.VERSION_USUARIO, cuenta.getVersion());


            String usuario = limpiarNombreUsuario(
                    authentication.getName()
            );

            registrarAuditoriaSegura(
                    auditoriaService,
                    usuario,
                    "INICIO DE SESIÓN",
                    "El administrador "
                            + usuario
                            + " inició sesión correctamente"
            );

            response.sendRedirect(
                    request.getContextPath() + "/panel"
            );
        };
    }

    @Bean
    public AuthenticationFailureHandler
    manejadorInicioSesionFallido(
            AuditoriaService auditoriaService) {

        return (request, response, exception) -> {

            String usuario = limpiarNombreUsuario(
                    request.getParameter("username")
            );

            registrarAuditoriaSegura(
                    auditoriaService,
                    usuario,
                    "INICIO DE SESIÓN FALLIDO",
                    "Se rechazó un intento de inicio de sesión "
                            + "para el usuario "
                            + usuario
            );

            response.sendRedirect(
                    request.getContextPath()
                            + "/login?error"
            );
        };
    }

    @Bean
    public LogoutSuccessHandler
    manejadorCierreSesionExitoso(
            AuditoriaService auditoriaService) {

        return (request, response, authentication) -> {

            String usuario;

            if (authentication == null) {

                usuario = "DESCONOCIDO";

            } else {

                usuario = limpiarNombreUsuario(
                        authentication.getName()
                );
            }

            registrarAuditoriaSegura(
                    auditoriaService,
                    usuario,
                    "CIERRE DE SESIÓN",
                    "El administrador "
                            + usuario
                            + " cerró sesión correctamente"
            );

            response.sendRedirect(
                    request.getContextPath()
                            + "/login?logout"
            );
        };
    }

    @Bean
    public SecurityFilterChain seguridad(
            HttpSecurity http,
            UsuarioRepository usuarios,

            AuthenticationSuccessHandler
                    manejadorInicioSesionExitoso,

            AuthenticationFailureHandler
                    manejadorInicioSesionFallido,

            LogoutSuccessHandler
                    manejadorCierreSesionExitoso)

            throws Exception {

        http
                .authorizeHttpRequests(autorizacion ->
                        autorizacion

                                .requestMatchers(
                                        "/",
                                        "/login",
                                        "/marcacion",
                                        "/error",
                                        "/favicon.ico",
                                        "/css/**",
                                        "/js/**",
                                        "/images/**"
                                )
                                .permitAll()

                                .anyRequest()
                                .hasRole("ADMIN")
                )

                .formLogin(formulario ->
                        formulario

                                .loginPage("/login")

                                .loginProcessingUrl("/login")

                                .successHandler(
                                        manejadorInicioSesionExitoso
                                )

                                .failureHandler(
                                        manejadorInicioSesionFallido
                                )

                                .permitAll()
                )

                .logout(cerrarSesion ->
                        cerrarSesion

                                .logoutUrl("/logout")

                                .logoutSuccessHandler(
                                        manejadorCierreSesionExitoso
                                )

                                .invalidateHttpSession(true)

                                .clearAuthentication(true)

                                .deleteCookies("JSESSIONID")

                                .permitAll()
                );

        http.addFilterBefore(new VigenciaSesionFilter(usuarios), AuthorizationFilter.class);
        return http.build();
    }

    private static String limpiarNombreUsuario(
            String usuario) {

        if (usuario == null) {
            return "DESCONOCIDO";
        }

        String usuarioLimpio = usuario
                .replace("\r", "")
                .replace("\n", "")
                .trim();

        if (usuarioLimpio.isBlank()) {
            return "DESCONOCIDO";
        }

        if (usuarioLimpio.length() > 50) {

            usuarioLimpio = usuarioLimpio.substring(
                    0,
                    50
            );
        }

        return usuarioLimpio;
    }

    private static void registrarAuditoriaSegura(
            AuditoriaService auditoriaService,
            String usuario,
            String accion,
            String detalle) {

        try {

            auditoriaService.registrar(
                    usuario,
                    accion,
                    detalle
            );

        } catch (RuntimeException excepcion) {

            /*
             * Un problema al guardar la auditoría no debe
             * impedir que Spring Security termine el proceso
             * de inicio o cierre de sesión.
             */
            LOGGER.error(
                    "No se pudo registrar la auditoría de seguridad. "
                            + "Usuario: {}, acción: {}",
                    usuario,
                    accion,
                    excepcion
            );
        }
    }
}
