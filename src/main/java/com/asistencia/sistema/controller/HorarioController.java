package com.asistencia.sistema.controller;

import com.asistencia.sistema.model.Horario;
import com.asistencia.sistema.repository.HorarioRepository;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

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

    @GetMapping("/horarios/nuevo")
    public String mostrarFormulario(Model model) {

        model.addAttribute(
                "horario",
                new Horario()
        );

        return "horarios/formulario";
    }

    @GetMapping("/horarios/editar/{id}")
    public String mostrarFormularioEditar(
            @PathVariable Long id,
            Model model) {

        Horario horario = horarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No existe un horario con el ID: " + id
                ));

        model.addAttribute("horario", horario);

        return "horarios/formulario";
    }

    @PostMapping("/horarios/guardar")
    public String guardarHorario(
            @Valid @ModelAttribute("horario") Horario horario,
            BindingResult resultado) {

        if (!resultado.hasFieldErrors("nombre")) {

            boolean nombreDuplicado;

            if (horario.getIdHorario() == null) {

                nombreDuplicado =
                        horarioRepository.existsByNombreIgnoreCase(
                                horario.getNombre()
                        );

            } else {

                nombreDuplicado =
                        horarioRepository
                                .existsByNombreIgnoreCaseAndIdHorarioNot(
                                        horario.getNombre(),
                                        horario.getIdHorario()
                                );
            }

            if (nombreDuplicado) {

                resultado.rejectValue(
                        "nombre",
                        "nombre.duplicado",
                        "Ya existe un horario con este nombre"
                );
            }
        }

        if (horario.getHoraEntrada() != null
                && horario.getHoraSalida() != null
                && !horario.getHoraSalida()
                .isAfter(horario.getHoraEntrada())) {

            resultado.rejectValue(
                    "horaSalida",
                    "horaSalida.invalida",
                    "La hora de salida debe ser posterior a la hora de entrada"
            );
        }

        if (resultado.hasErrors()) {
            return "horarios/formulario";
        }

        if (horario.getActivo() == null) {
            horario.setActivo(true);
        }

        horarioRepository.save(horario);

        return "redirect:/horarios";
    }

    @PostMapping("/horarios/cambiar-estado/{id}")
    public String cambiarEstado(@PathVariable Long id) {

        Horario horario = horarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No existe un horario con el ID: " + id
                ));

        horario.setActivo(
                !Boolean.TRUE.equals(horario.getActivo())
        );

        horarioRepository.save(horario);

        return "redirect:/horarios";
    }
}