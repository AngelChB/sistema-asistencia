package com.asistencia.sistema.controller;

import com.asistencia.sistema.model.Asistencia;
import com.asistencia.sistema.model.Empleado;
import com.asistencia.sistema.model.EstadoAsistencia;
import com.asistencia.sistema.model.Horario;
import com.asistencia.sistema.repository.AsistenciaRepository;
import com.asistencia.sistema.repository.EmpleadoRepository;
import com.asistencia.sistema.service.AuditoriaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

@Controller
public class MarcacionController {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(MarcacionController.class);

    private final EmpleadoRepository empleadoRepository;
    private final AsistenciaRepository asistenciaRepository;
    private final AuditoriaService auditoriaService;

    public MarcacionController(
            EmpleadoRepository empleadoRepository,
            AsistenciaRepository asistenciaRepository,
            AuditoriaService auditoriaService) {

        this.empleadoRepository = empleadoRepository;
        this.asistenciaRepository = asistenciaRepository;
        this.auditoriaService = auditoriaService;
    }

    @GetMapping("/marcacion")
    public String mostrarMarcacion(
            Model model) {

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
            @RequestParam(required = false)
            String dni,

            Principal principal,
            RedirectAttributes redirectAttributes) {

        String dniLimpio =
                dni == null
                        ? ""
                        : dni.trim();

        if (!dniLimpio.matches("\\d{8}")) {

            registrarMarcacionRechazada(
                    principal,
                    "DNI inválido: "
                            + enmascararDni(dniLimpio)
                            + ". Debe contener exactamente 8 números."
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "El DNI debe contener exactamente 8 números"
            );

            return "redirect:/marcacion";
        }

        Empleado empleado =
                empleadoRepository
                        .findByDniAndActivoTrue(
                                dniLimpio
                        )
                        .orElse(null);

        if (empleado == null) {

            registrarMarcacionRechazada(
                    principal,
                    "No existe un empleado activo con el DNI "
                            + enmascararDni(dniLimpio)
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "No existe un empleado activo con el DNI ingresado"
            );

            return "redirect:/marcacion";
        }

        Horario horario =
                empleado.getHorario();

        if (horario == null) {

            registrarMarcacionRechazada(
                    principal,
                    "El empleado "
                            + obtenerNombreCompleto(empleado)
                            + " no tiene un horario laboral asignado"
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "El empleado no tiene un horario laboral asignado"
            );

            return "redirect:/marcacion";
        }

        if (!Boolean.TRUE.equals(
                horario.getActivo())) {

            registrarMarcacionRechazada(
                    principal,
                    "El empleado "
                            + obtenerNombreCompleto(empleado)
                            + " tiene un horario laboral inactivo"
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "El horario laboral del empleado se encuentra inactivo"
            );

            return "redirect:/marcacion";
        }

        if (horario.getHoraEntrada() == null) {

            registrarMarcacionRechazada(
                    principal,
                    "El horario del empleado "
                            + obtenerNombreCompleto(empleado)
                            + " no tiene una hora de entrada configurada"
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "El horario del empleado no tiene una hora de entrada configurada"
            );

            return "redirect:/marcacion";
        }

        LocalDate fechaActual =
                LocalDate.now();

        LocalTime horaActual =
                obtenerHoraActual();

        Asistencia asistencia =
                asistenciaRepository
                        .findByEmpleado_IdEmpleadoAndFecha(
                                empleado.getIdEmpleado(),
                                fechaActual
                        )
                        .orElse(null);

        /*
         * Primera marcación del día:
         * registra la hora de entrada.
         */
        if (asistencia == null) {

            try {

                Asistencia asistenciaGuardada =
                        registrarEntrada(
                                empleado,
                                horario,
                                fechaActual,
                                horaActual
                        );

                registrarAuditoriaSegura(
                        principal,
                        "ENTRADA REGISTRADA",
                        crearDetalleMarcacion(
                                asistenciaGuardada,
                                "Se registró la entrada"
                        )
                );

                redirectAttributes.addFlashAttribute(
                        "mensajeExito",
                        "Entrada registrada correctamente a las "
                                + formatearHora(horaActual)
                );

            } catch (DataIntegrityViolationException excepcion) {

                /*
                 * Puede ocurrir cuando dos solicitudes intentan
                 * registrar simultáneamente la primera marcación.
                 */
                LOGGER.warn(
                        "Se detectó una marcación simultánea. "
                                + "Empleado ID: {}, fecha: {}",
                        empleado.getIdEmpleado(),
                        fechaActual
                );

                registrarMarcacionRechazada(
                        principal,
                        "Se detectó una marcación simultánea para "
                                + obtenerNombreCompleto(empleado)
                                + " (ID "
                                + empleado.getIdEmpleado()
                                + "), fecha: "
                                + formatearFecha(fechaActual)
                );

                redirectAttributes.addFlashAttribute(
                        "mensajeError",
                        "La marcación ya fue procesada. "
                                + "Vuelve a intentarlo para registrar la salida."
                );
            }

            return "redirect:/marcacion";
        }

        /*
         * No permite marcar cuando la asistencia está
         * registrada como falta o justificada.
         */
        if (asistencia.getEstado()
                == EstadoAsistencia.FALTA
                || asistencia.getEstado()
                == EstadoAsistencia.JUSTIFICADO) {

            registrarMarcacionRechazada(
                    principal,
                    "El empleado "
                            + obtenerNombreCompleto(empleado)
                            + " tiene la asistencia del "
                            + formatearFecha(fechaActual)
                            + " registrada como "
                            + asistencia.getEstado()
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "El empleado tiene una asistencia registrada como "
                            + asistencia.getEstado()
            );

            return "redirect:/marcacion";
        }

        /*
         * Si existe la asistencia, pero no tiene entrada,
         * completa la hora de entrada.
         */
        if (asistencia.getHoraEntrada() == null) {

            asistencia.setHoraEntrada(
                    horaActual
            );

            asistencia.setEstado(
                    calcularEstado(
                            horario,
                            horaActual
                    )
            );

            Asistencia asistenciaGuardada =
                    asistenciaRepository.saveAndFlush(
                            asistencia
                    );

            registrarAuditoriaSegura(
                    principal,
                    "ENTRADA REGISTRADA",
                    crearDetalleMarcacion(
                            asistenciaGuardada,
                            "Se registró la entrada"
                    )
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Entrada registrada correctamente a las "
                            + formatearHora(horaActual)
            );

            return "redirect:/marcacion";
        }

        /*
         * Si existe entrada, pero todavía no existe salida,
         * registra la hora de salida.
         */
        if (asistencia.getHoraSalida() == null) {

            if (!horaActual.isAfter(
                    asistencia.getHoraEntrada())) {

                registrarMarcacionRechazada(
                        principal,
                        "La salida del empleado "
                                + obtenerNombreCompleto(empleado)
                                + " debe ser posterior a su entrada de las "
                                + formatearHora(
                                asistencia.getHoraEntrada()
                        )
                );

                redirectAttributes.addFlashAttribute(
                        "mensajeError",
                        "La salida debe ser posterior a la entrada"
                );

                return "redirect:/marcacion";
            }

            asistencia.setHoraSalida(
                    horaActual
            );

            Asistencia asistenciaGuardada =
                    asistenciaRepository.saveAndFlush(
                            asistencia
                    );

            registrarAuditoriaSegura(
                    principal,
                    "SALIDA REGISTRADA",
                    crearDetalleMarcacion(
                            asistenciaGuardada,
                            "Se registró la salida"
                    )
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Salida registrada correctamente a las "
                            + formatearHora(horaActual)
            );

            return "redirect:/marcacion";
        }

        registrarMarcacionRechazada(
                principal,
                "El empleado "
                        + obtenerNombreCompleto(empleado)
                        + " ya registró su entrada y salida del "
                        + formatearFecha(fechaActual)
        );

        redirectAttributes.addFlashAttribute(
                "mensajeError",
                "El empleado ya registró su entrada y salida del día"
        );

        return "redirect:/marcacion";
    }

    private Asistencia registrarEntrada(
            Empleado empleado,
            Horario horario,
            LocalDate fecha,
            LocalTime hora) {

        Asistencia asistencia =
                new Asistencia();

        asistencia.setEmpleado(
                empleado
        );

        asistencia.setFecha(
                fecha
        );

        asistencia.setHoraEntrada(
                hora
        );

        asistencia.setEstado(
                calcularEstado(
                        horario,
                        hora
                )
        );

        asistencia.setObservacion(
                "Marcación automática por DNI"
        );

        /*
         * Ejecuta inmediatamente el INSERT para detectar
         * una posible marcación simultánea.
         */
        return asistenciaRepository.saveAndFlush(
                asistencia
        );
    }

    private EstadoAsistencia calcularEstado(
            Horario horario,
            LocalTime horaEntrada) {

        int tolerancia =
                horario.getToleranciaMinutos() != null
                        ? horario.getToleranciaMinutos()
                        : 0;

        LocalTime horaLimite =
                horario
                        .getHoraEntrada()
                        .plusMinutes(tolerancia);

        if (horaEntrada.isAfter(horaLimite)) {

            return EstadoAsistencia.TARDANZA;
        }

        return EstadoAsistencia.PRESENTE;
    }

    private void registrarMarcacionRechazada(
            Principal principal,
            String detalle) {

        registrarAuditoriaSegura(
                principal,
                "MARCACIÓN RECHAZADA",
                detalle
        );
    }

    private void registrarAuditoriaSegura(
            Principal principal,
            String accion,
            String detalle) {

        String usuario =
                obtenerUsuarioActual(principal);

        try {

            auditoriaService.registrar(
                    usuario,
                    accion,
                    detalle
            );

        } catch (RuntimeException excepcion) {

            LOGGER.error(
                    "No se pudo registrar la auditoría de marcación. "
                            + "Usuario: {}, acción: {}",
                    usuario,
                    accion,
                    excepcion
            );
        }
    }

    private String crearDetalleMarcacion(
            Asistencia asistencia,
            String accion) {

        StringBuilder detalle =
                new StringBuilder();

        detalle.append(
                accion
        );

        detalle.append(
                " para "
        );

        detalle.append(
                obtenerNombreCompleto(
                        asistencia.getEmpleado()
                )
        );

        if (asistencia.getEmpleado() != null
                && asistencia
                .getEmpleado()
                .getIdEmpleado() != null) {

            detalle.append(
                    " (ID "
            );

            detalle.append(
                    asistencia
                            .getEmpleado()
                            .getIdEmpleado()
            );

            detalle.append(
                    ")"
            );
        }

        if (asistencia.getFecha() != null) {

            detalle.append(
                    ", fecha: "
            );

            detalle.append(
                    formatearFecha(
                            asistencia.getFecha()
                    )
            );
        }

        if (asistencia.getHoraEntrada() != null) {

            detalle.append(
                    ", entrada: "
            );

            detalle.append(
                    formatearHora(
                            asistencia.getHoraEntrada()
                    )
            );
        }

        if (asistencia.getHoraSalida() != null) {

            detalle.append(
                    ", salida: "
            );

            detalle.append(
                    formatearHora(
                            asistencia.getHoraSalida()
                    )
            );
        }

        if (asistencia.getEstado() != null) {

            detalle.append(
                    ", estado: "
            );

            detalle.append(
                    asistencia
                            .getEstado()
                            .name()
            );
        }

        if (asistencia.getIdAsistencia() != null) {

            detalle.append(
                    ", asistencia ID: "
            );

            detalle.append(
                    asistencia.getIdAsistencia()
            );
        }

        return detalle.toString();
    }

    private String obtenerNombreCompleto(
            Empleado empleado) {

        if (empleado == null) {

            return "Empleado desconocido";
        }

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

    private String obtenerUsuarioActual(
            Principal principal) {

        if (principal == null
                || principal.getName() == null
                || principal.getName().isBlank()) {

            return "SISTEMA";
        }

        String usuario =
                principal.getName()
                        .replace("\r", "")
                        .replace("\n", "")
                        .trim();

        if (usuario.isBlank()) {

            return "SISTEMA";
        }

        if (usuario.length() > 50) {

            return usuario.substring(
                    0,
                    50
            );
        }

        return usuario;
    }

    private String enmascararDni(
            String dni) {

        if (dni == null
                || dni.isBlank()) {

            return "vacío";
        }

        if (dni.length() <= 4) {

            return "****";
        }

        return "****"
                + dni.substring(
                dni.length() - 4
        );
    }

    private String formatearFecha(
            LocalDate fecha) {

        if (fecha == null) {

            return "";
        }

        return fecha.format(
                DateTimeFormatter.ofPattern(
                        "dd/MM/yyyy"
                )
        );
    }

    private String formatearHora(
            LocalTime hora) {

        if (hora == null) {

            return "";
        }

        return hora.format(
                DateTimeFormatter.ofPattern(
                        "HH:mm"
                )
        );
    }

    private LocalTime obtenerHoraActual() {

        return LocalTime.now()
                .withSecond(0)
                .withNano(0);
    }
}