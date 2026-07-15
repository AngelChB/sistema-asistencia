package com.asistencia.sistema.controller;

import com.asistencia.sistema.model.Auditoria;
import com.asistencia.sistema.repository.AuditoriaRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Controller
public class AuditoriaController {

    private final AuditoriaRepository auditoriaRepository;

    public AuditoriaController(
            AuditoriaRepository auditoriaRepository) {

        this.auditoriaRepository = auditoriaRepository;
    }

    @GetMapping("/auditorias")
    public String listarAuditorias(
            @RequestParam(required = false)
            String administrador,

            @RequestParam(required = false)
            String accion,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaInicio,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaFin,

            Model model) {

        String administradorLimpio =
                limpiarTexto(administrador);

        String accionLimpia =
                limpiarTexto(accion);

        List<Auditoria> auditorias;

        if (fechasInvalidas(fechaInicio, fechaFin)) {

            auditorias = List.of();

            model.addAttribute(
                    "mensajeError",
                    "La fecha inicial no puede ser posterior a la fecha final"
            );

        } else {

            auditorias = obtenerAuditorias(
                    administradorLimpio,
                    accionLimpia,
                    fechaInicio,
                    fechaFin
            );
        }

        model.addAttribute(
                "auditorias",
                auditorias
        );

        model.addAttribute(
                "totalAuditorias",
                auditorias.size()
        );

        model.addAttribute(
                "administradorFiltro",
                administradorLimpio
        );

        model.addAttribute(
                "accionFiltro",
                accionLimpia
        );

        model.addAttribute(
                "fechaInicioFiltro",
                fechaInicio
        );

        model.addAttribute(
                "fechaFinFiltro",
                fechaFin
        );

        return "auditorias/lista";
    }

    @GetMapping("/auditorias/csv")
    public ResponseEntity<byte[]> descargarCsv(
            @RequestParam(required = false)
            String administrador,

            @RequestParam(required = false)
            String accion,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaInicio,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaFin) {

        String administradorLimpio =
                limpiarTexto(administrador);

        String accionLimpia =
                limpiarTexto(accion);

        if (fechasInvalidas(fechaInicio, fechaFin)) {

            String mensaje =
                    "La fecha inicial no puede ser posterior a la fecha final";

            return ResponseEntity.badRequest()
                    .contentType(
                            new MediaType(
                                    "text",
                                    "plain",
                                    StandardCharsets.UTF_8
                            )
                    )
                    .body(
                            mensaje.getBytes(
                                    StandardCharsets.UTF_8
                            )
                    );
        }

        List<Auditoria> auditorias =
                obtenerAuditorias(
                        administradorLimpio,
                        accionLimpia,
                        fechaInicio,
                        fechaFin
                );

        StringBuilder csv = new StringBuilder();

        csv.append('\uFEFF');

        csv.append("ID;");
        csv.append("Administrador;");
        csv.append("Acción;");
        csv.append("Detalle;");
        csv.append("Fecha y hora");
        csv.append("\n");

        DateTimeFormatter formatoFecha =
                DateTimeFormatter.ofPattern(
                        "dd/MM/yyyy HH:mm:ss"
                );

        for (Auditoria auditoria : auditorias) {

            csv.append(
                    auditoria.getIdAuditoria()
            );

            csv.append(";");

            csv.append(
                    escaparCsv(
                            auditoria.getNombreUsuario()
                    )
            );

            csv.append(";");

            csv.append(
                    escaparCsv(
                            auditoria.getAccion()
                    )
            );

            csv.append(";");

            csv.append(
                    escaparCsv(
                            auditoria.getDetalle()
                    )
            );

            csv.append(";");

            if (auditoria.getFechaHora() != null) {

                csv.append(
                        auditoria.getFechaHora()
                                .format(formatoFecha)
                );
            }

            csv.append("\n");
        }

        byte[] contenido = csv
                .toString()
                .getBytes(StandardCharsets.UTF_8);

        String fechaArchivo = LocalDateTime.now()
                .format(
                        DateTimeFormatter.ofPattern(
                                "yyyy-MM-dd_HH-mm-ss"
                        )
                );

        String nombreArchivo =
                "auditoria_"
                        + fechaArchivo
                        + ".csv";

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\""
                                + nombreArchivo
                                + "\""
                )
                .contentType(
                        new MediaType(
                                "text",
                                "csv",
                                StandardCharsets.UTF_8
                        )
                )
                .body(contenido);
    }

    private List<Auditoria> obtenerAuditorias(
            String administrador,
            String accion,
            LocalDate fechaInicio,
            LocalDate fechaFin) {

        LocalDateTime fechaHoraInicio =
                fechaInicio != null
                        ? fechaInicio.atStartOfDay()
                        : null;

        LocalDateTime fechaHoraFin =
                fechaFin != null
                        ? fechaFin
                        .plusDays(1)
                        .atStartOfDay()
                        : null;

        return auditoriaRepository.buscarAuditorias(
                administrador,
                accion,
                fechaHoraInicio,
                fechaHoraFin
        );
    }

    private boolean fechasInvalidas(
            LocalDate fechaInicio,
            LocalDate fechaFin) {

        return fechaInicio != null
                && fechaFin != null
                && fechaInicio.isAfter(fechaFin);
    }

    private String limpiarTexto(String texto) {

        return texto == null
                ? ""
                : texto.trim();
    }

    private String escaparCsv(String texto) {

        if (texto == null) {
            return "";
        }

        String textoLimpio = texto
                .replace("\r", " ")
                .replace("\n", " ");

        boolean necesitaComillas =
                textoLimpio.contains(";")
                        || textoLimpio.contains("\"");

        if (textoLimpio.contains("\"")) {

            textoLimpio = textoLimpio.replace(
                    "\"",
                    "\"\""
            );
        }

        return necesitaComillas
                ? "\"" + textoLimpio + "\""
                : textoLimpio;
    }
}