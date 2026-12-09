package com.asistencia.sistema.repository;

import com.asistencia.sistema.model.Asistencia;
import com.asistencia.sistema.model.EstadoAsistencia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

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

    List<Asistencia> findByFechaBetweenOrderByFechaAscIdAsistenciaAsc(
            LocalDate fechaInicio,
            LocalDate fechaFin
    );

    List<Asistencia> findByEmpleado_IdEmpleadoAndFechaBetweenOrderByFechaAscIdAsistenciaAsc(
            Long idEmpleado,
            LocalDate fechaInicio,
            LocalDate fechaFin
    );

    Optional<Asistencia> findByEmpleado_IdEmpleadoAndFecha(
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

    long countByFecha(
            LocalDate fecha
    );

    long countByFechaAndEstado(
            LocalDate fecha,
            EstadoAsistencia estado
    );
    @Query("""
            SELECT a FROM Asistencia a
            WHERE (:fecha IS NULL OR a.fecha = :fecha)
              AND (:idEmpleado IS NULL OR a.empleado.idEmpleado = :idEmpleado)
            """)
    Page<Asistencia> buscarHistorial(@Param("fecha") LocalDate fecha,
            @Param("idEmpleado") Long idEmpleado, Pageable pagina);

    interface ConteoEstado {
        EstadoAsistencia getEstado();
        long getCantidad();
    }

    @Query("""
            SELECT a.estado AS estado, COUNT(a) AS cantidad FROM Asistencia a
            WHERE (:fecha IS NULL OR a.fecha = :fecha)
              AND (:idEmpleado IS NULL OR a.empleado.idEmpleado = :idEmpleado)
            GROUP BY a.estado
            """)
    List<ConteoEstado> resumirHistorial(@Param("fecha") LocalDate fecha,
            @Param("idEmpleado") Long idEmpleado);
}