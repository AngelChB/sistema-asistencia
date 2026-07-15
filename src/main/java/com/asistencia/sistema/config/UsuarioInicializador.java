package com.asistencia.sistema.config;

import com.asistencia.sistema.model.Usuario;
import com.asistencia.sistema.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class UsuarioInicializador
        implements CommandLineRunner {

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

        if (usuarioRepository.count() > 0) {
            return;
        }

        if (usuarioInicial == null
                || usuarioInicial.isBlank()) {

            throw new IllegalStateException(
                    "No se configuró ADMIN_USER"
            );
        }

        if (contrasenaInicial == null
                || contrasenaInicial.isBlank()) {

            throw new IllegalStateException(
                    "No se configuró ADMIN_PASSWORD"
            );
        }

        Usuario administrador = new Usuario();

        administrador.setNombreUsuario(
                usuarioInicial.trim()
        );

        administrador.setContrasena(
                passwordEncoder.encode(
                        contrasenaInicial
                )
        );

        administrador.setRol("ADMIN");
        administrador.setActivo(true);

        usuarioRepository.save(administrador);

        System.out.println(
                "Usuario administrador inicial creado: "
                        + administrador.getNombreUsuario()
        );
    }
}