package com.asistencia.sistema.service;

import com.asistencia.sistema.model.Asistencia;
import com.asistencia.sistema.model.Empleado;
import com.asistencia.sistema.model.EstadoAsistencia;
import com.asistencia.sistema.model.Horario;
import com.asistencia.sistema.repository.AsistenciaRepository;
import com.asistencia.sistema.repository.EmpleadoRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MarcacionService {
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final Clock reloj;
    private final EmpleadoRepository empleados;
    private final AsistenciaRepository asistencias;
    private final AuditoriaService auditoria;

    public MarcacionService(Clock reloj, EmpleadoRepository empleados,
            AsistenciaRepository asistencias, AuditoriaService auditoria) {
        this.reloj = reloj;
        this.empleados = empleados;
        this.asistencias = asistencias;
        this.auditoria = auditoria;
    }

    /** La marcación y su auditoría se confirman o revierten juntas. */
    @Transactional
    public ResultadoMarcacion registrar(String dni, String tipo, String usuario) {
        if (!"ENTRADA".equals(tipo) && !"SALIDA".equals(tipo)) {
            return error("Selecciona Registrar entrada o Registrar salida.");
        }
        String actor = normalizarUsuario(usuario);
        String dniLimpio = dni == null ? "" : dni.trim();
        if (!dniLimpio.matches("\\d{8}")) {
            return rechazar(actor, "El DNI debe contener exactamente 8 números",
                    "DNI inválido: " + enmascararDni(dniLimpio) + ". Debe contener exactamente 8 números.");
        }
        Empleado empleado = empleados.findByDniAndActivoTrue(dniLimpio).orElse(null);
        if (empleado == null) {
            return rechazar(actor, "No existe un empleado activo con el DNI ingresado",
                    "No existe un empleado activo con el DNI " + enmascararDni(dniLimpio));
        }
        Horario horario = empleado.getHorario();
        if (horario == null) {
            return rechazar(actor, "El empleado no tiene un horario laboral asignado",
                    "El empleado " + nombreCompleto(empleado) + " no tiene un horario laboral asignado");
        }
        if (!Boolean.TRUE.equals(horario.getActivo())) {
            return rechazar(actor, "El horario laboral del empleado se encuentra inactivo",
                    "El empleado " + nombreCompleto(empleado) + " tiene un horario laboral inactivo");
        }
        if (horario.getHoraEntrada() == null) {
            return rechazar(actor, "El horario del empleado no tiene una hora de entrada configurada",
                    "El horario del empleado " + nombreCompleto(empleado)
                            + " no tiene una hora de entrada configurada");
        }

        var instante = ZonedDateTime.now(reloj);
        LocalDate fecha = instante.toLocalDate();
        LocalTime hora = instante.toLocalTime().withNano(0);
        Asistencia asistencia = asistencias.findByEmpleado_IdEmpleadoAndFecha(empleado.getIdEmpleado(), fecha)
                .orElse(null);
        if ("SALIDA".equals(tipo) && (asistencia == null || asistencia.getHoraEntrada() == null)) {
            return error("Primero debes registrar tu entrada del día.");
        }
        if ("ENTRADA".equals(tipo) && asistencia != null && asistencia.getHoraEntrada() != null) {
            return exito("Tu entrada ya está registrada a las " + formatearHora(asistencia.getHoraEntrada())
                    + ". No se realizó otra marcación.");
        }
        if (asistencia == null) {
            asistencia = new Asistencia();
            asistencia.setEmpleado(empleado);
            asistencia.capturarAsignacion(empleado);
            asistencia.setFecha(fecha);
            asistencia.setObservacion("Marcación automática por DNI");
            return registrarEntrada(asistencia, horario, hora, actor);
        }
        if (asistencia.getEstado() == EstadoAsistencia.FALTA || asistencia.getEstado() == EstadoAsistencia.JUSTIFICADO) {
            return rechazar(actor, "El empleado tiene una asistencia registrada como " + asistencia.getEstado(),
                    "El empleado " + nombreCompleto(empleado) + " tiene la asistencia del "
                            + fecha.format(FORMATO_FECHA) + " registrada como " + asistencia.getEstado());
        }
        if (asistencia.getHoraEntrada() == null) {
            return registrarEntrada(asistencia, horario, hora, actor);
        }
        if (asistencia.getHoraSalida() == null) {
            if (!hora.isAfter(asistencia.getHoraEntrada())) {
                return rechazar(actor, "La salida debe ser posterior a la entrada",
                        "La salida del empleado " + nombreCompleto(empleado)
                                + " debe ser posterior a su entrada de las " + formatearHora(asistencia.getHoraEntrada()));
            }
            asistencia.setHoraSalida(hora);
            Asistencia guardada = asistencias.saveAndFlush(asistencia);
            auditoria.registrar(actor, "SALIDA REGISTRADA", detalleMarcacion(guardada, "Se registró la salida"));
            return exito("Salida registrada correctamente a las " + formatearHora(hora));
        }
        return rechazar(actor, "El empleado ya registró su entrada y salida del día",
                "El empleado " + nombreCompleto(empleado) + " ya registró su entrada y salida del "
                        + fecha.format(FORMATO_FECHA));
    }

    private ResultadoMarcacion registrarEntrada(Asistencia asistencia, Horario horario, LocalTime hora, String actor) {
        asistencia.setHoraEntrada(hora);
        asistencia.setEstado(ReglasAsistencia.calcularEstado(hora, horario.getHoraEntrada(), horario.getToleranciaMinutos()));
        // La restricción única y @Version siguen protegiendo las solicitudes concurrentes.
        Asistencia guardada = asistencias.saveAndFlush(asistencia);
        auditoria.registrar(actor, "ENTRADA REGISTRADA", detalleMarcacion(guardada, "Se registró la entrada"));
        return exito("Entrada registrada correctamente a las " + formatearHora(hora));
    }

    private ResultadoMarcacion rechazar(String actor, String mensaje, String detalle) {
        auditoria.registrar(actor, "MARCACIÓN RECHAZADA", detalle);
        return error(mensaje);
    }

    private static ResultadoMarcacion exito(String mensaje) { return new ResultadoMarcacion(true, mensaje); }
    private static ResultadoMarcacion error(String mensaje) { return new ResultadoMarcacion(false, mensaje); }

    private static String detalleMarcacion(Asistencia asistencia, String accion) {
        var detalle = new StringBuilder(accion).append(" para ").append(nombreCompleto(asistencia.getEmpleado()));
        if (asistencia.getEmpleado() != null && asistencia.getEmpleado().getIdEmpleado() != null) {
            detalle.append(" (ID ").append(asistencia.getEmpleado().getIdEmpleado()).append(")");
        }
        if (asistencia.getFecha() != null) detalle.append(", fecha: ").append(asistencia.getFecha().format(FORMATO_FECHA));
        if (asistencia.getHoraEntrada() != null) detalle.append(", entrada: ").append(formatearHora(asistencia.getHoraEntrada()));
        if (asistencia.getHoraSalida() != null) detalle.append(", salida: ").append(formatearHora(asistencia.getHoraSalida()));
        if (asistencia.getEstado() != null) detalle.append(", estado: ").append(asistencia.getEstado().name());
        if (asistencia.getIdAsistencia() != null) detalle.append(", asistencia ID: ").append(asistencia.getIdAsistencia());
        return detalle.toString();
    }

    private static String nombreCompleto(Empleado empleado) {
        if (empleado == null) return "Empleado desconocido";
        String nombres = empleado.getNombres() == null ? "" : empleado.getNombres().trim();
        String apellidos = empleado.getApellidos() == null ? "" : empleado.getApellidos().trim();
        String nombre = (nombres + " " + apellidos).trim();
        return nombre.isBlank() ? "Empleado sin nombre" : nombre;
    }

    private static String normalizarUsuario(String usuario) {
        if (usuario == null) return "SISTEMA";
        String limpio = usuario.replace("\r", "").replace("\n", "").trim();
        if (limpio.isBlank()) return "SISTEMA";
        return limpio.substring(0, Math.min(50, limpio.length()));
    }

    private static String enmascararDni(String dni) {
        if (dni.isBlank()) return "vacío";
        return dni.length() <= 4 ? "****" : "****" + dni.substring(dni.length() - 4);
    }

    private static String formatearHora(LocalTime hora) { return hora.format(FORMATO_HORA); }
}
