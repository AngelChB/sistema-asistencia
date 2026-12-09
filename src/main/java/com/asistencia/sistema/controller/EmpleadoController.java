package com.asistencia.sistema.controller;

import org.springframework.orm.ObjectOptimisticLockingFailureException;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;
import com.asistencia.sistema.model.Area;
import com.asistencia.sistema.model.Empleado;
import com.asistencia.sistema.model.Horario;
import com.asistencia.sistema.repository.AreaRepository;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.Locale;

@Controller
public class EmpleadoController {

    private final EmpleadoRepository empleadoRepository;
    private final AreaRepository areaRepository;
    private final HorarioRepository horarioRepository;
    private final AuditoriaService auditoriaService;

    public EmpleadoController(
            EmpleadoRepository empleadoRepository,
            AreaRepository areaRepository,
            HorarioRepository horarioRepository,
            AuditoriaService auditoriaService) {

        this.empleadoRepository = empleadoRepository;
        this.areaRepository = areaRepository;
        this.horarioRepository = horarioRepository;
        this.auditoriaService = auditoriaService;
    }

    @GetMapping("/empleados")
    public String listarEmpleados(Model model) {

        model.addAttribute(
                "empleados",
                empleadoRepository
                        .findAllByOrderByApellidosAscNombresAsc()
        );

        return "empleados/lista";
    }

    @GetMapping("/empleados/nuevo")
    public String mostrarFormulario(Model model) {

        model.addAttribute(
                "empleado",
                new Empleado()
        );

        cargarDatosFormulario(model);

        return "empleados/formulario";
    }

    @GetMapping("/empleados/editar/{id}")
    public String mostrarFormularioEditar(
            @PathVariable Long id,
            Model model) {

        Empleado empleado =
                empleadoRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "No existe un empleado con el ID: "
                                                + id
                                )
                        );

        model.addAttribute(
                "empleado",
                empleado
        );

        model.addAttribute(
                "idAreaSeleccionada",
                empleado.getArea() == null
                        ? null
                        : empleado.getArea().getIdArea()
        );

        model.addAttribute(
                "idHorarioSeleccionado",
                empleado.getHorario() == null
                        ? null
                        : empleado.getHorario().getIdHorario()
        );

        cargarDatosFormulario(model);

        return "empleados/formulario";
    }

    @PostMapping("/empleados/guardar")
    @Transactional
    public String guardarEmpleado(
            @Valid
            @ModelAttribute("empleado")
            Empleado empleado,

            BindingResult resultado,

            @RequestParam(required = false)
            Long idArea,

            @RequestParam(required = false)
            Long idHorario,

            Principal principal,

            RedirectAttributes redirectAttributes,

            Model model) {

        boolean esNuevo =
                empleado.getIdEmpleado() == null;

        Empleado empleadoAnterior = null;

        if (!esNuevo) {

            empleadoAnterior =
                    empleadoRepository
                            .findById(
                                    empleado.getIdEmpleado()
                            )
                            .orElseThrow(() ->
                                    new IllegalArgumentException(
                                            "No existe un empleado con el ID: "
                                                    + empleado.getIdEmpleado()
                                    )
                            );
        }

        if (empleadoAnterior != null) {
            if (empleado.getVersion() == null || !Objects.equals(empleado.getVersion(), empleadoAnterior.getVersion())) {
                throw new ObjectOptimisticLockingFailureException(Empleado.class, empleado.getIdEmpleado());
            }
            empleado.setVersion(empleadoAnterior.getVersion());
        }

        normalizarDatosEmpleado(
                empleado
        );

        Area area =
                validarArea(
                        idArea,
                        resultado
                );

        Horario horario =
                validarHorario(
                        idHorario,
                        resultado
                );

        empleado.setArea(
                area
        );

        empleado.setHorario(
                horario
        );

        validarDniDuplicado(
                empleado,
                esNuevo,
                resultado
        );

        validarCorreoDuplicado(
                empleado,
                esNuevo,
                resultado
        );

        if (resultado.hasErrors()) {

            cargarDatosFormulario(model);

            model.addAttribute(
                    "idAreaSeleccionada",
                    idArea
            );

            model.addAttribute(
                    "idHorarioSeleccionado",
                    idHorario
            );

            return "empleados/formulario";
        }

        if (esNuevo) {

            empleado.setActivo(
                    true
            );

        } else {

            empleado.setActivo(
                    empleadoAnterior.getActivo()
            );
        }

        Empleado empleadoGuardado =
                empleadoRepository.save(
                        empleado
                );

        registrarAuditoriaGuardado(
                empleadoGuardado,
                esNuevo,
                principal
        );

        if (esNuevo) {

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "El empleado fue registrado correctamente."
            );

        } else {

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "El empleado fue actualizado correctamente."
            );
        }

        return "redirect:/empleados";
    }

    @PostMapping("/empleados/cambiar-estado/{id}")
    @Transactional
    public String cambiarEstado(
            @PathVariable Long id,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        Empleado empleado =
                empleadoRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "No existe un empleado con el ID: "
                                                + id
                                )
                        );

        boolean estabaActivo =
                Boolean.TRUE.equals(
                        empleado.getActivo()
                );

        /*
         * Para activar nuevamente al empleado,
         * su área y horario deben continuar activos.
         */
        if (!estabaActivo) {

            if (empleado.getArea() == null
                    || !Boolean.TRUE.equals(
                    empleado.getArea().getActivo())) {

                redirectAttributes.addFlashAttribute(
                        "mensajeError",
                        "No se puede activar al empleado porque su área está inactiva."
                );

                return "redirect:/empleados";
            }

            if (empleado.getHorario() == null
                    || !Boolean.TRUE.equals(
                    empleado.getHorario().getActivo())) {

                redirectAttributes.addFlashAttribute(
                        "mensajeError",
                        "No se puede activar al empleado porque su horario está inactivo."
                );

                return "redirect:/empleados";
            }
        }

        empleado.setActivo(
                !estabaActivo
        );

        empleadoRepository.save(
                empleado
        );

        if (estabaActivo) {

            auditoriaService.registrar(
                    obtenerUsuarioActual(principal),
                    "EMPLEADO DESACTIVADO",
                    "Se desactivó al empleado "
                            + obtenerNombreCompleto(empleado)
                            + " con ID "
                            + empleado.getIdEmpleado()
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "El empleado fue desactivado correctamente."
            );

        } else {

            auditoriaService.registrar(
                    obtenerUsuarioActual(principal),
                    "EMPLEADO ACTIVADO",
                    "Se activó al empleado "
                            + obtenerNombreCompleto(empleado)
                            + " con ID "
                            + empleado.getIdEmpleado()
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "El empleado fue activado correctamente."
            );
        }

        return "redirect:/empleados";
    }

    private Area validarArea(
            Long idArea,
            BindingResult resultado) {

        if (idArea == null) {

            resultado.rejectValue(
                    "area",
                    "area.obligatoria",
                    "Debe seleccionar un área"
            );

            return null;
        }

        Area area =
                areaRepository
                        .findById(idArea)
                        .orElse(null);

        if (area == null) {

            resultado.rejectValue(
                    "area",
                    "area.invalida",
                    "El área seleccionada no existe"
            );

            return null;
        }

        if (!Boolean.TRUE.equals(
                area.getActivo())) {

            resultado.rejectValue(
                    "area",
                    "area.inactiva",
                    "El área seleccionada está inactiva"
            );

            return null;
        }

        return area;
    }

    private Horario validarHorario(
            Long idHorario,
            BindingResult resultado) {

        if (idHorario == null) {

            resultado.rejectValue(
                    "horario",
                    "horario.obligatorio",
                    "Debe seleccionar un horario"
            );

            return null;
        }

        Horario horario =
                horarioRepository
                        .findById(idHorario)
                        .orElse(null);

        if (horario == null) {

            resultado.rejectValue(
                    "horario",
                    "horario.invalido",
                    "El horario seleccionado no existe"
            );

            return null;
        }

        if (!Boolean.TRUE.equals(
                horario.getActivo())) {

            resultado.rejectValue(
                    "horario",
                    "horario.inactivo",
                    "El horario seleccionado está inactivo"
            );

            return null;
        }

        return horario;
    }

    private void validarDniDuplicado(
            Empleado empleado,
            boolean esNuevo,
            BindingResult resultado) {

        if (resultado.hasFieldErrors("dni")
                || empleado.getDni() == null) {

            return;
        }

        boolean dniDuplicado;

        if (esNuevo) {

            dniDuplicado =
                    empleadoRepository.existsByDni(
                            empleado.getDni()
                    );

        } else {

            dniDuplicado =
                    empleadoRepository
                            .existsByDniAndIdEmpleadoNot(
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

    private void validarCorreoDuplicado(
            Empleado empleado,
            boolean esNuevo,
            BindingResult resultado) {

        if (resultado.hasFieldErrors("correo")
                || empleado.getCorreo() == null) {

            return;
        }

        boolean correoDuplicado;

        if (esNuevo) {

            correoDuplicado =
                    empleadoRepository
                            .existsByCorreoIgnoreCase(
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

    private void normalizarDatosEmpleado(
            Empleado empleado) {

        empleado.setDni(
                normalizarTexto(
                        empleado.getDni()
                )
        );

        empleado.setNombres(
                normalizarTexto(
                        empleado.getNombres()
                )
        );

        empleado.setApellidos(
                normalizarTexto(
                        empleado.getApellidos()
                )
        );

        String correo =
                normalizarTexto(
                        empleado.getCorreo()
                );

        if (correo != null) {

            correo =
                    correo.toLowerCase(
                            Locale.ROOT
                    );
        }

        empleado.setCorreo(
                correo
        );

        empleado.setTelefono(
                normalizarTexto(
                        empleado.getTelefono()
                )
        );
    }

    private String normalizarTexto(
            String valor) {

        if (valor == null) {
            return null;
        }

        String valorLimpio =
                valor.trim();

        return valorLimpio.isBlank()
                ? null
                : valorLimpio;
    }

    private void registrarAuditoriaGuardado(
            Empleado empleado,
            boolean esNuevo,
            Principal principal) {

        if (esNuevo) {

            auditoriaService.registrar(
                    obtenerUsuarioActual(principal),
                    "EMPLEADO CREADO",
                    "Se registró al empleado "
                            + obtenerNombreCompleto(empleado)
                            + " con ID "
                            + empleado.getIdEmpleado()
            );

        } else {

            auditoriaService.registrar(
                    obtenerUsuarioActual(principal),
                    "EMPLEADO ACTUALIZADO",
                    "Se actualizaron los datos del empleado "
                            + obtenerNombreCompleto(empleado)
                            + " con ID "
                            + empleado.getIdEmpleado()
            );
        }
    }

    private void cargarDatosFormulario(
            Model model) {

        model.addAttribute(
                "areas",
                areaRepository
                        .findByActivoTrueOrderByNombreAsc()
        );

        model.addAttribute(
                "horarios",
                horarioRepository
                        .findByActivoTrueOrderByNombreAsc()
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

    private String obtenerNombreCompleto(
            Empleado empleado) {

        String nombres =
                empleado.getNombres() == null
                        ? ""
                        : empleado.getNombres().trim();

        String apellidos =
                empleado.getApellidos() == null
                        ? ""
                        : empleado.getApellidos().trim();

        String nombreCompleto =
                (nombres + " " + apellidos)
                        .trim();

        return nombreCompleto.isBlank()
                ? "Empleado"
                : nombreCompleto;
    }
}