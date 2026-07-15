package com.asistencia.sistema.controller;

import com.asistencia.sistema.model.Asistencia;
import com.asistencia.sistema.model.EstadoAsistencia;
import com.asistencia.sistema.repository.AsistenciaRepository;
import com.asistencia.sistema.repository.EmpleadoRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;

@Controller
public class ReporteController {

    private final AsistenciaRepository asistenciaRepository;
    private final EmpleadoRepository empleadoRepository;

    public ReporteController(
            AsistenciaRepository asistenciaRepository,
            EmpleadoRepository empleadoRepository) {

        this.asistenciaRepository = asistenciaRepository;
        this.empleadoRepository = empleadoRepository;
    }

    @GetMapping("/reportes/mensual")
    public String mostrarReporteMensual(
            @RequestParam(required = false) Long idEmpleado,
            @RequestParam(required = false) String mes,
            Model model) {

        YearMonth mesSeleccionado;

        try {
            mesSeleccionado = mes == null || mes.isBlank()
                    ? YearMonth.now()
                    : YearMonth.parse(mes);

        } catch (DateTimeParseException ex) {
            mesSeleccionado = YearMonth.now();
        }

        LocalDate fechaInicio = mesSeleccionado.atDay(1);
        LocalDate fechaFin = mesSeleccionado.atEndOfMonth();

        List<Asistencia> asistencias;

        if (idEmpleado == null) {

            asistencias = asistenciaRepository
                    .findByFechaBetweenOrderByFechaAscIdAsistenciaAsc(
                            fechaInicio,
                            fechaFin
                    );

        } else {

            asistencias = asistenciaRepository
                    .findByEmpleado_IdEmpleadoAndFechaBetweenOrderByFechaAscIdAsistenciaAsc(
                            idEmpleado,
                            fechaInicio,
                            fechaFin
                    );
        }

        long presentes = asistencias.stream()
                .filter(asistencia ->
                        asistencia.getEstado() == EstadoAsistencia.PRESENTE)
                .count();

        long tardanzas = asistencias.stream()
                .filter(asistencia ->
                        asistencia.getEstado() == EstadoAsistencia.TARDANZA)
                .count();

        long faltas = asistencias.stream()
                .filter(asistencia ->
                        asistencia.getEstado() == EstadoAsistencia.FALTA)
                .count();

        long justificados = asistencias.stream()
                .filter(asistencia ->
                        asistencia.getEstado() == EstadoAsistencia.JUSTIFICADO)
                .count();

        model.addAttribute(
                "empleados",
                empleadoRepository.findAllByOrderByApellidosAscNombresAsc()
        );

        model.addAttribute("asistencias", asistencias);
        model.addAttribute("idEmpleadoSeleccionado", idEmpleado);
        model.addAttribute("mesSeleccionado", mesSeleccionado);
        model.addAttribute("totalRegistros", asistencias.size());
        model.addAttribute("totalPresentes", presentes);
        model.addAttribute("totalTardanzas", tardanzas);
        model.addAttribute("totalFaltas", faltas);
        model.addAttribute("totalJustificados", justificados);

        return "reportes/mensual";
    }
}