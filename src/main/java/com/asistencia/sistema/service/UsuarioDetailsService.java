package com.asistencia.sistema.service;

import com.asistencia.sistema.model.Usuario;
import com.asistencia.sistema.repository.UsuarioRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class UsuarioDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    public UsuarioDetailsService(
            UsuarioRepository usuarioRepository) {

        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public UserDetails loadUserByUsername(
            String nombreUsuario)
            throws UsernameNotFoundException {

        String nombreLimpio = nombreUsuario == null
                ? ""
                : nombreUsuario.trim();

        Usuario usuario = usuarioRepository
                .findByNombreUsuarioIgnoreCaseAndActivoTrue(
                        nombreLimpio
                )
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "Usuario no encontrado o inactivo"
                        )
                );

        String rol = usuario.getRol();

        String autoridad = rol.startsWith("ROLE_")
                ? rol
                : "ROLE_" + rol;

        return User.withUsername(
                        usuario.getNombreUsuario()
                )
                .password(
                        usuario.getContrasena()
                )
                .authorities(
                        autoridad
                )
                .build();
    }
}