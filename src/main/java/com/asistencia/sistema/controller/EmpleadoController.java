package com.asistencia.sistema.controller;

import com.asistencia.sistema.model.Area;
import com.asistencia.sistema.model.Empleado;
import com.asistencia.sistema.repository.AreaRepository;
import com.asistencia.sistema.repository.EmpleadoRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class EmpleadoController {

    private final EmpleadoRepository empleadoRepository;
    private final AreaRepository areaRepository;

    public EmpleadoController(
            EmpleadoRepository empleadoRepository,
            AreaRepository areaRepository) {

        this.empleadoRepository = empleadoRepository;
        this.areaRepository = areaRepository;
    }

    @GetMapping("/empleados")
    public String listarEmpleados(Model model) {

        model.addAttribute(
                "empleados",
                empleadoRepository.findAll()
        );

        return "empleados/lista";
    }

    @GetMapping("/empleados/nuevo")
    public String mostrarFormulario(Model model) {

        model.addAttribute("empleado", new Empleado());

        model.addAttribute(
                "areas",
                areaRepository.findByActivoTrueOrderByNombreAsc()
        );

        return "empleados/formulario";
    }

    @GetMapping("/empleados/editar/{id}")
    public String mostrarFormularioEditar(
            @PathVariable Long id,
            Model model) {

        Empleado empleado = empleadoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No existe un empleado con el ID: " + id
                ));

        model.addAttribute("empleado", empleado);

        model.addAttribute(
                "areas",
                areaRepository.findByActivoTrueOrderByNombreAsc()
        );

        return "empleados/formulario";
    }

    @PostMapping("/empleados/guardar")
    public String guardarEmpleado(
            @ModelAttribute Empleado empleado,
            @RequestParam Long idArea) {

        Area area = areaRepository.findById(idArea)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No existe un área con el ID: " + idArea
                ));

        empleado.setArea(area);

        if (empleado.getActivo() == null) {
            empleado.setActivo(true);
        }

        empleadoRepository.save(empleado);

        return "redirect:/empleados";
    }

    @PostMapping("/empleados/cambiar-estado/{id}")
    public String cambiarEstado(@PathVariable Long id) {

        Empleado empleado = empleadoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No existe un empleado con el ID: " + id
                ));

        empleado.setActivo(!Boolean.TRUE.equals(empleado.getActivo()));

        empleadoRepository.save(empleado);

        return "redirect:/empleados";
    }


}