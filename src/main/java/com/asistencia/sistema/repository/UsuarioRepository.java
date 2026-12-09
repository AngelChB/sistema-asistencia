package com.asistencia.sistema.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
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

    @Query("select count(u) from Usuario u where u.activo = true and upper(trim(u.rol)) in ('ADMIN', 'ROLE_ADMIN')")
    long countAdministradoresActivos();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from Usuario u order by u.idUsuario")
    List<Usuario> bloquearUsuarios();
}