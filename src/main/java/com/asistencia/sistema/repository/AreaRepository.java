package com.asistencia.sistema.repository;

import com.asistencia.sistema.model.Area;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AreaRepository
        extends JpaRepository<Area, Long> {

    List<Area> findByActivoTrueOrderByNombreAsc();

    List<Area> findAllByOrderByNombreAsc();

    boolean existsByNombreIgnoreCase(
            String nombre
    );

    boolean existsByNombreIgnoreCaseAndIdAreaNot(
            String nombre,
            Long idArea
    );

    long countByActivoTrue();
}