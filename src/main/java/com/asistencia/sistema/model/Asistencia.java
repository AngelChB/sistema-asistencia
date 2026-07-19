package com.asistencia.sistema.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(
        name = "asistencias",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_asistencia_empleado_fecha",
                        columnNames = {"id_empleado", "fecha"}
                )
        }
)
public class Asistencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_asistencia")
    private Long idAsistencia;

    /*
     * El empleado se valida y asigna desde AsistenciaController
     * utilizando el parámetro idEmpleado.
     */
    @ManyToOne(optional = false)
    @JoinColumn(
            name = "id_empleado",
            nullable = false
    )
    private Empleado empleado;

    @NotNull(message = "La fecha es obligatoria")
    @PastOrPresent(message = "La fecha no puede ser futura")
    @Column(
            name = "fecha",
            nullable = false
    )
    private LocalDate fecha;

    @Column(name = "hora_entrada")
    private LocalTime horaEntrada;

    @Column(name = "hora_salida")
    private LocalTime horaSalida;

    @NotNull(message = "El estado es obligatorio")
    @Enumerated(EnumType.STRING)
    @Column(
            name = "estado",
            nullable = false,
            length = 20
    )
    private EstadoAsistencia estado;

    @Size(
            max = 250,
            message = "La observación no puede superar los 250 caracteres"
    )
    @Column(
            name = "observacion",
            length = 250
    )
    private String observacion;

    public Asistencia() {
    }

    @AssertTrue(
            message = "La hora de salida debe ser posterior a la hora de entrada"
    )
    public boolean isHorarioMarcacionValido() {

        /*
         * Las faltas y justificaciones no utilizan horas.
         * El controlador las limpiará antes de guardar.
         */
        if (estado == EstadoAsistencia.FALTA
                || estado == EstadoAsistencia.JUSTIFICADO) {

            return true;
        }

        if (horaSalida == null) {
            return true;
        }

        if (horaEntrada == null) {
            return false;
        }

        return horaSalida.isAfter(horaEntrada);
    }

    public Long getIdAsistencia() {
        return idAsistencia;
    }

    public void setIdAsistencia(Long idAsistencia) {
        this.idAsistencia = idAsistencia;
    }

    public Empleado getEmpleado() {
        return empleado;
    }

    public void setEmpleado(Empleado empleado) {
        this.empleado = empleado;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public LocalTime getHoraEntrada() {
        return horaEntrada;
    }

    public void setHoraEntrada(LocalTime horaEntrada) {
        this.horaEntrada = horaEntrada;
    }

    public LocalTime getHoraSalida() {
        return horaSalida;
    }

    public void setHoraSalida(LocalTime horaSalida) {
        this.horaSalida = horaSalida;
    }

    public EstadoAsistencia getEstado() {
        return estado;
    }

    public void setEstado(EstadoAsistencia estado) {
        this.estado = estado;
    }

    public String getObservacion() {
        return observacion;
    }

    public void setObservacion(String observacion) {
        this.observacion = observacion;
    }
}