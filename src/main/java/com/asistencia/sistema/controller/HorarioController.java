package com.asistencia.sistema.controller;

import org.springframework.orm.ObjectOptimisticLockingFailureException;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;
import com.asistencia.sistema.model.Horario;
import com.asistencia.sistema.repository.EmpleadoRepository;
import com.asistencia.sistema.repository.HorarioRepository;
import com.asistencia.sistema.service.AuditoriaService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.format.DateTimeFormatter;

@Controller
public class HorarioController {

    private final HorarioRepository horarioRepository;
    private final EmpleadoRepository empleadoRepository;
    private final AuditoriaService auditoriaService;

    public HorarioController(
            HorarioRepository horarioRepository,
            EmpleadoRepository empleadoRepository,
            AuditoriaService auditoriaService) {

        this.horarioRepository = horarioRepository;
        this.empleadoRepository = empleadoRepository;
        this.auditoriaService = auditoriaService;
    }

    @GetMapping("/horarios")
    public String listarHorarios(
            Model model) {

        model.addAttribute(
                "horarios",
                horarioRepository
                        .findAllByOrderByNombreAsc()
        );

        return "horarios/lista";
    }

    @GetMapping("/horarios/nuevo")
    public String mostrarFormulario(
            Model model) {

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

        Horario horario =
                horarioRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "No existe un horario con el ID: "
                                                + id
                                )
                        );

        model.addAttribute(
                "horario",
                horario
        );

        return "horarios/formulario";
    }

    @PostMapping("/horarios/guardar")
    @Transactional
    public String guardarHorario(
            @Valid
            @ModelAttribute("horario")
            Horario horario,

            BindingResult resultado,

            Principal principal,

            RedirectAttributes redirectAttributes) {

        boolean esNuevo =
                horario.getIdHorario() == null;

        Horario horarioAnterior = null;

        if (!esNuevo) {

            horarioAnterior =
                    horarioRepository
                            .findById(
                                    horario.getIdHorario()
                            )
                            .orElseThrow(() ->
                                    new IllegalArgumentException(
                                            "No existe un horario con el ID: "
                                                    + horario.getIdHorario()
                                    )
                            );
        }

        if (horarioAnterior != null) {
            if (horario.getVersion() == null || !Objects.equals(horario.getVersion(), horarioAnterior.getVersion())) {
                throw new ObjectOptimisticLockingFailureException(Horario.class, horario.getIdHorario());
            }
            horario.setVersion(horarioAnterior.getVersion());
        }

        normalizarHorario(
                horario
        );

        validarNombreDuplicado(
                horario,
                esNuevo,
                resultado
        );

        /*
         * La validación de entrada y salida se realiza
         * en Horario.java mediante @AssertTrue.
         */
        if (resultado.hasErrors()) {

            return "horarios/formulario";
        }

        if (esNuevo) {

            horario.setActivo(
                    true
            );

        } else {

            horario.setActivo(
                    horarioAnterior.getActivo()
            );
        }

        Horario horarioGuardado = horarioRepository.saveAndFlush(horario);

        if (esNuevo) {

            auditoriaService.registrar(
                    obtenerUsuarioActual(principal),
                    "HORARIO CREADO",
                    "Se registró el horario "
                            + obtenerDescripcionHorario(
                            horarioGuardado
                    )
                            + " con ID "
                            + horarioGuardado.getIdHorario()
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "El horario fue registrado correctamente."
            );

        } else {

            auditoriaService.registrar(
                    obtenerUsuarioActual(principal),
                    "HORARIO ACTUALIZADO",
                    "Se actualizaron los datos del horario "
                            + obtenerDescripcionHorario(
                            horarioGuardado
                    )
                            + " con ID "
                            + horarioGuardado.getIdHorario()
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "El horario fue actualizado correctamente."
            );
        }

        return "redirect:/horarios";
    }

    @PostMapping("/horarios/cambiar-estado/{id}")
    @Transactional
    public String cambiarEstado(
            @PathVariable Long id,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        Horario horario =
                horarioRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "No existe un horario con el ID: "
                                                + id
                                )
                        );

        boolean estabaActivo =
                Boolean.TRUE.equals(
                        horario.getActivo()
                );

        /*
         * No permite desactivar un horario mientras
         * tenga empleados activos asignados.
         */
        if (estabaActivo
                && empleadoRepository
                .existsByHorario_IdHorarioAndActivoTrue(id)) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "No se puede desactivar el horario porque tiene empleados activos asignados."
            );

            return "redirect:/horarios";
        }

        horario.setActivo(
                !estabaActivo
        );

        Horario horarioGuardado =
                horarioRepository.saveAndFlush(
                        horario
                );

        if (estabaActivo) {

            auditoriaService.registrar(
                    obtenerUsuarioActual(principal),
                    "HORARIO DESACTIVADO",
                    "Se desactivó el horario "
                            + obtenerDescripcionHorario(
                            horarioGuardado
                    )
                            + " con ID "
                            + horarioGuardado.getIdHorario()
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "El horario fue desactivado correctamente."
            );

        } else {

            auditoriaService.registrar(
                    obtenerUsuarioActual(principal),
                    "HORARIO ACTIVADO",
                    "Se activó el horario "
                            + obtenerDescripcionHorario(
                            horarioGuardado
                    )
                            + " con ID "
                            + horarioGuardado.getIdHorario()
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "El horario fue activado correctamente."
            );
        }

        return "redirect:/horarios";
    }

    private void validarNombreDuplicado(
            Horario horario,
            boolean esNuevo,
            BindingResult resultado) {

        if (resultado.hasFieldErrors("nombre")) {
            return;
        }

        if (horario.getNombre() == null
                || horario.getNombre().isBlank()) {

            resultado.rejectValue(
                    "nombre",
                    "horario.nombre.obligatorio",
                    "El nombre del horario es obligatorio"
            );

            return;
        }

        boolean nombreDuplicado;

        if (esNuevo) {

            nombreDuplicado =
                    horarioRepository
                            .existsByNombreIgnoreCase(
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
                    "horario.nombre.duplicado",
                    "Ya existe un horario registrado con este nombre"
            );
        }
    }

    private void normalizarHorario(
            Horario horario) {

        if (horario.getNombre() == null) {
            return;
        }

        String nombreLimpio =
                horario.getNombre().strip();

        horario.setNombre(
                nombreLimpio.isBlank()
                        ? null
                        : nombreLimpio
        );
    }

    private String obtenerUsuarioActual(
            Principal principal) {

        if (principal == null
                || principal.getName() == null
                || principal.getName().isBlank()) {

            return "SISTEMA";
        }

        return principal.getName();
    }

    private String obtenerDescripcionHorario(
            Horario horario) {

        String nombre =
                horario.getNombre() == null
                        || horario.getNombre().isBlank()
                        ? "Sin nombre"
                        : horario.getNombre().strip();

        if (horario.getHoraEntrada() == null
                || horario.getHoraSalida() == null) {

            return nombre;
        }

        DateTimeFormatter formatoHora =
                DateTimeFormatter.ofPattern(
                        "HH:mm"
                );

        String horaEntrada =
                horario
                        .getHoraEntrada()
                        .format(formatoHora);

        String horaSalida =
                horario
                        .getHoraSalida()
                        .format(formatoHora);

        return nombre
                + " ("
                + horaEntrada
                + " - "
                + horaSalida
                + ")";
    }
}