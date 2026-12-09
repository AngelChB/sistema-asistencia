package com.asistencia.sistema.controller;

import java.nio.charset.StandardCharsets;
import org.springframework.transaction.annotation.Transactional;
import com.asistencia.sistema.model.Usuario;
import com.asistencia.sistema.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.security.Principal;
import com.asistencia.sistema.service.AuditoriaService;

@Controller
public class UsuarioController {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditoriaService auditoriaService;

    public UsuarioController(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            AuditoriaService auditoriaService) {

        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditoriaService = auditoriaService;
    }

    @GetMapping("/usuarios")
    public String listarUsuarios(
            Model model,
            Principal principal) {

        Usuario usuarioConectado = null;

        if (principal != null) {

            usuarioConectado = usuarioRepository
                    .findByNombreUsuarioIgnoreCaseAndActivoTrue(
                            principal.getName().trim()
                    )
                    .orElse(null);
        }

        model.addAttribute(
                "usuarios",
                usuarioRepository.findAllByOrderByNombreUsuarioAsc()
        );

        model.addAttribute(
                "totalUsuarios",
                usuarioRepository.count()
        );

        model.addAttribute(
                "usuariosActivos",
                usuarioRepository.countByActivoTrue()
        );

        model.addAttribute(
                "idUsuarioActual",
                usuarioConectado != null
                        ? usuarioConectado.getIdUsuario()
                        : null
        );

        return "usuarios/lista";
    }

    @GetMapping("/usuarios/nuevo")
    public String mostrarFormulario() {

        return "usuarios/formulario";
    }

    @PostMapping("/usuarios/guardar")
    @Transactional
    public String guardarUsuario(
            @RequestParam(required = false)
            String nombreUsuario,

            @RequestParam(required = false)
            String contrasena,

            @RequestParam(required = false)
            String confirmarContrasena,

            Principal principal,
            RedirectAttributes redirectAttributes) {

        String nombreLimpio = nombreUsuario == null
                ? ""
                : nombreUsuario.trim();

        if (nombreLimpio.isBlank()) {

            return regresarConError(
                    "El nombre de usuario es obligatorio",
                    nombreLimpio,
                    redirectAttributes
            );
        }

        if (nombreLimpio.length() < 4) {

            return regresarConError(
                    "El nombre de usuario debe tener como mínimo 4 caracteres",
                    nombreLimpio,
                    redirectAttributes
            );
        }

        if (nombreLimpio.length() > 50) {

            return regresarConError(
                    "El nombre de usuario no puede superar 50 caracteres",
                    nombreLimpio,
                    redirectAttributes
            );
        }

        if (!nombreLimpio.matches("[A-Za-z0-9._-]+")) {

            return regresarConError(
                    "El usuario solo puede contener letras, números, punto, guion y guion bajo",
                    nombreLimpio,
                    redirectAttributes
            );
        }

        if (usuarioRepository.existsByNombreUsuarioIgnoreCase(
                nombreLimpio)) {

            return regresarConError(
                    "Ya existe un usuario con ese nombre",
                    nombreLimpio,
                    redirectAttributes
            );
        }

        if (contrasena == null || contrasena.isBlank()) {

            return regresarConError(
                    "La contraseña es obligatoria",
                    nombreLimpio,
                    redirectAttributes
            );
        }

        if (contrasena.length() < 8) {

            return regresarConError(
                    "La contraseña debe tener como mínimo 8 caracteres",
                    nombreLimpio,
                    redirectAttributes
            );
        }

        if (contrasena.getBytes(StandardCharsets.UTF_8).length > 72) {

            return regresarConError(
                    "La contraseña no puede superar 72 bytes UTF-8 (las tildes pueden ocupar varios bytes)",
                    nombreLimpio,
                    redirectAttributes
            );
        }

        if (!contrasena.equals(confirmarContrasena)) {

            return regresarConError(
                    "La contraseña y su confirmación no coinciden",
                    nombreLimpio,
                    redirectAttributes
            );
        }

        Usuario usuario = new Usuario();

        usuario.setNombreUsuario(nombreLimpio);

        usuario.setContrasena(
                passwordEncoder.encode(contrasena)
        );

        usuario.setRol("ADMIN");
        usuario.setActivo(true);

        usuarioRepository.save(usuario);

        String administradorActual =
                principal != null
                        ? principal.getName()
                        : "SISTEMA";

        auditoriaService.registrar(
                administradorActual,
                "USUARIO CREADO",
                "Se registró al administrador "
                        + usuario.getNombreUsuario()
        );

        redirectAttributes.addFlashAttribute(
                "mensajeExito",
                "El administrador fue registrado correctamente"
        );

        return "redirect:/usuarios";
    }

    @PostMapping("/usuarios/cambiar-estado/{id}")
    @Transactional
    public String cambiarEstado(
            @PathVariable Long id,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        var usuariosBloqueados = usuarioRepository.bloquearUsuarios();
        Usuario usuario = usuariosBloqueados.stream()
                .filter(cuenta -> cuenta.getIdUsuario().equals(id)).findFirst().orElse(null);

        if (usuario == null) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "El usuario seleccionado no existe"
            );

            return "redirect:/usuarios";
        }

        boolean estaActivo = Boolean.TRUE.equals(
                usuario.getActivo()
        );

        boolean esUsuarioActual =
                principal != null
                        && usuario.getNombreUsuario()
                        .equalsIgnoreCase(principal.getName());

        if (estaActivo && esUsuarioActual) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "No puedes desactivar tu propia cuenta"
            );

            return "redirect:/usuarios";
        }

        if (estaActivo
                && usuariosBloqueados.stream().filter(cuenta -> Boolean.TRUE.equals(cuenta.getActivo()) && cuenta.isAdministrador()).count() <= 1) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "No se puede desactivar al último administrador activo"
            );

            return "redirect:/usuarios";
        }

        usuario.setActivo(!estaActivo);

        usuarioRepository.save(usuario);

        String administradorActual =
                principal != null
                        ? principal.getName()
                        : "SISTEMA";

        if (estaActivo) {

            auditoriaService.registrar(
                    administradorActual,
                    "USUARIO DESACTIVADO",
                    "Se desactivó al administrador "
                            + usuario.getNombreUsuario()
            );

        } else {

            auditoriaService.registrar(
                    administradorActual,
                    "USUARIO ACTIVADO",
                    "Se activó al administrador "
                            + usuario.getNombreUsuario()
            );
        }

        redirectAttributes.addFlashAttribute(
                "mensajeExito",
                estaActivo
                        ? "El administrador fue desactivado correctamente"
                        : "El administrador fue activado correctamente"
        );

        return "redirect:/usuarios";
    }

    @GetMapping("/usuarios/restablecer-contrasena/{id}")
    public String mostrarRestablecerContrasena(
            @PathVariable Long id,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        Usuario usuario = usuarioRepository
                .findById(id)
                .orElse(null);

        if (usuario == null) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "El usuario seleccionado no existe"
            );

            return "redirect:/usuarios";
        }

        boolean esUsuarioActual =
                principal != null
                        && usuario.getNombreUsuario()
                        .equalsIgnoreCase(principal.getName());

        if (esUsuarioActual) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "Para tu propia cuenta utiliza la opción Cambiar contraseña"
            );

            return "redirect:/usuarios";
        }

        model.addAttribute("usuario", usuario);

        return "usuarios/restablecer-contrasena";
    }

    @PostMapping("/usuarios/restablecer-contrasena/{id}")
    @Transactional
    public String restablecerContrasena(
            @PathVariable Long id,

            @RequestParam(required = false)
            String nuevaContrasena,

            @RequestParam(required = false)
            String confirmarContrasena,

            Principal principal,
            RedirectAttributes redirectAttributes) {

        Usuario usuario = usuarioRepository
                .findById(id)
                .orElse(null);

        if (usuario == null) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "El usuario seleccionado no existe"
            );

            return "redirect:/usuarios";
        }

        boolean esUsuarioActual =
                principal != null
                        && usuario.getNombreUsuario()
                        .equalsIgnoreCase(principal.getName());

        if (esUsuarioActual) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "No puedes restablecer tu contraseña desde esta opción"
            );

            return "redirect:/usuarios";
        }

        if (nuevaContrasena == null
                || nuevaContrasena.isBlank()) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "La nueva contraseña es obligatoria"
            );

            return "redirect:/usuarios/restablecer-contrasena/" + id;
        }

        if (nuevaContrasena.length() < 8) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "La nueva contraseña debe tener como mínimo 8 caracteres"
            );

            return "redirect:/usuarios/restablecer-contrasena/" + id;
        }

        if (nuevaContrasena.getBytes(StandardCharsets.UTF_8).length > 72) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "La nueva contraseña no puede superar 72 bytes UTF-8 (las tildes pueden ocupar varios bytes)"
            );

            return "redirect:/usuarios/restablecer-contrasena/" + id;
        }

        if (!nuevaContrasena.equals(confirmarContrasena)) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "La contraseña y su confirmación no coinciden"
            );

            return "redirect:/usuarios/restablecer-contrasena/" + id;
        }

        usuario.setContrasena(
                passwordEncoder.encode(nuevaContrasena)
        );

        usuarioRepository.save(usuario);

        String administradorActual =
                principal != null
                        ? principal.getName()
                        : "SISTEMA";

        auditoriaService.registrar(
                administradorActual,
                "CONTRASEÑA RESTABLECIDA",
                "Se restableció la contraseña del administrador "
                        + usuario.getNombreUsuario()
        );

        redirectAttributes.addFlashAttribute(
                "mensajeExito",
                "La contraseña de "
                        + usuario.getNombreUsuario()
                        + " fue restablecida correctamente"
        );

        return "redirect:/usuarios";
    }

    private String regresarConError(
            String mensaje,
            String nombreUsuario,
            RedirectAttributes redirectAttributes) {

        redirectAttributes.addFlashAttribute(
                "mensajeError",
                mensaje
        );

        redirectAttributes.addFlashAttribute(
                "nombreUsuarioIngresado",
                nombreUsuario
        );

        return "redirect:/usuarios/nuevo";
    }
}