package com.asistencia.sistema.controller;

import com.asistencia.sistema.repository.AsistenciaRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AsistenciaController {

    private final AsistenciaRepository asistenciaRepository;

    public AsistenciaController(
            AsistenciaRepository asistenciaRepository) {

        this.asistenciaRepository = asistenciaRepository;
    }

    @GetMapping("/asistencias")
    public String listarAsistencias(Model model) {

        model.addAttribute(
                "asistencias",
                asistenciaRepository
                        .findAllByOrderByFechaDescIdAsistenciaDesc()
        );

        return "asistencias/lista";
    }
}