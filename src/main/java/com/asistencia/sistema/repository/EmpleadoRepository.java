package com.asistencia.sistema.repository;

import com.asistencia.sistema.model.Empleado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface EmpleadoRepository
        extends JpaRepository<Empleado, Long> {

    boolean existsByDni(
            String dni
    );

    boolean existsByCorreoIgnoreCase(
            String correo
    );

    boolean existsByDniAndIdEmpleadoNot(
            String dni,
            Long idEmpleado
    );

    boolean existsByCorreoIgnoreCaseAndIdEmpleadoNot(
            String correo,
            Long idEmpleado
    );

    boolean existsByArea_IdAreaAndActivoTrue(
            Long idArea
    );

    boolean existsByHorario_IdHorarioAndActivoTrue(
            Long idHorario
    );

    List<Empleado> findByActivoTrueOrderByApellidosAscNombresAsc();

    List<Empleado> findAllByOrderByApellidosAscNombresAsc();

    Optional<Empleado> findByDniAndActivoTrue(
            String dni
    );

    long countByActivoTrue();

    @Query("""
            SELECT COUNT(empleado)
            FROM Empleado empleado
            WHERE empleado.activo = true
            AND empleado.fechaIngreso <= :fecha
            AND NOT EXISTS (
                SELECT asistencia.idAsistencia
                FROM Asistencia asistencia
                WHERE asistencia.empleado.idEmpleado =
                      empleado.idEmpleado
                AND asistencia.fecha = :fecha
            )
            """)
    long countEmpleadosActivosSinAsistenciaEnFecha(
            @Param("fecha")
            LocalDate fecha
    );

    @Query("""
            SELECT empleado
            FROM Empleado empleado
            WHERE empleado.activo = true
            AND empleado.fechaIngreso <= :fecha
            AND NOT EXISTS (
                SELECT asistencia.idAsistencia
                FROM Asistencia asistencia
                WHERE asistencia.empleado.idEmpleado =
                      empleado.idEmpleado
                AND asistencia.fecha = :fecha
            )
            ORDER BY
                empleado.apellidos ASC,
                empleado.nombres ASC
            """)
    List<Empleado> findEmpleadosActivosSinAsistenciaEnFecha(
            @Param("fecha")
            LocalDate fecha
    );
}