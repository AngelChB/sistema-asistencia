package com.asistencia.sistema.controller;

import com.asistencia.sistema.model.Area;
import com.asistencia.sistema.repository.AreaRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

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

    @GetMapping("/areas/nueva")
    public String mostrarFormulario(Model model) {
        model.addAttribute("area", new Area());
        return "areas/formulario";
    }

    @PostMapping("/areas/guardar")
    public String guardarArea(@ModelAttribute Area area) {
        area.setActivo(true);
        areaRepository.save(area);

        return "redirect:/areas";
    }
}