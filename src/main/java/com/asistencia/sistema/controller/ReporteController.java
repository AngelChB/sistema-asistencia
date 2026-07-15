package com.asistencia.sistema.controller;

import com.asistencia.sistema.model.Asistencia;
import com.asistencia.sistema.model.Empleado;
import com.asistencia.sistema.model.EstadoAsistencia;
import com.asistencia.sistema.repository.AsistenciaRepository;
import com.asistencia.sistema.repository.EmpleadoRepository;
import com.asistencia.sistema.service.AuditoriaService;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.IOException;
import java.io.PrintWriter;
import java.security.Principal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;

@Controller
public class ReporteController {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(ReporteController.class);

    private final AsistenciaRepository asistenciaRepository;
    private final EmpleadoRepository empleadoRepository;
    private final AuditoriaService auditoriaService;

    public ReporteController(
            AsistenciaRepository asistenciaRepository,
            EmpleadoRepository empleadoRepository,
            AuditoriaService auditoriaService) {

        this.asistenciaRepository = asistenciaRepository;
        this.empleadoRepository = empleadoRepository;
        this.auditoriaService = auditoriaService;
    }

    @GetMapping("/reportes/mensual")
    public String mostrarReporteMensual(
            @RequestParam(required = false)
            Long idEmpleado,

            @RequestParam(required = false)
            String mes,

            Model model) {

        YearMonth mesSeleccionado =
                obtenerMes(mes);

        LocalDate fechaInicio =
                mesSeleccionado.atDay(1);

        LocalDate fechaFin =
                mesSeleccionado.atEndOfMonth();

        List<Asistencia> asistencias =
                obtenerAsistencias(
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
            @RequestParam(required = false)
            Long idEmpleado,

            @RequestParam(required = false)
            String mes,

            Principal principal,
            HttpServletResponse response)

            throws IOException {

        YearMonth mesSeleccionado =
                obtenerMes(mes);

        LocalDate fechaInicio =
                mesSeleccionado.atDay(1);

        LocalDate fechaFin =
                mesSeleccionado.atEndOfMonth();

        List<Asistencia> asistencias =
                obtenerAsistencias(
                        idEmpleado,
                        fechaInicio,
                        fechaFin
                );

        response.setCharacterEncoding(
                "UTF-8"
        );

        response.setContentType(
                "text/csv;charset=UTF-8"
        );

        response.setHeader(
                "Content-Disposition",
                "attachment; filename=\"reporte-asistencias-"
                        + mesSeleccionado
                        + ".csv\""
        );

        PrintWriter escritor =
                response.getWriter();

        /*
         * Permite que Excel reconozca correctamente
         * las tildes y la letra ñ.
         */
        escritor.write('\uFEFF');

        escritor.println(
                "Fecha;DNI;Empleado;Área;Horario;"
                        + "Entrada;Salida;Estado;Observación"
        );

        for (Asistencia asistencia : asistencias) {

            String nombreEmpleado =
                    obtenerNombreEmpleado(
                            asistencia.getEmpleado()
                    );

            String area =
                    asistencia.getEmpleado() != null
                            && asistencia
                            .getEmpleado()
                            .getArea() != null

                            ? asistencia
                            .getEmpleado()
                            .getArea()
                            .getNombre()

                            : "Sin área";

            String horario =
                    asistencia.getEmpleado() != null
                            && asistencia
                            .getEmpleado()
                            .getHorario() != null

                            ? asistencia
                            .getEmpleado()
                            .getHorario()
                            .getNombre()

                            : "Sin horario";

            String dni =
                    asistencia.getEmpleado() != null
                            && asistencia
                            .getEmpleado()
                            .getDni() != null

                            ? asistencia
                            .getEmpleado()
                            .getDni()

                            : "";

            String horaEntrada =
                    asistencia.getHoraEntrada() != null
                            ? asistencia
                            .getHoraEntrada()
                            .toString()

                            : "";

            String horaSalida =
                    asistencia.getHoraSalida() != null
                            ? asistencia
                            .getHoraSalida()
                            .toString()

                            : "";

            String estado =
                    asistencia.getEstado() != null
                            ? asistencia
                            .getEstado()
                            .name()

                            : "";

            String observacion =
                    asistencia.getObservacion() != null
                            ? asistencia
                            .getObservacion()

                            : "";

            String fecha =
                    asistencia.getFecha() != null
                            ? asistencia
                            .getFecha()
                            .toString()

                            : "";

            escritor.println(
                    escaparCsv(fecha)
                            + ";"
                            + escaparCsv(dni)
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
                            + escaparCsv(estado)
                            + ";"
                            + escaparCsv(observacion)
            );
        }

        escritor.flush();

        registrarDescargaEnAuditoria(
                principal,
                mesSeleccionado,
                idEmpleado,
                asistencias.size()
        );
    }

    private YearMonth obtenerMes(
            String mes) {

        try {

            if (mes == null
                    || mes.isBlank()) {

                return YearMonth.now();
            }

            return YearMonth.parse(
                    mes.trim()
            );

        } catch (DateTimeParseException excepcion) {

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

    private void registrarDescargaEnAuditoria(
            Principal principal,
            YearMonth mesSeleccionado,
            Long idEmpleado,
            int totalRegistros) {

        String usuario =
                obtenerUsuarioActual(principal);

        String filtroEmpleado =
                obtenerDescripcionEmpleado(
                        idEmpleado
                );

        String detalle =
                "Se descargó el reporte mensual de asistencias "
                        + "en formato CSV. Mes: "
                        + mesSeleccionado
                        + ", empleado: "
                        + filtroEmpleado
                        + ", registros exportados: "
                        + totalRegistros;

        try {

            auditoriaService.registrar(
                    usuario,
                    "REPORTE MENSUAL DESCARGADO",
                    detalle
            );

        } catch (RuntimeException excepcion) {

            /*
             * Un error de auditoría no debe impedir
             * la descarga del archivo CSV.
             */
            LOGGER.error(
                    "No se pudo registrar la descarga del reporte. "
                            + "Usuario: {}, mes: {}",
                    usuario,
                    mesSeleccionado,
                    excepcion
            );
        }
    }

    private String obtenerDescripcionEmpleado(
            Long idEmpleado) {

        if (idEmpleado == null) {

            return "Todos los empleados";
        }

        Empleado empleado = empleadoRepository
                .findById(idEmpleado)
                .orElse(null);

        if (empleado == null) {

            return "Empleado no encontrado, ID "
                    + idEmpleado;
        }

        return obtenerNombreEmpleado(empleado)
                + " (ID "
                + idEmpleado
                + ")";
    }

    private String obtenerNombreEmpleado(
            Empleado empleado) {

        if (empleado == null) {

            return "Empleado desconocido";
        }

        String nombres =
                empleado.getNombres() == null
                        ? ""
                        : empleado
                        .getNombres()
                        .trim();

        String apellidos =
                empleado.getApellidos() == null
                        ? ""
                        : empleado
                        .getApellidos()
                        .trim();

        String nombreCompleto =
                (apellidos + ", " + nombres)
                        .trim();

        if (nombreCompleto.equals(",")) {

            return "Empleado sin nombre";
        }

        return nombreCompleto;
    }

    private String obtenerUsuarioActual(
            Principal principal) {

        if (principal == null
                || principal.getName() == null
                || principal.getName().isBlank()) {

            return "SISTEMA";
        }

        return principal.getName();
    }

    private String escaparCsv(
            String valor) {

        if (valor == null) {

            return "\"\"";
        }

        String valorSeguro = valor
                .replace("\r", " ")
                .replace("\n", " ")
                .replace(
                        "\"",
                        "\"\""
                );

        return "\""
                + valorSeguro
                + "\"";
    }
}