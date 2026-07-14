package com.asistencia.sistema.controller;

import com.asistencia.sistema.model.Area;
import com.asistencia.sistema.repository.AreaRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import jakarta.validation.Valid;
import org.springframework.validation.BindingResult;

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

    @GetMapping("/areas/editar/{id}")
    public String mostrarFormularioEditar(@PathVariable Long id, Model model) {

        Area area = areaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No existe un área con el ID: " + id
                ));

        model.addAttribute("area", area);

        return "areas/formulario";
    }

    @PostMapping("/areas/guardar")
    public String guardarArea(
            @Valid @ModelAttribute("area") Area area,
            BindingResult resultado) {

        if (resultado.hasErrors()) {
            return "areas/formulario";
        }

        if (area.getActivo() == null) {
            area.setActivo(true);
        }

        areaRepository.save(area);

        return "redirect:/areas";
    }

    @PostMapping("/areas/cambiar-estado/{id}")
    public String cambiarEstado(@PathVariable Long id) {

        Area area = areaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No existe un área con el ID: " + id
                ));

        area.setActivo(!Boolean.TRUE.equals(area.getActivo()));

        areaRepository.save(area);

        return "redirect:/areas";
    }
}