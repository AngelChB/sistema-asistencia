package com.asistencia.sistema.controller;

import java.nio.charset.StandardCharsets;
import org.springframework.transaction.annotation.Transactional;
import com.asistencia.sistema.model.Usuario;
import com.asistencia.sistema.repository.UsuarioRepository;
import com.asistencia.sistema.service.AuditoriaService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
public class CuentaController {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditoriaService auditoriaService;

    public CuentaController(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            AuditoriaService auditoriaService) {

        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditoriaService = auditoriaService;
    }

    @GetMapping("/cuenta/cambiar-contrasena")
    public String mostrarFormulario() {

        return "cuenta/cambiar-contrasena";
    }

    @PostMapping("/cuenta/cambiar-contrasena")
    @Transactional
    public String cambiarContrasena(
            @RequestParam(required = false)
            String contrasenaActual,

            @RequestParam(required = false)
            String nuevaContrasena,

            @RequestParam(required = false)
            String confirmarContrasena,

            Principal principal,
            RedirectAttributes redirectAttributes) {

        if (principal == null) {

            return "redirect:/login";
        }

        Usuario usuario = usuarioRepository
                .findByNombreUsuarioIgnoreCaseAndActivoTrue(
                        principal.getName()
                )
                .orElse(null);

        if (usuario == null) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "No se encontró el usuario de la sesión actual"
            );

            return "redirect:/cuenta/cambiar-contrasena";
        }

        if (contrasenaActual == null
                || contrasenaActual.isBlank()) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "Debes ingresar tu contraseña actual"
            );

            return "redirect:/cuenta/cambiar-contrasena";
        }

        if (nuevaContrasena == null
                || nuevaContrasena.isBlank()) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "Debes ingresar una nueva contraseña"
            );

            return "redirect:/cuenta/cambiar-contrasena";
        }

        if (nuevaContrasena.length() < 8) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "La nueva contraseña debe tener como mínimo 8 caracteres"
            );

            return "redirect:/cuenta/cambiar-contrasena";
        }

        if (nuevaContrasena.getBytes(StandardCharsets.UTF_8).length > 72) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "La nueva contraseña no puede superar 72 bytes UTF-8 (las tildes pueden ocupar varios bytes)"
            );

            return "redirect:/cuenta/cambiar-contrasena";
        }

        if (!nuevaContrasena.equals(confirmarContrasena)) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "La nueva contraseña y su confirmación no coinciden"
            );

            return "redirect:/cuenta/cambiar-contrasena";
        }

        if (!passwordEncoder.matches(
                contrasenaActual,
                usuario.getContrasena())) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "La contraseña actual es incorrecta"
            );

            return "redirect:/cuenta/cambiar-contrasena";
        }

        if (passwordEncoder.matches(
                nuevaContrasena,
                usuario.getContrasena())) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "La nueva contraseña debe ser diferente de la actual"
            );

            return "redirect:/cuenta/cambiar-contrasena";
        }

        usuario.setContrasena(
                passwordEncoder.encode(nuevaContrasena)
        );

        usuarioRepository.save(usuario);

        auditoriaService.registrar(
                principal.getName(),
                "CONTRASEÑA CAMBIADA",
                "El administrador "
                        + usuario.getNombreUsuario()
                        + " cambió la contraseña de su propia cuenta"
        );

        redirectAttributes.addFlashAttribute(
                "mensajeExito",
                "La contraseña fue actualizada correctamente"
        );

        return "redirect:/cuenta/cambiar-contrasena";
    }
}