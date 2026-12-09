package com.asistencia.sistema.controller;

import com.asistencia.sistema.service.MarcacionService;
import java.security.Principal;
import java.time.Clock;
import java.time.ZonedDateTime;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class MarcacionController {
    private final Clock reloj;
    private final MarcacionService marcaciones;

    public MarcacionController(Clock reloj, MarcacionService marcaciones) {
        this.reloj = reloj;
        this.marcaciones = marcaciones;
    }

    @GetMapping("/marcacion")
    public String mostrarMarcacion(Model model) {
        var instante = ZonedDateTime.now(reloj);
        model.addAttribute("fechaActual", instante.toLocalDate());
        model.addAttribute("horaActual", instante.toLocalTime().withNano(0));
        model.addAttribute("instanteServidor", instante.toInstant().toEpochMilli());
        model.addAttribute("zonaHoraria", reloj.getZone().getId());
        return "marcacion/formulario";
    }

    @PostMapping("/marcacion")
    public String registrarMarcacion(
            @RequestParam(required = false) String dni,
            @RequestParam(required = false) String tipo,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        var resultado = marcaciones.registrar(dni, tipo, principal == null ? null : principal.getName());
        redirectAttributes.addFlashAttribute(resultado.exitosa() ? "mensajeExito" : "mensajeError", resultado.mensaje());
        return "redirect:/marcacion";
    }
}
