package com.asistencia.sistema.controller;

import com.asistencia.sistema.model.Auditoria;
import com.asistencia.sistema.repository.AuditoriaRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
public class AuditoriaController {

    private final AuditoriaRepository auditoriaRepository;

    public AuditoriaController(
            AuditoriaRepository auditoriaRepository) {

        this.auditoriaRepository = auditoriaRepository;
    }

    @GetMapping("/auditorias")
    public String listarAuditorias(
            @RequestParam(required = false)
            String administrador,

            @RequestParam(required = false)
            String accion,

            Model model) {

        String administradorLimpio =
                administrador == null
                        ? ""
                        : administrador.trim();

        String accionLimpia =
                accion == null
                        ? ""
                        : accion.trim();

        List<Auditoria> auditorias;

        if (!administradorLimpio.isBlank()
                && !accionLimpia.isBlank()) {

            auditorias = auditoriaRepository
                    .findByNombreUsuarioContainingIgnoreCaseAndAccionContainingIgnoreCaseOrderByFechaHoraDescIdAuditoriaDesc(
                            administradorLimpio,
                            accionLimpia
                    );

        } else if (!administradorLimpio.isBlank()) {

            auditorias = auditoriaRepository
                    .findByNombreUsuarioContainingIgnoreCaseOrderByFechaHoraDescIdAuditoriaDesc(
                            administradorLimpio
                    );

        } else if (!accionLimpia.isBlank()) {

            auditorias = auditoriaRepository
                    .findByAccionContainingIgnoreCaseOrderByFechaHoraDescIdAuditoriaDesc(
                            accionLimpia
                    );

        } else {

            auditorias = auditoriaRepository
                    .findAllByOrderByFechaHoraDescIdAuditoriaDesc();
        }

        model.addAttribute(
                "auditorias",
                auditorias
        );

        model.addAttribute(
                "totalAuditorias",
                auditorias.size()
        );

        model.addAttribute(
                "administradorFiltro",
                administradorLimpio
        );

        model.addAttribute(
                "accionFiltro",
                accionLimpia
        );

        return "auditorias/lista";
    }
}