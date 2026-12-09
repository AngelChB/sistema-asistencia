package com.asistencia.sistema.repository;

import com.asistencia.sistema.model.Horario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HorarioRepository
        extends JpaRepository<Horario, Long> {

    List<Horario> findAllByOrderByNombreAsc();

    List<Horario> findByActivoTrueOrderByNombreAsc();

    boolean existsByNombreIgnoreCase(
            String nombre
    );

    boolean existsByNombreIgnoreCaseAndIdHorarioNot(
            String nombre,
            Long idHorario
    );

    long countByActivoTrue();
}