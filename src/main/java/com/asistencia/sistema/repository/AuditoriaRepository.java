package com.asistencia.sistema.repository;

import com.asistencia.sistema.model.Auditoria;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface AuditoriaRepository
        extends JpaRepository<Auditoria, Long> {

    List<Auditoria>
    findAllByOrderByFechaHoraDescIdAuditoriaDesc();

    List<Auditoria>
    findTop5ByOrderByFechaHoraDescIdAuditoriaDesc();

    @Query("""
            SELECT auditoria
            FROM Auditoria auditoria
            WHERE (
                :administrador = ''
                OR LOWER(auditoria.nombreUsuario)
                   LIKE LOWER(CONCAT('%', :administrador, '%'))
            )
            AND (
                :accion = ''
                OR LOWER(auditoria.accion)
                   LIKE LOWER(CONCAT('%', :accion, '%'))
            )
            AND (
                :detalle = ''
                OR LOWER(auditoria.detalle)
                   LIKE LOWER(CONCAT('%', :detalle, '%'))
            )
            AND (
                :fechaInicio IS NULL
                OR auditoria.fechaHora >= :fechaInicio
            )
            AND (
                :fechaFin IS NULL
                OR auditoria.fechaHora < :fechaFin
            )
            ORDER BY
                auditoria.fechaHora DESC,
                auditoria.idAuditoria DESC
            """)
    List<Auditoria> buscarAuditorias(
            @Param("administrador")
            String administrador,

            @Param("accion")
            String accion,

            @Param("detalle")
            String detalle,

            @Param("fechaInicio")
            LocalDateTime fechaInicio,

            @Param("fechaFin")
            LocalDateTime fechaFin
    );

    @Query(
            value = """
                    SELECT auditoria
                    FROM Auditoria auditoria
                    WHERE (
                        :administrador = ''
                        OR LOWER(auditoria.nombreUsuario)
                           LIKE LOWER(CONCAT('%', :administrador, '%'))
                    )
                    AND (
                        :accion = ''
                        OR LOWER(auditoria.accion)
                           LIKE LOWER(CONCAT('%', :accion, '%'))
                    )
                    AND (
                        :detalle = ''
                        OR LOWER(auditoria.detalle)
                           LIKE LOWER(CONCAT('%', :detalle, '%'))
                    )
                    AND (
                        :fechaInicio IS NULL
                        OR auditoria.fechaHora >= :fechaInicio
                    )
                    AND (
                        :fechaFin IS NULL
                        OR auditoria.fechaHora < :fechaFin
                    )
                    """,

            countQuery = """
                    SELECT COUNT(auditoria)
                    FROM Auditoria auditoria
                    WHERE (
                        :administrador = ''
                        OR LOWER(auditoria.nombreUsuario)
                           LIKE LOWER(CONCAT('%', :administrador, '%'))
                    )
                    AND (
                        :accion = ''
                        OR LOWER(auditoria.accion)
                           LIKE LOWER(CONCAT('%', :accion, '%'))
                    )
                    AND (
                        :detalle = ''
                        OR LOWER(auditoria.detalle)
                           LIKE LOWER(CONCAT('%', :detalle, '%'))
                    )
                    AND (
                        :fechaInicio IS NULL
                        OR auditoria.fechaHora >= :fechaInicio
                    )
                    AND (
                        :fechaFin IS NULL
                        OR auditoria.fechaHora < :fechaFin
                    )
                    """
    )
    Page<Auditoria> buscarAuditoriasPaginadas(
            @Param("administrador")
            String administrador,

            @Param("accion")
            String accion,

            @Param("detalle")
            String detalle,

            @Param("fechaInicio")
            LocalDateTime fechaInicio,

            @Param("fechaFin")
            LocalDateTime fechaFin,

            Pageable pageable
    );
}