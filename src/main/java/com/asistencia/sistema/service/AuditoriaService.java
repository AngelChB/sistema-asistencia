package com.asistencia.sistema.service;

import com.asistencia.sistema.model.Auditoria;
import com.asistencia.sistema.repository.AuditoriaRepository;
import org.springframework.stereotype.Service;

@Service
public class AuditoriaService {

    private final AuditoriaRepository auditoriaRepository;

    public AuditoriaService(
            AuditoriaRepository auditoriaRepository) {

        this.auditoriaRepository = auditoriaRepository;
    }

    public void registrar(
            String nombreUsuario,
            String accion,
            String detalle) {

        Auditoria auditoria = new Auditoria();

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