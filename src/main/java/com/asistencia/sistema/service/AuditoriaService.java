package com.asistencia.sistema.service;

import java.time.LocalDateTime;
import java.time.Clock;
import com.asistencia.sistema.model.Auditoria;
import com.asistencia.sistema.repository.AuditoriaRepository;
import org.springframework.stereotype.Service;

@Service
public class AuditoriaService {

    private final Clock reloj;

    private final AuditoriaRepository auditoriaRepository;

    public AuditoriaService(
            AuditoriaRepository auditoriaRepository, Clock reloj) {

        this.auditoriaRepository = auditoriaRepository;
        this.reloj = reloj;
    }

    public void registrar(
            String nombreUsuario,
            String accion,
            String detalle) {

        Auditoria auditoria = new Auditoria();
        auditoria.setFechaHora(LocalDateTime.now(reloj));

        if (nombreUsuario == null || nombreUsuario.isBlank()) {
            auditoria.setNombreUsuario("SISTEMA");
        } else {
            auditoria.setNombreUsuario(nombreUsuario);
        }

        auditoria.setAccion(accion);
        auditoria.setDetalle(detalle);

        auditoriaRepository.save(auditoria);
    }
}