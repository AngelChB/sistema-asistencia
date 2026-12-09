package com.asistencia.sistema.controller;

import java.time.Clock;
import com.asistencia.sistema.model.EstadoAsistencia;
import com.asistencia.sistema.repository.AreaRepository;
import com.asistencia.sistema.repository.AsistenciaRepository;
import com.asistencia.sistema.repository.AuditoriaRepository;
import com.asistencia.sistema.repository.EmpleadoRepository;
import com.asistencia.sistema.repository.HorarioRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.security.Principal;
import java.time.LocalDate;

@Controller
public class InicioController {

    private final Clock reloj;

    private final EmpleadoRepository empleadoRepository;
    private final AreaRepository areaRepository;
    private final HorarioRepository horarioRepository;
    private final AsistenciaRepository asistenciaRepository;
    private final AuditoriaRepository auditoriaRepository;

    public InicioController(
            Clock reloj,
            EmpleadoRepository empleadoRepository,
            AreaRepository areaRepository,
            HorarioRepository horarioRepository,
            AsistenciaRepository asistenciaRepository,
            AuditoriaRepository auditoriaRepository) {
        this.reloj = reloj;


        this.empleadoRepository = empleadoRepository;
        this.areaRepository = areaRepository;
        this.horarioRepository = horarioRepository;
        this.asistenciaRepository = asistenciaRepository;
        this.auditoriaRepository = auditoriaRepository;
    }

    @GetMapping("/panel")
    public String mostrarInicio(
            Model model,
            Principal principal) {

        LocalDate fechaActual =
                LocalDate.now(reloj);

        model.addAttribute(
                "fechaActual",
                fechaActual
        );

        model.addAttribute(
                "usuarioActual",
                principal != null
                        ? principal.getName()
                        : "Sin sesión"
        );

        model.addAttribute(
                "empleadosActivos",
                empleadoRepository.countByActivoTrue()
        );

        model.addAttribute(
                "areasActivas",
                areaRepository.countByActivoTrue()
        );

        model.addAttribute(
                "horariosActivos",
                horarioRepository.countByActivoTrue()
        );

        model.addAttribute(
                "asistenciasHoy",
                asistenciaRepository.countByFecha(
                        fechaActual
                )
        );

        model.addAttribute(
                "empleadosPendientesHoy",
                empleadoRepository
                        .countEmpleadosActivosSinAsistenciaEnFecha(
                                fechaActual
                        )
        );

        model.addAttribute(
                "listaEmpleadosPendientesHoy",
                empleadoRepository
                        .findEmpleadosActivosSinAsistenciaEnFecha(
                                fechaActual
                        )
        );

        model.addAttribute(
                "presentesHoy",
                asistenciaRepository.countByFechaAndEstado(
                        fechaActual,
                        EstadoAsistencia.PRESENTE
                )
        );

        model.addAttribute(
                "tardanzasHoy",
                asistenciaRepository.countByFechaAndEstado(
                        fechaActual,
                        EstadoAsistencia.TARDANZA
                )
        );

        model.addAttribute(
                "faltasHoy",
                asistenciaRepository.countByFechaAndEstado(
                        fechaActual,
                        EstadoAsistencia.FALTA
                )
        );

        model.addAttribute(
                "justificadosHoy",
                asistenciaRepository.countByFechaAndEstado(
                        fechaActual,
                        EstadoAsistencia.JUSTIFICADO
                )
        );

        model.addAttribute(
                "ultimasAuditorias",
                auditoriaRepository
                        .findTop5ByOrderByFechaHoraDescIdAuditoriaDesc()
        );

        return "inicio";
    }
}
