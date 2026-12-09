package com.asistencia.sistema.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LoginController {

    @GetMapping("/")
    public String entradaTrabajadores() {
        return "redirect:/marcacion";
    }

    @GetMapping("/login")
    public String mostrarLogin() {
        return "login";
    }
}
