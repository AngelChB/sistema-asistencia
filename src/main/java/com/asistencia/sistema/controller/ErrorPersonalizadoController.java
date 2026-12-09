package com.asistencia.sistema.controller;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
public class ErrorPersonalizadoController
        implements ErrorController {

    @RequestMapping("/error")
    public String manejarError(
            HttpServletRequest request,
            Model model) {

        Object atributoEstado =
                request.getAttribute(
                        RequestDispatcher.ERROR_STATUS_CODE
                );

        int codigoEstado = 500;

        if (atributoEstado != null) {

            try {

                codigoEstado =
                        Integer.parseInt(
                                atributoEstado.toString()
                        );

            } catch (NumberFormatException excepcion) {

                codigoEstado = 500;
            }
        }

        model.addAttribute(
                "status",
                codigoEstado
        );

        return switch (codigoEstado) {

            case 403 -> "error/403";

            case 404 -> "error/404";

            case 500 -> "error/500";

            default -> "error/error";
        };
    }
}