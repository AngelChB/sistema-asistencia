package com.asistencia.sistema.repository;

import com.asistencia.sistema.model.Empleado;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmpleadoRepository
        extends JpaRepository<Empleado, Long> {

    boolean existsByDni(String dni);

    boolean existsByCorreoIgnoreCase(String correo);

    boolean existsByDniAndIdEmpleadoNot(
            String dni,
            Long idEmpleado
    );

    boolean existsByCorreoIgnoreCaseAndIdEmpleadoNot(
            String correo,
            Long idEmpleado
    );

    List<Empleado> findByActivoTrueOrderByApellidosAscNombresAsc();

    List<Empleado> findAllByOrderByApellidosAscNombresAsc();

    Optional<Empleado> findByDniAndActivoTrue(String dni);

    long countByActivoTrue();
}