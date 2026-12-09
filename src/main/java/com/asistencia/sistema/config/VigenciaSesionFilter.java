package com.asistencia.sistema.config;

import com.asistencia.sistema.repository.UsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Objects;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class VigenciaSesionFilter extends OncePerRequestFilter {
    public static final String VERSION_USUARIO = "versionUsuario";
    private final UsuarioRepository usuarios;

    public VigenciaSesionFilter(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                  FilterChain chain) throws ServletException, IOException {
        var autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion != null && autenticacion.isAuthenticated()
                && !(autenticacion instanceof AnonymousAuthenticationToken)) {
            var sesion = request.getSession(false);
            var usuario = usuarios.findByNombreUsuarioIgnoreCaseAndActivoTrue(autenticacion.getName()).orElse(null);
            if (usuario == null || sesion == null || sesion.getAttribute(VERSION_USUARIO) == null
                    || !Objects.equals(sesion.getAttribute(VERSION_USUARIO), usuario.getVersion())) {
                if (sesion != null) sesion.invalidate();
                SecurityContextHolder.clearContext();
                response.sendRedirect(request.getContextPath() + "/login?sesionActualizada");
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
