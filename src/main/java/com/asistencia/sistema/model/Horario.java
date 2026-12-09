package com.asistencia.sistema.model;

import jakarta.persistence.Version;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalTime;

@Entity
@Table(
        name = "horarios",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_horario_nombre",
                        columnNames = "nombre"
                )
        }
)
public class Horario {

    @Version
    @Column(nullable = false)
    private Long version;

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_horario")
    private Long idHorario;

    @NotBlank(message = "El nombre del horario es obligatorio")
    @Size(
            max = 100,
            message = "El nombre no puede superar los 100 caracteres"
    )
    @Column(
            name = "nombre",
            nullable = false,
            unique = true,
            length = 100
    )
    private String nombre;

    @NotNull(message = "La hora de entrada es obligatoria")
    @Column(
            name = "hora_entrada",
            nullable = false
    )
    private LocalTime horaEntrada;

    @NotNull(message = "La hora de salida es obligatoria")
    @Column(
            name = "hora_salida",
            nullable = false
    )
    private LocalTime horaSalida;

    @NotNull(message = "La tolerancia es obligatoria")
    @Min(
            value = 0,
            message = "La tolerancia no puede ser negativa"
    )
    @Max(
            value = 120,
            message = "La tolerancia no puede superar los 120 minutos"
    )
    @Column(
            name = "tolerancia_minutos",
            nullable = false
    )
    private Integer toleranciaMinutos = 10;

    @NotNull(message = "El estado del horario es obligatorio")
    @Column(
            name = "activo",
            nullable = false
    )
    private Boolean activo = true;

    public Horario() {
    }

    @AssertTrue(
            message = "La hora de salida debe ser posterior a la hora de entrada"
    )
    public boolean isRangoHorarioValido() {

        if (horaEntrada == null || horaSalida == null) {
            return true;
        }

        return horaSalida.isAfter(horaEntrada);
    }

    public Long getIdHorario() {
        return idHorario;
    }

    public void setIdHorario(Long idHorario) {
        this.idHorario = idHorario;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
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

    public Integer getToleranciaMinutos() {
        return toleranciaMinutos;
    }

    public void setToleranciaMinutos(Integer toleranciaMinutos) {
        this.toleranciaMinutos = toleranciaMinutos;
    }

    public Boolean getActivo() {
        return activo;
    }

    public void setActivo(Boolean activo) {
        this.activo = activo;
    }
}