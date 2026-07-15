package com.asistencia.sistema.controller;

import com.asistencia.sistema.model.Asistencia;
import com.asistencia.sistema.model.Empleado;
import com.asistencia.sistema.model.EstadoAsistencia;
import com.asistencia.sistema.model.Horario;
import com.asistencia.sistema.repository.AsistenciaRepository;
import com.asistencia.sistema.repository.EmpleadoRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalTime;

@Controller
public class MarcacionController {

    private final EmpleadoRepository empleadoRepository;
    private final AsistenciaRepository asistenciaRepository;

    public MarcacionController(
            EmpleadoRepository empleadoRepository,
            AsistenciaRepository asistenciaRepository) {

        this.empleadoRepository = empleadoRepository;
        this.asistenciaRepository = asistenciaRepository;
    }

    @GetMapping("/marcacion")
    public String mostrarMarcacion(Model model) {

        model.addAttribute(
                "fechaActual",
                LocalDate.now()
        );

        model.addAttribute(
                "horaActual",
                obtenerHoraActual()
        );

        return "marcacion/formulario";
    }

    @PostMapping("/marcacion")
    public String registrarMarcacion(
            @RequestParam(required = false) String dni,
            RedirectAttributes redirectAttributes) {

        String dniLimpio = dni == null
                ? ""
                : dni.trim();

        if (!dniLimpio.matches("\\d{8}")) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "El DNI debe contener exactamente 8 números"
            );

            return "redirect:/marcacion";
        }

        Empleado empleado = empleadoRepository
                .findByDniAndActivoTrue(dniLimpio)
                .orElse(null);

        if (empleado == null) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "No existe un empleado activo con el DNI ingresado"
            );

            return "redirect:/marcacion";
        }

        Horario horario = empleado.getHorario();

        if (horario == null) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "El empleado no tiene un horario laboral asignado"
            );

            return "redirect:/marcacion";
        }

        LocalDate fechaActual = LocalDate.now();
        LocalTime horaActual = obtenerHoraActual();

        Asistencia asistencia = asistenciaRepository
                .findByEmpleado_IdEmpleadoAndFecha(
                        empleado.getIdEmpleado(),
                        fechaActual
                )
                .orElse(null);

        if (asistencia == null) {

            registrarEntrada(
                    empleado,
                    horario,
                    fechaActual,
                    horaActual
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Entrada registrada correctamente para "
                            + empleado.getNombres()
                            + " "
                            + empleado.getApellidos()
                            + " a las "
                            + horaActual
            );

            return "redirect:/marcacion";
        }

        if (asistencia.getEstado() == EstadoAsistencia.FALTA
                || asistencia.getEstado()
                == EstadoAsistencia.JUSTIFICADO) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "El empleado tiene una asistencia registrada como "
                            + asistencia.getEstado()
            );

            return "redirect:/marcacion";
        }

        if (asistencia.getHoraEntrada() == null) {

            asistencia.setHoraEntrada(horaActual);

            asistencia.setEstado(
                    calcularEstado(horario, horaActual)
            );

            asistenciaRepository.save(asistencia);

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Entrada registrada correctamente a las "
                            + horaActual
            );

            return "redirect:/marcacion";
        }

        if (asistencia.getHoraSalida() == null) {

            if (!horaActual.isAfter(
                    asistencia.getHoraEntrada())) {

                redirectAttributes.addFlashAttribute(
                        "mensajeError",
                        "La salida debe ser posterior a la entrada"
                );

                return "redirect:/marcacion";
            }

            asistencia.setHoraSalida(horaActual);

            asistenciaRepository.save(asistencia);

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Salida registrada correctamente para "
                            + empleado.getNombres()
                            + " "
                            + empleado.getApellidos()
                            + " a las "
                            + horaActual
            );

            return "redirect:/marcacion";
        }

        redirectAttributes.addFlashAttribute(
                "mensajeError",
                "El empleado ya registró su entrada y salida del día"
        );

        return "redirect:/marcacion";
    }

    private void registrarEntrada(
            Empleado empleado,
            Horario horario,
            LocalDate fecha,
            LocalTime hora) {

        Asistencia asistencia = new Asistencia();

        asistencia.setEmpleado(empleado);
        asistencia.setFecha(fecha);
        asistencia.setHoraEntrada(hora);
        asistencia.setEstado(
                calcularEstado(horario, hora)
        );

        asistencia.setObservacion(
                "Marcación automática por DNI"
        );

        asistenciaRepository.save(asistencia);
    }

    private EstadoAsistencia calcularEstado(
            Horario horario,
            LocalTime horaEntrada) {

        int tolerancia = horario.getToleranciaMinutos() != null
                ? horario.getToleranciaMinutos()
                : 0;

        LocalTime horaLimite = horario
                .getHoraEntrada()
                .plusMinutes(tolerancia);

        if (horaEntrada.isAfter(horaLimite)) {
            return EstadoAsistencia.TARDANZA;
        }

        return EstadoAsistencia.PRESENTE;
    }

    private LocalTime obtenerHoraActual() {

        return LocalTime.now()
                .withSecond(0)
                .withNano(0);
    }
}