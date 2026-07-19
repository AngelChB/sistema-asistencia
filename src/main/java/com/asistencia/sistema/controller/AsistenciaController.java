package com.asistencia.sistema.controller;

import com.asistencia.sistema.model.Asistencia;
import com.asistencia.sistema.model.Empleado;
import com.asistencia.sistema.model.EstadoAsistencia;
import com.asistencia.sistema.repository.AsistenciaRepository;
import com.asistencia.sistema.repository.EmpleadoRepository;
import com.asistencia.sistema.service.AuditoriaService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Controller
public class AsistenciaController {

    private final AsistenciaRepository asistenciaRepository;
    private final EmpleadoRepository empleadoRepository;
    private final AuditoriaService auditoriaService;

    public AsistenciaController(
            AsistenciaRepository asistenciaRepository,
            EmpleadoRepository empleadoRepository,
            AuditoriaService auditoriaService) {

        this.asistenciaRepository = asistenciaRepository;
        this.empleadoRepository = empleadoRepository;
        this.auditoriaService = auditoriaService;
    }

    @GetMapping("/asistencias")
    public String listarAsistencias(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fecha,

            @RequestParam(required = false)
            Long idEmpleado,

            Model model) {

        List<Asistencia> asistencias;

        if (fecha != null && idEmpleado != null) {

            asistencias = asistenciaRepository
                    .findByEmpleado_IdEmpleadoAndFechaOrderByIdAsistenciaDesc(
                            idEmpleado,
                            fecha
                    );

        } else if (fecha != null) {

            asistencias = asistenciaRepository
                    .findByFechaOrderByIdAsistenciaDesc(
                            fecha
                    );

        } else if (idEmpleado != null) {

            asistencias = asistenciaRepository
                    .findByEmpleado_IdEmpleadoOrderByFechaDescIdAsistenciaDesc(
                            idEmpleado
                    );

        } else {

            asistencias = asistenciaRepository
                    .findAllByOrderByFechaDescIdAsistenciaDesc();
        }

        long presentes = asistencias.stream()
                .filter(asistencia ->
                        asistencia.getEstado()
                                == EstadoAsistencia.PRESENTE)
                .count();

        long tardanzas = asistencias.stream()
                .filter(asistencia ->
                        asistencia.getEstado()
                                == EstadoAsistencia.TARDANZA)
                .count();

        long faltas = asistencias.stream()
                .filter(asistencia ->
                        asistencia.getEstado()
                                == EstadoAsistencia.FALTA)
                .count();

        long justificados = asistencias.stream()
                .filter(asistencia ->
                        asistencia.getEstado()
                                == EstadoAsistencia.JUSTIFICADO)
                .count();

        model.addAttribute(
                "asistencias",
                asistencias
        );

        model.addAttribute(
                "fechaFiltro",
                fecha
        );

        model.addAttribute(
                "idEmpleadoFiltro",
                idEmpleado
        );

        model.addAttribute(
                "empleadosFiltro",
                empleadoRepository
                        .findAllByOrderByApellidosAscNombresAsc()
        );

        model.addAttribute(
                "totalAsistencias",
                asistencias.size()
        );

        model.addAttribute(
                "totalPresentes",
                presentes
        );

        model.addAttribute(
                "totalTardanzas",
                tardanzas
        );

        model.addAttribute(
                "totalFaltas",
                faltas
        );

        model.addAttribute(
                "totalJustificados",
                justificados
        );

        return "asistencias/lista";
    }

    @GetMapping("/asistencias/nueva")
    public String mostrarFormulario(
            @RequestParam(required = false)
            Long idEmpleado,

            @RequestParam(required = false)
            String origen,

            Model model) {

        Asistencia asistencia =
                new Asistencia();

        asistencia.setFecha(
                LocalDate.now()
        );

        boolean vieneDelPanel =
                "panel".equalsIgnoreCase(origen);

        if (vieneDelPanel) {

            asistencia.setHoraEntrada(
                    LocalTime.now()
                            .withSecond(0)
                            .withNano(0)
            );

            asistencia.setEstado(
                    EstadoAsistencia.PRESENTE
            );
        }

        model.addAttribute(
                "asistencia",
                asistencia
        );

        if (idEmpleado != null) {

            empleadoRepository
                    .findById(idEmpleado)
                    .filter(empleado ->
                            Boolean.TRUE.equals(
                                    empleado.getActivo()
                            )
                    )
                    .ifPresent(empleado ->
                            model.addAttribute(
                                    "idEmpleadoSeleccionado",
                                    empleado.getIdEmpleado()
                            )
                    );
        }

        model.addAttribute(
                "origen",
                vieneDelPanel
                        ? "panel"
                        : ""
        );

        cargarDatosFormulario(model);

        return "asistencias/formulario";
    }

    @GetMapping("/asistencias/editar/{id}")
    public String mostrarFormularioEditar(
            @PathVariable Long id,
            Model model) {

        Asistencia asistencia =
                asistenciaRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "No existe una asistencia con el ID: "
                                                + id
                                )
                        );

        model.addAttribute(
                "asistencia",
                asistencia
        );

        model.addAttribute(
                "idEmpleadoSeleccionado",
                asistencia
                        .getEmpleado()
                        .getIdEmpleado()
        );

        model.addAttribute(
                "origen",
                ""
        );

        cargarDatosFormulario(model);

        return "asistencias/formulario";
    }

    @PostMapping("/asistencias/guardar")
    public String guardarAsistencia(
            @Valid
            @ModelAttribute("asistencia")
            Asistencia asistencia,

            BindingResult resultado,

            @RequestParam(required = false)
            Long idEmpleado,

            @RequestParam(required = false)
            String origen,

            Principal principal,

            RedirectAttributes redirectAttributes,

            Model model) {

        boolean esNueva =
                asistencia.getIdAsistencia() == null;

        if (!esNueva) {

            asistenciaRepository
                    .findById(
                            asistencia.getIdAsistencia()
                    )
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "No existe una asistencia con el ID: "
                                            + asistencia
                                            .getIdAsistencia()
                            )
                    );
        }

        Empleado empleado = null;

        if (idEmpleado == null) {

            resultado.rejectValue(
                    "empleado",
                    "empleado.obligatorio",
                    "Debe seleccionar un empleado"
            );

        } else {

            empleado = empleadoRepository
                    .findById(idEmpleado)
                    .orElse(null);

            if (empleado == null) {

                resultado.rejectValue(
                        "empleado",
                        "empleado.invalido",
                        "El empleado seleccionado no existe"
                );

            } else if (!Boolean.TRUE.equals(
                    empleado.getActivo())) {

                resultado.rejectValue(
                        "empleado",
                        "empleado.inactivo",
                        "El empleado seleccionado está inactivo"
                );

            } else if (empleado.getHorario() == null) {

                resultado.rejectValue(
                        "empleado",
                        "empleado.sinHorario",
                        "El empleado no tiene un horario laboral asignado"
                );

            } else if (!Boolean.TRUE.equals(
                    empleado.getHorario().getActivo())) {

                resultado.rejectValue(
                        "empleado",
                        "empleado.horarioInactivo",
                        "El horario asignado al empleado está inactivo"
                );
            }
        }

        if (empleado != null
                && asistencia.getFecha() != null) {

            boolean asistenciaDuplicada;

            if (esNueva) {

                asistenciaDuplicada =
                        asistenciaRepository
                                .existsByEmpleado_IdEmpleadoAndFecha(
                                        idEmpleado,
                                        asistencia.getFecha()
                                );

            } else {

                asistenciaDuplicada =
                        asistenciaRepository
                                .existsByEmpleado_IdEmpleadoAndFechaAndIdAsistenciaNot(
                                        idEmpleado,
                                        asistencia.getFecha(),
                                        asistencia.getIdAsistencia()
                                );
            }

            if (asistenciaDuplicada) {

                resultado.rejectValue(
                        "fecha",
                        "asistencia.duplicada",
                        "Ya existe una asistencia para este empleado en esta fecha"
                );
            }
        }

        if (asistencia.getEstado()
                == EstadoAsistencia.PRESENTE
                || asistencia.getEstado()
                == EstadoAsistencia.TARDANZA) {

            if (asistencia.getHoraEntrada() == null) {

                resultado.rejectValue(
                        "horaEntrada",
                        "horaEntrada.obligatoria",
                        "La hora de entrada es obligatoria para este estado"
                );
            }
        }

        /*
         * Calcula automáticamente si corresponde
         * PRESENTE o TARDANZA.
         */
        if (empleado != null
                && empleado.getHorario() != null
                && empleado.getHorario().getHoraEntrada() != null
                && asistencia.getHoraEntrada() != null
                && (
                asistencia.getEstado()
                        == EstadoAsistencia.PRESENTE
                        || asistencia.getEstado()
                        == EstadoAsistencia.TARDANZA
        )) {

            int tolerancia =
                    empleado
                            .getHorario()
                            .getToleranciaMinutos() == null
                            ? 0
                            : empleado
                            .getHorario()
                            .getToleranciaMinutos();

            LocalTime horaLimite =
                    empleado
                            .getHorario()
                            .getHoraEntrada()
                            .plusMinutes(tolerancia);

            if (asistencia
                    .getHoraEntrada()
                    .isAfter(horaLimite)) {

                asistencia.setEstado(
                        EstadoAsistencia.TARDANZA
                );

            } else {

                asistencia.setEstado(
                        EstadoAsistencia.PRESENTE
                );
            }
        }

        if (resultado.hasErrors()) {

            cargarDatosFormulario(model);

            model.addAttribute(
                    "idEmpleadoSeleccionado",
                    idEmpleado
            );

            model.addAttribute(
                    "origen",
                    "panel".equalsIgnoreCase(origen)
                            ? "panel"
                            : ""
            );

            return "asistencias/formulario";
        }

        /*
         * Las faltas y justificaciones no deben
         * conservar horas de entrada o salida.
         */
        if (asistencia.getEstado()
                == EstadoAsistencia.FALTA
                || asistencia.getEstado()
                == EstadoAsistencia.JUSTIFICADO) {

            asistencia.setHoraEntrada(null);
            asistencia.setHoraSalida(null);
        }

        asistencia.setEmpleado(
                empleado
        );

        Asistencia asistenciaGuardada =
                asistenciaRepository.save(
                        asistencia
                );

        if (esNueva) {

            auditoriaService.registrar(
                    obtenerUsuarioActual(principal),
                    "ASISTENCIA REGISTRADA",
                    "Se registró una asistencia con ID "
                            + asistenciaGuardada
                            .getIdAsistencia()
                            + ". "
                            + obtenerDescripcionAsistencia(
                            asistenciaGuardada
                    )
            );

        } else {

            auditoriaService.registrar(
                    obtenerUsuarioActual(principal),
                    "ASISTENCIA ACTUALIZADA",
                    "Se actualizó la asistencia con ID "
                            + asistenciaGuardada
                            .getIdAsistencia()
                            + ". "
                            + obtenerDescripcionAsistencia(
                            asistenciaGuardada
                    )
            );
        }

        if ("panel".equalsIgnoreCase(origen)) {

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "La asistencia fue registrada correctamente."
            );

            return "redirect:/";
        }

        if (esNueva) {

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "La asistencia fue registrada correctamente."
            );

        } else {

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "La asistencia fue actualizada correctamente."
            );
        }

        return "redirect:/asistencias";
    }

    @PostMapping("/asistencias/eliminar/{id}")
    public String eliminarAsistencia(
            @PathVariable Long id,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        Asistencia asistencia =
                asistenciaRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "No existe una asistencia con el ID: "
                                                + id
                                )
                        );

        String descripcion =
                obtenerDescripcionAsistencia(
                        asistencia
                );

        asistenciaRepository.delete(
                asistencia
        );

        auditoriaService.registrar(
                obtenerUsuarioActual(principal),
                "ASISTENCIA ELIMINADA",
                "Se eliminó la asistencia con ID "
                        + id
                        + ". "
                        + descripcion
        );

        redirectAttributes.addFlashAttribute(
                "mensajeExito",
                "La asistencia fue eliminada correctamente."
        );

        return "redirect:/asistencias";
    }

    private void cargarDatosFormulario(
            Model model) {

        model.addAttribute(
                "empleados",
                empleadoRepository
                        .findByActivoTrueOrderByApellidosAscNombresAsc()
        );

        model.addAttribute(
                "estados",
                EstadoAsistencia.values()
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

    private String obtenerDescripcionAsistencia(
            Asistencia asistencia) {

        StringBuilder descripcion =
                new StringBuilder();

        descripcion.append(
                "Empleado: "
        );

        if (asistencia.getEmpleado() == null) {

            descripcion.append(
                    "Sin empleado"
            );

        } else {

            descripcion.append(
                    obtenerNombreCompleto(
                            asistencia.getEmpleado()
                    )
            );

            if (asistencia
                    .getEmpleado()
                    .getIdEmpleado() != null) {

                descripcion.append(
                        " (ID "
                );

                descripcion.append(
                        asistencia
                                .getEmpleado()
                                .getIdEmpleado()
                );

                descripcion.append(
                        ")"
                );
            }
        }

        if (asistencia.getFecha() != null) {

            DateTimeFormatter formatoFecha =
                    DateTimeFormatter.ofPattern(
                            "dd/MM/yyyy"
                    );

            descripcion.append(
                    ", fecha: "
            );

            descripcion.append(
                    asistencia
                            .getFecha()
                            .format(formatoFecha)
            );
        }

        if (asistencia.getEstado() != null) {

            descripcion.append(
                    ", estado: "
            );

            descripcion.append(
                    asistencia
                            .getEstado()
                            .name()
            );
        }

        DateTimeFormatter formatoHora =
                DateTimeFormatter.ofPattern(
                        "HH:mm"
                );

        if (asistencia.getHoraEntrada() != null) {

            descripcion.append(
                    ", entrada: "
            );

            descripcion.append(
                    asistencia
                            .getHoraEntrada()
                            .format(formatoHora)
            );
        }

        if (asistencia.getHoraSalida() != null) {

            descripcion.append(
                    ", salida: "
            );

            descripcion.append(
                    asistencia
                            .getHoraSalida()
                            .format(formatoHora)
            );
        }

        return descripcion.toString();
    }

    private String obtenerNombreCompleto(
            Empleado empleado) {

        String nombres =
                empleado.getNombres() == null
                        ? ""
                        : empleado
                        .getNombres()
                        .trim();

        String apellidos =
                empleado.getApellidos() == null
                        ? ""
                        : empleado
                        .getApellidos()
                        .trim();

        String nombreCompleto =
                (nombres + " " + apellidos)
                        .trim();

        return nombreCompleto.isBlank()
                ? "Empleado sin nombre"
                : nombreCompleto;
    }
}