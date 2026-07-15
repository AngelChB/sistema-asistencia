package com.asistencia.sistema.controller;

import com.asistencia.sistema.model.Auditoria;
import com.asistencia.sistema.repository.AuditoriaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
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

    private static final int REGISTROS_POR_PAGINA = 10;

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
            String detalle,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaInicio,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaFin,

            @RequestParam(defaultValue = "0")
            int pagina,

            Model model) {

        String administradorLimpio =
                limpiarTexto(administrador);

        String accionLimpia =
                limpiarTexto(accion);

        String detalleLimpio =
                limpiarTexto(detalle);

        int paginaSegura =
                Math.max(pagina, 0);

        Pageable pageable = PageRequest.of(
                paginaSegura,
                REGISTROS_POR_PAGINA,
                Sort.by(
                        Sort.Order.desc("fechaHora"),
                        Sort.Order.desc("idAuditoria")
                )
        );

        Page<Auditoria> paginaAuditorias;

        if (fechasInvalidas(
                fechaInicio,
                fechaFin)) {

            paginaAuditorias =
                    Page.empty(pageable);

            model.addAttribute(
                    "mensajeError",
                    "La fecha inicial no puede ser posterior a la fecha final"
            );

        } else {

            paginaAuditorias =
                    obtenerAuditoriasPaginadas(
                            administradorLimpio,
                            accionLimpia,
                            detalleLimpio,
                            fechaInicio,
                            fechaFin,
                            pageable
                    );
        }

        model.addAttribute(
                "auditorias",
                paginaAuditorias.getContent()
        );

        model.addAttribute(
                "totalAuditorias",
                paginaAuditorias.getTotalElements()
        );

        model.addAttribute(
                "paginaActual",
                paginaAuditorias.getNumber()
        );

        model.addAttribute(
                "totalPaginas",
                paginaAuditorias.getTotalPages()
        );

        model.addAttribute(
                "tieneAnterior",
                paginaAuditorias.hasPrevious()
        );

        model.addAttribute(
                "tieneSiguiente",
                paginaAuditorias.hasNext()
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
                "detalleFiltro",
                detalleLimpio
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
            String detalle,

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

        String detalleLimpio =
                limpiarTexto(detalle);

        if (fechasInvalidas(
                fechaInicio,
                fechaFin)) {

            String mensaje =
                    "La fecha inicial no puede ser posterior a la fecha final";

            return ResponseEntity
                    .badRequest()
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
                        detalleLimpio,
                        fechaInicio,
                        fechaFin
                );

        StringBuilder csv =
                new StringBuilder();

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
                        auditoria
                                .getFechaHora()
                                .format(formatoFecha)
                );
            }

            csv.append("\n");
        }

        byte[] contenido =
                csv.toString()
                        .getBytes(
                                StandardCharsets.UTF_8
                        );

        String fechaArchivo =
                LocalDateTime.now()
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

    private Page<Auditoria>
    obtenerAuditoriasPaginadas(
            String administrador,
            String accion,
            String detalle,
            LocalDate fechaInicio,
            LocalDate fechaFin,
            Pageable pageable) {

        LocalDateTime fechaHoraInicio =
                convertirFechaInicio(
                        fechaInicio
                );

        LocalDateTime fechaHoraFin =
                convertirFechaFin(
                        fechaFin
                );

        return auditoriaRepository
                .buscarAuditoriasPaginadas(
                        administrador,
                        accion,
                        detalle,
                        fechaHoraInicio,
                        fechaHoraFin,
                        pageable
                );
    }

    private List<Auditoria> obtenerAuditorias(
            String administrador,
            String accion,
            String detalle,
            LocalDate fechaInicio,
            LocalDate fechaFin) {

        LocalDateTime fechaHoraInicio =
                convertirFechaInicio(
                        fechaInicio
                );

        LocalDateTime fechaHoraFin =
                convertirFechaFin(
                        fechaFin
                );

        return auditoriaRepository
                .buscarAuditorias(
                        administrador,
                        accion,
                        detalle,
                        fechaHoraInicio,
                        fechaHoraFin
                );
    }

    private LocalDateTime convertirFechaInicio(
            LocalDate fechaInicio) {

        return fechaInicio != null
                ? fechaInicio.atStartOfDay()
                : null;
    }

    private LocalDateTime convertirFechaFin(
            LocalDate fechaFin) {

        return fechaFin != null
                ? fechaFin
                .plusDays(1)
                .atStartOfDay()
                : null;
    }

    private boolean fechasInvalidas(
            LocalDate fechaInicio,
            LocalDate fechaFin) {

        return fechaInicio != null
                && fechaFin != null
                && fechaInicio.isAfter(
                fechaFin
        );
    }

    private String limpiarTexto(
            String texto) {

        return texto == null
                ? ""
                : texto.trim();
    }

    private String escaparCsv(
            String texto) {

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

            textoLimpio =
                    textoLimpio.replace(
                            "\"",
                            "\"\""
                    );
        }

        return necesitaComillas
                ? "\"" + textoLimpio + "\""
                : textoLimpio;
    }
}