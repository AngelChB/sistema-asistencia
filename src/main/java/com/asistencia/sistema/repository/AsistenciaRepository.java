package com.asistencia.sistema.repository;

import com.asistencia.sistema.model.Asistencia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AsistenciaRepository
        extends JpaRepository<Asistencia, Long> {

    List<Asistencia> findAllByOrderByFechaDescIdAsistenciaDesc();
}