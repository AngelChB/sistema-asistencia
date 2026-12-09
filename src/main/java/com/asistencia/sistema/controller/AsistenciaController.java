package com.asistencia.sistema.controller;

import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import com.asistencia.sistema.service.ReglasAsistencia;
import java.util.Objects;
import java.time.Clock;
import org.springframework.transaction.annotation.Transactional;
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
import java.util.EnumMap;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

@Controller
public class AsistenciaController {

    private final Clock reloj;

    private final AsistenciaRepository asistenciaRepository;
    private final EmpleadoRepository empleadoRepository;
    private final AuditoriaService auditoriaService;

    public AsistenciaController(
            Clock reloj,
            AsistenciaRepository asistenciaRepository,
            EmpleadoRepository empleadoRepository,
            AuditoriaService auditoriaService) {
        this.reloj = reloj;


        this.asistenciaRepository = asistenciaRepository;
        this.empleadoRepository = empleadoRepository;
        this.auditoriaService = auditoriaService;
    }

    @InitBinder("asistencia")
    public void camposEditables(WebDataBinder binder) {
        binder.setAllowedFields("idAsistencia", "version", "fecha", "horaEntrada", "horaSalida", "estado", "observacion");
    }

    @GetMapping("/asistencias")
    @Transactional(readOnly = true)
    public String listarAsistencias(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) Long idEmpleado,
            @RequestParam(defaultValue = "0") int pagina,
            Model model) {
        var orden = Sort.by(Sort.Direction.DESC, "fecha", "idAsistencia");
        var resultado = asistenciaRepository.buscarHistorial(fecha, idEmpleado,
                PageRequest.of(Math.max(0, pagina), 20, orden));
        if (resultado.getTotalPages() > 0 && resultado.getNumber() >= resultado.getTotalPages()) {
            resultado = asistenciaRepository.buscarHistorial(fecha, idEmpleado,
                    PageRequest.of(resultado.getTotalPages() - 1, 20, orden));
        }
        var totales = new EnumMap<EstadoAsistencia, Long>(EstadoAsistencia.class);
        for (var conteo : asistenciaRepository.resumirHistorial(fecha, idEmpleado)) {
            totales.put(conteo.getEstado(), conteo.getCantidad());
        }
        model.addAttribute("asistencias", resultado.getContent());
        model.addAttribute("fechaFiltro", fecha);
        model.addAttribute("idEmpleadoFiltro", idEmpleado);
        model.addAttribute("empleadosFiltro", empleadoRepository.findAllByOrderByApellidosAscNombresAsc());
        model.addAttribute("totalAsistencias", resultado.getTotalElements());
        model.addAttribute("totalPresentes", totales.getOrDefault(EstadoAsistencia.PRESENTE, 0L));
        model.addAttribute("totalTardanzas", totales.getOrDefault(EstadoAsistencia.TARDANZA, 0L));
        model.addAttribute("totalFaltas", totales.getOrDefault(EstadoAsistencia.FALTA, 0L));
        model.addAttribute("totalJustificados", totales.getOrDefault(EstadoAsistencia.JUSTIFICADO, 0L));
        model.addAttribute("paginaActual", resultado.getNumber());
        model.addAttribute("totalPaginas", Math.max(1, resultado.getTotalPages()));
        model.addAttribute("hayAnterior", resultado.hasPrevious());
        model.addAttribute("haySiguiente", resultado.hasNext());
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
                LocalDate.now(reloj)
        );

        boolean vieneDelPanel =
                "panel".equalsIgnoreCase(origen);

        if (vieneDelPanel) {

            asistencia.setHoraEntrada(
                    LocalTime.now(reloj)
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
    @Transactional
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

        Asistencia anterior = null;
        if (!esNueva) {
            anterior = asistenciaRepository.findById(asistencia.getIdAsistencia())
                    .orElseThrow(() -> new IllegalArgumentException("La asistencia no existe"));
            if (asistencia.getVersion() == null || !Objects.equals(asistencia.getVersion(), anterior.getVersion())) {
                throw new ObjectOptimisticLockingFailureException(Asistencia.class, asistencia.getIdAsistencia());
            }
            asistencia.setVersion(anterior.getVersion());
        }
        boolean conservaAsignacion = anterior != null
                && Objects.equals(anterior.getEmpleado().getIdEmpleado(), idEmpleado)
                && Objects.equals(anterior.getFecha(), asistencia.getFecha());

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

            } else if (!conservaAsignacion && !Boolean.TRUE.equals(
                    empleado.getActivo())) {

                resultado.rejectValue(
                        "empleado",
                        "empleado.inactivo",
                        "El empleado seleccionado está inactivo"
                );

            } else if (!conservaAsignacion && empleado.getHorario() == null) {

                resultado.rejectValue(
                        "empleado",
                        "empleado.sinHorario",
                        "El empleado no tiene un horario laboral asignado"
                );

            } else if (!conservaAsignacion && !Boolean.TRUE.equals(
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
            if (empleado.getFechaIngreso() != null && asistencia.getFecha().isBefore(empleado.getFechaIngreso())) {
                resultado.rejectValue("fecha", "fecha.anteriorIngreso", "La asistencia no puede ser anterior al ingreso del empleado");
            }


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

        if (conservaAsignacion) {
            asistencia.conservarAsignacion(anterior);
        } else if (empleado != null) {
            asistencia.capturarAsignacion(empleado);
        }
        boolean estadoSinCambios = conservaAsignacion
                && Objects.equals(asistencia.getHoraEntrada(), anterior.getHoraEntrada())
                && asistencia.getEstado() == anterior.getEstado();
        if (!estadoSinCambios && asistencia.getHoraEntrada() != null
                && (asistencia.getEstado() == EstadoAsistencia.PRESENTE || asistencia.getEstado() == EstadoAsistencia.TARDANZA)) {
            if (asistencia.getEntradaProgramada() == null) {
                resultado.rejectValue("horaEntrada", "horario.sinEntrada", "Falta la hora de entrada del horario registrado");
            } else {
                asistencia.setEstado(ReglasAsistencia.calcularEstado(asistencia.getHoraEntrada(),
                        asistencia.getEntradaProgramada(), asistencia.getToleranciaProgramada()));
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

            return "redirect:/panel";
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
    @Transactional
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

        var disponibles = new java.util.ArrayList<>(empleadoRepository.findByActivoTrueOrderByApellidosAscNombresAsc());
        Asistencia formulario = (Asistencia) model.getAttribute("asistencia");
        if (formulario != null && formulario.getIdAsistencia() != null) {
            asistenciaRepository.findById(formulario.getIdAsistencia()).ifPresent(registro -> {
                Empleado historico = registro.getEmpleado();
                if (disponibles.stream().noneMatch(e -> e.getIdEmpleado().equals(historico.getIdEmpleado()))) {
                    disponibles.add(historico);
                }
            });
        }
        model.addAttribute("empleados", disponibles);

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
                "HH:mm:ss"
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
