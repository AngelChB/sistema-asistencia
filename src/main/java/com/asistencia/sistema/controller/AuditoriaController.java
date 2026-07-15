package com.asistencia.sistema.controller;

import com.asistencia.sistema.model.Auditoria;
import com.asistencia.sistema.repository.AuditoriaRepository;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.nio.charset.StandardCharsets;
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

            Model model) {

        String administradorLimpio = limpiarTexto(administrador);
        String accionLimpia = limpiarTexto(accion);

        List<Auditoria> auditorias = obtenerAuditorias(
                administradorLimpio,
                accionLimpia
        );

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

        return "auditorias/lista";
    }

    @GetMapping("/auditorias/csv")
    public ResponseEntity<byte[]> descargarCsv(
            @RequestParam(required = false)
            String administrador,

            @RequestParam(required = false)
            String accion) {

        String administradorLimpio = limpiarTexto(administrador);
        String accionLimpia = limpiarTexto(accion);

        List<Auditoria> auditorias = obtenerAuditorias(
                administradorLimpio,
                accionLimpia
        );

        StringBuilder csv = new StringBuilder();

        /*
         * BOM UTF-8 para que Excel reconozca correctamente
         * letras con tilde y la letra ñ.
         */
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

            csv.append(auditoria.getIdAuditoria());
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

            csv.append(
                    auditoria.getFechaHora() != null
                            ? auditoria.getFechaHora()
                            .format(formatoFecha)
                            : ""
            );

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
                "auditoria_" + fechaArchivo + ".csv";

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
            String accion) {

        if (!administrador.isBlank()
                && !accion.isBlank()) {

            return auditoriaRepository
                    .findByNombreUsuarioContainingIgnoreCaseAndAccionContainingIgnoreCaseOrderByFechaHoraDescIdAuditoriaDesc(
                            administrador,
                            accion
                    );
        }

        if (!administrador.isBlank()) {

            return auditoriaRepository
                    .findByNombreUsuarioContainingIgnoreCaseOrderByFechaHoraDescIdAuditoriaDesc(
                            administrador
                    );
        }

        if (!accion.isBlank()) {

            return auditoriaRepository
                    .findByAccionContainingIgnoreCaseOrderByFechaHoraDescIdAuditoriaDesc(
                            accion
                    );
        }

        return auditoriaRepository
                .findAllByOrderByFechaHoraDescIdAuditoriaDesc();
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