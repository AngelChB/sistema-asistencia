package com.asistencia.sistema.controller;

import com.asistencia.sistema.repository.HorarioRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HorarioController {

    private final HorarioRepository horarioRepository;

    public HorarioController(
            HorarioRepository horarioRepository) {

        this.horarioRepository = horarioRepository;
    }

    @GetMapping("/horarios")
    public String listarHorarios(Model model) {

        model.addAttribute(
                "horarios",
                horarioRepository.findAllByOrderByNombreAsc()
        );

        return "horarios/lista";
    }
}