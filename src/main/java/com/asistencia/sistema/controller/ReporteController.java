package com.asistencia.sistema.controller;

import com.asistencia.sistema.model.Asistencia;
import com.asistencia.sistema.model.EstadoAsistencia;
import com.asistencia.sistema.repository.AsistenciaRepository;
import com.asistencia.sistema.repository.EmpleadoRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.IOException;
import java.io.PrintWriter;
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

        YearMonth mesSeleccionado = obtenerMes(mes);

        LocalDate fechaInicio = mesSeleccionado.atDay(1);
        LocalDate fechaFin = mesSeleccionado.atEndOfMonth();

        List<Asistencia> asistencias = obtenerAsistencias(
                idEmpleado,
                fechaInicio,
                fechaFin
        );

        long presentes = asistencias.stream()
                .filter(asistencia ->
                        asistencia.getEstado()
                                == EstadoAsistencia.PRESENTE)
                .count();

        long tardanzas = asistencias.stream()
                .filter(asistencia ->
                        asistencia.getEstado()
                                == EstadoAsistencia.TARDANZA)
                .count();

        long faltas = asistencias.stream()
                .filter(asistencia ->
                        asistencia.getEstado()
                                == EstadoAsistencia.FALTA)
                .count();

        long justificados = asistencias.stream()
                .filter(asistencia ->
                        asistencia.getEstado()
                                == EstadoAsistencia.JUSTIFICADO)
                .count();

        model.addAttribute(
                "empleados",
                empleadoRepository
                        .findAllByOrderByApellidosAscNombresAsc()
        );

        model.addAttribute(
                "asistencias",
                asistencias
        );

        model.addAttribute(
                "idEmpleadoSeleccionado",
                idEmpleado
        );

        model.addAttribute(
                "mesSeleccionado",
                mesSeleccionado
        );

        model.addAttribute(
                "totalRegistros",
                asistencias.size()
        );

        model.addAttribute(
                "totalPresentes",
                presentes
        );

        model.addAttribute(
                "totalTardanzas",
                tardanzas
        );

        model.addAttribute(
                "totalFaltas",
                faltas
        );

        model.addAttribute(
                "totalJustificados",
                justificados
        );

        return "reportes/mensual";
    }

    @GetMapping("/reportes/mensual/csv")
    public void descargarReporteCsv(
            @RequestParam(required = false) Long idEmpleado,
            @RequestParam(required = false) String mes,
            HttpServletResponse response) throws IOException {

        YearMonth mesSeleccionado = obtenerMes(mes);

        LocalDate fechaInicio = mesSeleccionado.atDay(1);
        LocalDate fechaFin = mesSeleccionado.atEndOfMonth();

        List<Asistencia> asistencias = obtenerAsistencias(
                idEmpleado,
                fechaInicio,
                fechaFin
        );

        response.setCharacterEncoding("UTF-8");

        response.setContentType(
                "text/csv;charset=UTF-8"
        );

        response.setHeader(
                "Content-Disposition",
                "attachment; filename=\"reporte-asistencias-"
                        + mesSeleccionado
                        + ".csv\""
        );

        PrintWriter escritor = response.getWriter();

        // Permite que Excel reconozca correctamente tildes y la letra ñ.
        escritor.write('\uFEFF');

        escritor.println(
                "Fecha;DNI;Empleado;Área;Horario;"
                        + "Entrada;Salida;Estado;Observación"
        );

        for (Asistencia asistencia : asistencias) {

            String nombreEmpleado =
                    asistencia.getEmpleado().getApellidos()
                            + ", "
                            + asistencia.getEmpleado().getNombres();

            String area =
                    asistencia.getEmpleado().getArea() != null
                            ? asistencia.getEmpleado()
                            .getArea()
                            .getNombre()
                            : "Sin área";

            String horario =
                    asistencia.getEmpleado().getHorario() != null
                            ? asistencia.getEmpleado()
                            .getHorario()
                            .getNombre()
                            : "Sin horario";

            String horaEntrada =
                    asistencia.getHoraEntrada() != null
                            ? asistencia.getHoraEntrada().toString()
                            : "";

            String horaSalida =
                    asistencia.getHoraSalida() != null
                            ? asistencia.getHoraSalida().toString()
                            : "";

            String observacion =
                    asistencia.getObservacion() != null
                            ? asistencia.getObservacion()
                            : "";

            escritor.println(
                    escaparCsv(
                            asistencia.getFecha().toString()
                    )
                            + ";"
                            + escaparCsv(
                            asistencia.getEmpleado().getDni()
                    )
                            + ";"
                            + escaparCsv(nombreEmpleado)
                            + ";"
                            + escaparCsv(area)
                            + ";"
                            + escaparCsv(horario)
                            + ";"
                            + escaparCsv(horaEntrada)
                            + ";"
                            + escaparCsv(horaSalida)
                            + ";"
                            + escaparCsv(
                            asistencia.getEstado().name()
                    )
                            + ";"
                            + escaparCsv(observacion)
            );
        }

        escritor.flush();
    }

    private YearMonth obtenerMes(String mes) {

        try {

            if (mes == null || mes.isBlank()) {
                return YearMonth.now();
            }

            return YearMonth.parse(mes);

        } catch (DateTimeParseException ex) {

            return YearMonth.now();
        }
    }

    private List<Asistencia> obtenerAsistencias(
            Long idEmpleado,
            LocalDate fechaInicio,
            LocalDate fechaFin) {

        if (idEmpleado == null) {

            return asistenciaRepository
                    .findByFechaBetweenOrderByFechaAscIdAsistenciaAsc(
                            fechaInicio,
                            fechaFin
                    );
        }

        return asistenciaRepository
                .findByEmpleado_IdEmpleadoAndFechaBetweenOrderByFechaAscIdAsistenciaAsc(
                        idEmpleado,
                        fechaInicio,
                        fechaFin
                );
    }

    private String escaparCsv(String valor) {

        if (valor == null) {
            return "\"\"";
        }

        String valorSeguro = valor.replace(
                "\"",
                "\"\""
        );

        return "\"" + valorSeguro + "\"";
    }
}