package com.asistencia.sistema.controller;

import com.asistencia.sistema.model.Area;
import com.asistencia.sistema.model.Empleado;
import com.asistencia.sistema.repository.AreaRepository;
import com.asistencia.sistema.repository.EmpleadoRepository;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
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
            @Valid @ModelAttribute("empleado") Empleado empleado,
            BindingResult resultado,
            @RequestParam(required = false) Long idArea,
            Model model) {

        Area area = null;

        if (idArea == null) {

            resultado.rejectValue(
                    "area",
                    "area.obligatoria",
                    "Debe seleccionar un área"
            );

        } else {

            area = areaRepository.findById(idArea).orElse(null);

            if (area == null) {
                resultado.rejectValue(
                        "area",
                        "area.invalida",
                        "El área seleccionada no existe"
                );
            }
        }

        if (!resultado.hasFieldErrors("dni")) {

            boolean dniDuplicado;

            if (empleado.getIdEmpleado() == null) {
                dniDuplicado = empleadoRepository.existsByDni(
                        empleado.getDni()
                );
            } else {
                dniDuplicado =
                        empleadoRepository.existsByDniAndIdEmpleadoNot(
                                empleado.getDni(),
                                empleado.getIdEmpleado()
                        );
            }

            if (dniDuplicado) {
                resultado.rejectValue(
                        "dni",
                        "dni.duplicado",
                        "Ya existe un empleado registrado con este DNI"
                );
            }
        }

        if (!resultado.hasFieldErrors("correo")) {

            boolean correoDuplicado;

            if (empleado.getIdEmpleado() == null) {
                correoDuplicado =
                        empleadoRepository.existsByCorreoIgnoreCase(
                                empleado.getCorreo()
                        );
            } else {
                correoDuplicado =
                        empleadoRepository
                                .existsByCorreoIgnoreCaseAndIdEmpleadoNot(
                                        empleado.getCorreo(),
                                        empleado.getIdEmpleado()
                                );
            }

            if (correoDuplicado) {
                resultado.rejectValue(
                        "correo",
                        "correo.duplicado",
                        "Ya existe un empleado registrado con este correo"
                );
            }
        }

        if (resultado.hasErrors()) {

            model.addAttribute(
                    "areas",
                    areaRepository.findByActivoTrueOrderByNombreAsc()
            );

            model.addAttribute(
                    "idAreaSeleccionada",
                    idArea
            );

            return "empleados/formulario";
        }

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

        empleado.setActivo(
                !Boolean.TRUE.equals(empleado.getActivo())
        );

        empleadoRepository.save(empleado);

        return "redirect:/empleados";
    }
}