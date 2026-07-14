package com.asistencia.sistema.controller;

import com.asistencia.sistema.repository.EmpleadoRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class EmpleadoController {

    private final EmpleadoRepository empleadoRepository;

    public EmpleadoController(EmpleadoRepository empleadoRepository) {
        this.empleadoRepository = empleadoRepository;
    }

    @GetMapping("/empleados")
    public String listarEmpleados(Model model) {

        model.addAttribute(
                "empleados",
                empleadoRepository.findAll()
        );

        return "empleados/lista";
    }
}