package com.asistencia.sistema.repository;

import com.asistencia.sistema.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository
        extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByNombreUsuarioIgnoreCaseAndActivoTrue(
            String nombreUsuario
    );

    boolean existsByNombreUsuarioIgnoreCase(
            String nombreUsuario
    );

    boolean existsByNombreUsuarioIgnoreCaseAndIdUsuarioNot(
            String nombreUsuario,
            Long idUsuario
    );

    List<Usuario> findAllByOrderByNombreUsuarioAsc();

    long countByActivoTrue();
}