package com.asistencia.sistema.controller;

import com.asistencia.sistema.model.Area;
import com.asistencia.sistema.repository.AreaRepository;
import com.asistencia.sistema.repository.EmpleadoRepository;
import com.asistencia.sistema.service.AuditoriaService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
public class AreaController {

    private final AreaRepository areaRepository;
    private final EmpleadoRepository empleadoRepository;
    private final AuditoriaService auditoriaService;

    public AreaController(
            AreaRepository areaRepository,
            EmpleadoRepository empleadoRepository,
            AuditoriaService auditoriaService) {

        this.areaRepository = areaRepository;
        this.empleadoRepository = empleadoRepository;
        this.auditoriaService = auditoriaService;
    }

    @GetMapping("/areas")
    public String listarAreas(
            Model model) {

        model.addAttribute(
                "areas",
                areaRepository
                        .findAllByOrderByNombreAsc()
        );

        return "areas/lista";
    }

    @GetMapping("/areas/nueva")
    public String mostrarFormulario(
            Model model) {

        model.addAttribute(
                "area",
                new Area()
        );

        return "areas/formulario";
    }

    @GetMapping("/areas/editar/{id}")
    public String mostrarFormularioEditar(
            @PathVariable Long id,
            Model model) {

        Area area =
                areaRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "No existe un área con el ID: "
                                                + id
                                )
                        );

        model.addAttribute(
                "area",
                area
        );

        return "areas/formulario";
    }

    @PostMapping("/areas/guardar")
    public String guardarArea(
            @Valid
            @ModelAttribute("area")
            Area area,

            BindingResult resultado,

            Principal principal,

            RedirectAttributes redirectAttributes) {

        boolean esNueva =
                area.getIdArea() == null;

        Area areaAnterior = null;

        if (!esNueva) {

            areaAnterior =
                    areaRepository
                            .findById(
                                    area.getIdArea()
                            )
                            .orElseThrow(() ->
                                    new IllegalArgumentException(
                                            "No existe un área con el ID: "
                                                    + area.getIdArea()
                                    )
                            );
        }

        normalizarDatosArea(
                area
        );

        validarNombreDuplicado(
                area,
                esNueva,
                resultado
        );

        if (resultado.hasErrors()) {

            return "areas/formulario";
        }

        if (esNueva) {

            area.setActivo(
                    true
            );

        } else {

            area.setActivo(
                    areaAnterior.getActivo()
            );
        }

        Area areaGuardada;

        try {

            /*
             * saveAndFlush permite detectar inmediatamente
             * una posible violación de la restricción única.
             */
            areaGuardada =
                    areaRepository.saveAndFlush(
                            area
                    );

        } catch (DataIntegrityViolationException excepcion) {

            resultado.rejectValue(
                    "nombre",
                    "area.nombre.duplicado",
                    "Ya existe un área registrada con este nombre"
            );

            return "areas/formulario";
        }

        if (esNueva) {

            auditoriaService.registrar(
                    obtenerUsuarioActual(principal),
                    "ÁREA CREADA",
                    "Se registró el área "
                            + obtenerNombreArea(areaGuardada)
                            + " con ID "
                            + areaGuardada.getIdArea()
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "El área fue registrada correctamente."
            );

        } else {

            auditoriaService.registrar(
                    obtenerUsuarioActual(principal),
                    "ÁREA ACTUALIZADA",
                    "Se actualizaron los datos del área "
                            + obtenerNombreArea(areaGuardada)
                            + " con ID "
                            + areaGuardada.getIdArea()
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "El área fue actualizada correctamente."
            );
        }

        return "redirect:/areas";
    }

    @PostMapping("/areas/cambiar-estado/{id}")
    public String cambiarEstado(
            @PathVariable Long id,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        Area area =
                areaRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "No existe un área con el ID: "
                                                + id
                                )
                        );

        boolean estabaActiva =
                Boolean.TRUE.equals(
                        area.getActivo()
                );

        /*
         * No permite desactivar el área mientras tenga
         * empleados activos asignados.
         */
        if (estabaActiva
                && empleadoRepository
                .existsByArea_IdAreaAndActivoTrue(id)) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "No se puede desactivar el área porque tiene empleados activos asignados."
            );

            return "redirect:/areas";
        }

        area.setActivo(
                !estabaActiva
        );

        Area areaGuardada =
                areaRepository.saveAndFlush(
                        area
                );

        if (estabaActiva) {

            auditoriaService.registrar(
                    obtenerUsuarioActual(principal),
                    "ÁREA DESACTIVADA",
                    "Se desactivó el área "
                            + obtenerNombreArea(areaGuardada)
                            + " con ID "
                            + areaGuardada.getIdArea()
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "El área fue desactivada correctamente."
            );

        } else {

            auditoriaService.registrar(
                    obtenerUsuarioActual(principal),
                    "ÁREA ACTIVADA",
                    "Se activó el área "
                            + obtenerNombreArea(areaGuardada)
                            + " con ID "
                            + areaGuardada.getIdArea()
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "El área fue activada correctamente."
            );
        }

        return "redirect:/areas";
    }

    private void validarNombreDuplicado(
            Area area,
            boolean esNueva,
            BindingResult resultado) {

        if (resultado.hasFieldErrors("nombre")) {
            return;
        }

        if (area.getNombre() == null
                || area.getNombre().isBlank()) {

            resultado.rejectValue(
                    "nombre",
                    "area.nombre.obligatorio",
                    "El nombre del área es obligatorio"
            );

            return;
        }

        boolean nombreDuplicado;

        if (esNueva) {

            nombreDuplicado =
                    areaRepository
                            .existsByNombreIgnoreCase(
                                    area.getNombre()
                            );

        } else {

            nombreDuplicado =
                    areaRepository
                            .existsByNombreIgnoreCaseAndIdAreaNot(
                                    area.getNombre(),
                                    area.getIdArea()
                            );
        }

        if (nombreDuplicado) {

            resultado.rejectValue(
                    "nombre",
                    "area.nombre.duplicado",
                    "Ya existe un área registrada con este nombre"
            );
        }
    }

    private void normalizarDatosArea(
            Area area) {

        area.setNombre(
                normalizarTexto(
                        area.getNombre()
                )
        );

        area.setDescripcion(
                normalizarTexto(
                        area.getDescripcion()
                )
        );
    }

    private String normalizarTexto(
            String valor) {

        if (valor == null) {
            return null;
        }

        String valorLimpio =
                valor.strip();

        return valorLimpio.isBlank()
                ? null
                : valorLimpio;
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

    private String obtenerNombreArea(
            Area area) {

        if (area.getNombre() == null
                || area.getNombre().isBlank()) {

            return "Sin nombre";
        }

        return area.getNombre().strip();
    }
}