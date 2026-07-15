package com.asistencia.sistema.controller;

import com.asistencia.sistema.model.Auditoria;
import com.asistencia.sistema.repository.AuditoriaRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
public class AuditoriaController {

    private final AuditoriaRepository auditoriaRepository;

    public AuditoriaController(
            AuditoriaRepository auditoriaRepository) {

        this.auditoriaRepository = auditoriaRepository;
    }

    @GetMapping("/auditorias")
    public String listarAuditorias(Model model) {

        List<Auditoria> auditorias =
                auditoriaRepository
                        .findAllByOrderByFechaHoraDescIdAuditoriaDesc();

        model.addAttribute(
                "auditorias",
                auditorias
        );

        model.addAttribute(
                "totalAuditorias",
                auditorias.size()
        );

        return "auditorias/lista";
    }
}