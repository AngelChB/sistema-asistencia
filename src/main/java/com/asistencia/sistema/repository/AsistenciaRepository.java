package com.asistencia.sistema.repository;

import com.asistencia.sistema.model.Asistencia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface AsistenciaRepository
        extends JpaRepository<Asistencia, Long> {

    List<Asistencia> findAllByOrderByFechaDescIdAsistenciaDesc();

    List<Asistencia> findByFechaOrderByIdAsistenciaDesc(
            LocalDate fecha
    );

    List<Asistencia> findByEmpleado_IdEmpleadoOrderByFechaDescIdAsistenciaDesc(
            Long idEmpleado
    );

    List<Asistencia> findByEmpleado_IdEmpleadoAndFechaOrderByIdAsistenciaDesc(
            Long idEmpleado,
            LocalDate fecha
    );

    boolean existsByEmpleado_IdEmpleadoAndFecha(
            Long idEmpleado,
            LocalDate fecha
    );

    boolean existsByEmpleado_IdEmpleadoAndFechaAndIdAsistenciaNot(
            Long idEmpleado,
            LocalDate fecha,
            Long idAsistencia
    );
}