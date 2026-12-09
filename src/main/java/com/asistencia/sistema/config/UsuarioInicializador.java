package com.asistencia.sistema.config;

import java.nio.charset.StandardCharsets;
import com.asistencia.sistema.model.Usuario;
import com.asistencia.sistema.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class UsuarioInicializador
        implements CommandLineRunner {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(UsuarioInicializador.class);

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final String usuarioInicial;
    private final String contrasenaInicial;

    public UsuarioInicializador(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,

            @Value("${app.admin.inicial.usuario}")
            String usuarioInicial,

            @Value("${app.admin.inicial.contrasena}")
            String contrasenaInicial) {

        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.usuarioInicial = usuarioInicial;
        this.contrasenaInicial = contrasenaInicial;
    }

    @Override
    public void run(String... args) {

        if (usuarioRepository.countAdministradoresActivos() > 0) {
            LOGGER.info("El sistema ya tiene un administrador activo.");
            return;
        }

        String nombreUsuario =
                usuarioInicial == null
                        ? ""
                        : usuarioInicial.trim();

        validarNombreUsuario(
                nombreUsuario
        );

        validarContrasena(
                contrasenaInicial
        );

        /*
         * Si el usuario configurado ya existe, no se modifica
         * su contraseña, estado ni rol.
         */
        if (usuarioRepository
                .existsByNombreUsuarioIgnoreCase(
                        nombreUsuario
                )) {

            throw new IllegalStateException("La cuenta ADMIN_USER existe pero no hay un administrador activo. "
                    + "Activa la cuenta correspondiente antes de iniciar el sistema.");
        }

        Usuario administrador =
                new Usuario();

        administrador.setNombreUsuario(
                nombreUsuario
        );

        administrador.setContrasena(
                passwordEncoder.encode(
                        contrasenaInicial
                )
        );

        administrador.setRol(
                "ADMIN"
        );

        administrador.setActivo(
                true
        );

        usuarioRepository.save(
                administrador
        );

        LOGGER.info(
                "Usuario administrador inicial creado correctamente: {}",
                administrador.getNombreUsuario()
        );
    }

    private void validarNombreUsuario(
            String nombreUsuario) {

        if (nombreUsuario.isBlank()) {

            throw new IllegalStateException(
                    "No se configuró la variable ADMIN_USER"
            );
        }

        if (nombreUsuario.length() < 4) {

            throw new IllegalStateException(
                    "ADMIN_USER debe tener como mínimo 4 caracteres"
            );
        }

        if (nombreUsuario.length() > 50) {

            throw new IllegalStateException(
                    "ADMIN_USER no puede superar los 50 caracteres"
            );
        }

        if (!nombreUsuario.matches(
                "[A-Za-z0-9._-]+"
        )) {

            throw new IllegalStateException(
                    "ADMIN_USER solo puede contener letras, números, "
                            + "punto, guion y guion bajo"
            );
        }
    }

    private void validarContrasena(
            String contrasena) {

        if (contrasena == null
                || contrasena.isBlank()) {

            throw new IllegalStateException(
                    "No se configuró la variable ADMIN_PASSWORD"
            );
        }

        if (contrasena.length() < 8) {

            throw new IllegalStateException(
                    "ADMIN_PASSWORD debe tener como mínimo 8 caracteres"
            );
        }

        if (contrasena.getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new IllegalStateException(
                    "ADMIN_PASSWORD no puede superar 72 bytes UTF-8"
            );
        }
    }
}