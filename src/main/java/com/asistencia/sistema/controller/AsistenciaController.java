package com.asistencia.sistema.controller;

import com.asistencia.sistema.model.Asistencia;
import com.asistencia.sistema.model.Empleado;
import com.asistencia.sistema.model.EstadoAsistencia;
import com.asistencia.sistema.repository.AsistenciaRepository;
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
import java.time.LocalDate;
import java.time.LocalTime;
import org.springframework.format.annotation.DateTimeFormat;
import java.util.List;

@Controller
public class AsistenciaController {

    private final AsistenciaRepository asistenciaRepository;
    private final EmpleadoRepository empleadoRepository;

    public AsistenciaController(
            AsistenciaRepository asistenciaRepository,
            EmpleadoRepository empleadoRepository) {

        this.asistenciaRepository = asistenciaRepository;
        this.empleadoRepository = empleadoRepository;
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
                    .findByFechaOrderByIdAsistenciaDesc(fecha);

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
                        asistencia.getEstado() == EstadoAsistencia.PRESENTE)
                .count();

        long tardanzas = asistencias.stream()
                .filter(asistencia ->
                        asistencia.getEstado() == EstadoAsistencia.TARDANZA)
                .count();

        long faltas = asistencias.stream()
                .filter(asistencia ->
                        asistencia.getEstado() == EstadoAsistencia.FALTA)
                .count();

        long justificados = asistencias.stream()
                .filter(asistencia ->
                        asistencia.getEstado() == EstadoAsistencia.JUSTIFICADO)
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
                empleadoRepository.findAllByOrderByApellidosAscNombresAsc()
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
    public String mostrarFormulario(Model model) {

        Asistencia asistencia = new Asistencia();
        asistencia.setFecha(LocalDate.now());

        model.addAttribute("asistencia", asistencia);

        cargarDatosFormulario(model);

        return "asistencias/formulario";
    }

    @GetMapping("/asistencias/editar/{id}")
    public String mostrarFormularioEditar(
            @PathVariable Long id,
            Model model) {

        Asistencia asistencia = asistenciaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No existe una asistencia con el ID: " + id
                ));

        model.addAttribute("asistencia", asistencia);

        model.addAttribute(
                "idEmpleadoSeleccionado",
                asistencia.getEmpleado().getIdEmpleado()
        );

        cargarDatosFormulario(model);

        return "asistencias/formulario";
    }

    @PostMapping("/asistencias/guardar")
    public String guardarAsistencia(
            @Valid @ModelAttribute("asistencia") Asistencia asistencia,
            BindingResult resultado,
            @RequestParam(required = false) Long idEmpleado,
            Model model) {

        Empleado empleado = null;

        if (idEmpleado == null) {

            resultado.rejectValue(
                    "empleado",
                    "empleado.obligatorio",
                    "Debe seleccionar un empleado"
            );

        } else {

            empleado = empleadoRepository.findById(idEmpleado)
                    .orElse(null);

            if (empleado == null) {

                resultado.rejectValue(
                        "empleado",
                        "empleado.invalido",
                        "El empleado seleccionado no existe"
                );

            } else if (!Boolean.TRUE.equals(empleado.getActivo())) {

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
            }
        }

        if (empleado != null && asistencia.getFecha() != null) {

            boolean asistenciaDuplicada;

            if (asistencia.getIdAsistencia() == null) {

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
        if (asistencia.getEstado() == EstadoAsistencia.PRESENTE
                || asistencia.getEstado() == EstadoAsistencia.TARDANZA) {

            if (asistencia.getHoraEntrada() == null) {
                resultado.rejectValue(
                        "horaEntrada",
                        "horaEntrada.obligatoria",
                        "La hora de entrada es obligatoria para este estado"
                );
            }
        }

        if (asistencia.getHoraEntrada() != null
                && asistencia.getHoraSalida() != null
                && !asistencia.getHoraSalida()
                .isAfter(asistencia.getHoraEntrada())) {

            resultado.rejectValue(
                    "horaSalida",
                    "horaSalida.invalida",
                    "La hora de salida debe ser posterior a la hora de entrada"
            );
        }
        if (empleado != null
                && empleado.getHorario() != null
                && asistencia.getHoraEntrada() != null
                && (asistencia.getEstado() == EstadoAsistencia.PRESENTE
                || asistencia.getEstado() == EstadoAsistencia.TARDANZA)) {

            LocalTime horaLimite = empleado.getHorario()
                    .getHoraEntrada()
                    .plusMinutes(
                            empleado.getHorario().getToleranciaMinutos()
                    );

            if (asistencia.getHoraEntrada().isAfter(horaLimite)) {
                asistencia.setEstado(EstadoAsistencia.TARDANZA);
            } else {
                asistencia.setEstado(EstadoAsistencia.PRESENTE);
            }
        }
        if (resultado.hasErrors()) {

            cargarDatosFormulario(model);

            model.addAttribute(
                    "idEmpleadoSeleccionado",
                    idEmpleado
            );

            return "asistencias/formulario";
        }

        if (asistencia.getEstado() == EstadoAsistencia.FALTA
                || asistencia.getEstado() == EstadoAsistencia.JUSTIFICADO) {

            asistencia.setHoraEntrada(null);
            asistencia.setHoraSalida(null);
        }

        asistencia.setEmpleado(empleado);

        asistenciaRepository.save(asistencia);

        return "redirect:/asistencias";
    }
    @PostMapping("/asistencias/eliminar/{id}")
    public String eliminarAsistencia(@PathVariable Long id) {

        Asistencia asistencia = asistenciaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No existe una asistencia con el ID: " + id
                ));

        asistenciaRepository.delete(asistencia);

        return "redirect:/asistencias";
    }

    private void cargarDatosFormulario(Model model) {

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
}