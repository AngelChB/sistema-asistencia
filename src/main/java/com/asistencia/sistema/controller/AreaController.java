package com.asistencia.sistema.controller;

import com.asistencia.sistema.repository.AreaRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AreaController {

    private final AreaRepository areaRepository;

    public AreaController(AreaRepository areaRepository) {
        this.areaRepository = areaRepository;
    }

    @GetMapping("/areas")
    public String listarAreas(Model model) {
        model.addAttribute("areas", areaRepository.findAll());
        return "areas/lista";
    }
}