package com.asistencia.sistema.repository;

import com.asistencia.sistema.model.Asistencia;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AsistenciaRepository
        extends JpaRepository<Asistencia, Long> {
}