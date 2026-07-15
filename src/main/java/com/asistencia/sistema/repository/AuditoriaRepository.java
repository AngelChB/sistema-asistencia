package com.asistencia.sistema.repository;

import com.asistencia.sistema.model.Auditoria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditoriaRepository
        extends JpaRepository<Auditoria, Long> {

    List<Auditoria>
    findAllByOrderByFechaHoraDescIdAuditoriaDesc();

    List<Auditoria>
    findByNombreUsuarioContainingIgnoreCaseOrderByFechaHoraDescIdAuditoriaDesc(
            String nombreUsuario
    );

    List<Auditoria>
    findByAccionContainingIgnoreCaseOrderByFechaHoraDescIdAuditoriaDesc(
            String accion
    );

    List<Auditoria>
    findByNombreUsuarioContainingIgnoreCaseAndAccionContainingIgnoreCaseOrderByFechaHoraDescIdAuditoriaDesc(
            String nombreUsuario,
            String accion
    );
}