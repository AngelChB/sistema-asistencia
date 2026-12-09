package com.asistencia.sistema.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@ControllerAdvice(annotations = Controller.class)
public class ConflictoDatosController {
    @ExceptionHandler({DataIntegrityViolationException.class, ObjectOptimisticLockingFailureException.class})
    public String conflicto(RuntimeException error, HttpServletRequest request, RedirectAttributes redirect) {
        String ruta = request.getRequestURI().substring(request.getContextPath().length());
        String[] partes = ruta.split("/");
        String modulo = partes.length > 1 ? partes[1] : "";
        String destino = switch (modulo) {
            case "areas" -> "/areas";
            case "horarios" -> "/horarios";
            case "empleados" -> "/empleados";
            case "usuarios" -> "/usuarios";
            case "cuenta" -> "/cuenta/cambiar-contrasena";
            case "marcacion" -> "/marcacion";
            default -> "/asistencias";
        };
        redirect.addFlashAttribute("mensajeError", "No se guardó la operación. Los datos ya existen o "
                + "fueron modificados por otra solicitud. Actualiza la pantalla y comprueba el registro.");
        return "redirect:" + destino;
    }
}

