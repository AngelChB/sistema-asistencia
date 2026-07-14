package com.asistencia.sistema.repository;

import com.asistencia.sistema.model.Empleado;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmpleadoRepository extends JpaRepository<Empleado, Long> {
}