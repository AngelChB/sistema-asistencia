package com.asistencia.sistema.model;

import jakarta.persistence.Version;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Entity
@Table(name = "empleados")
public class Empleado {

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
    @Column(name = "id_empleado")
    private Long idEmpleado;

    @NotBlank(message = "El DNI es obligatorio")
    @Pattern(
            regexp = "\\d{8}",
            message = "El DNI debe contener exactamente 8 números"
    )
    @Column(
            name = "dni",
            nullable = false,
            unique = true,
            length = 8
    )
    private String dni;

    @NotBlank(message = "Los nombres son obligatorios")
    @Size(
            max = 100,
            message = "Los nombres no pueden superar los 100 caracteres"
    )
    @Column(
            name = "nombres",
            nullable = false,
            length = 100
    )
    private String nombres;

    @NotBlank(message = "Los apellidos son obligatorios")
    @Size(
            max = 100,
            message = "Los apellidos no pueden superar los 100 caracteres"
    )
    @Column(
            name = "apellidos",
            nullable = false,
            length = 100
    )
    private String apellidos;

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "Ingrese un correo válido")
    @Size(
            max = 150,
            message = "El correo no puede superar los 150 caracteres"
    )
    @Column(
            name = "correo",
            nullable = false,
            unique = true,
            length = 150
    )
    private String correo;

    @Size(
            max = 20,
            message = "El teléfono no puede superar los 20 caracteres"
    )
    @Column(
            name = "telefono",
            length = 20
    )
    private String telefono;

    @NotNull(message = "La fecha de ingreso es obligatoria")
    @PastOrPresent(
            message = "La fecha de ingreso no puede ser futura"
    )
    @Column(
            name = "fecha_ingreso",
            nullable = false
    )
    private LocalDate fechaIngreso;

    @NotNull(message = "El estado del empleado es obligatorio")
    @Column(
            name = "activo",
            nullable = false
    )
    private Boolean activo = true;

    @ManyToOne(optional = false)
    @JoinColumn(
            name = "id_area",
            nullable = false
    )
    private Area area;

    @ManyToOne(optional = false)
    @JoinColumn(
            name = "id_horario",
            nullable = false
    )
    private Horario horario;

    public Empleado() {
    }

    public Long getIdEmpleado() {
        return idEmpleado;
    }

    public void setIdEmpleado(Long idEmpleado) {
        this.idEmpleado = idEmpleado;
    }

    public String getDni() {
        return dni;
    }

    public void setDni(String dni) {
        this.dni = dni;
    }

    public String getNombres() {
        return nombres;
    }

    public void setNombres(String nombres) {
        this.nombres = nombres;
    }

    public String getApellidos() {
        return apellidos;
    }

    public void setApellidos(String apellidos) {
        this.apellidos = apellidos;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public LocalDate getFechaIngreso() {
        return fechaIngreso;
    }

    public void setFechaIngreso(LocalDate fechaIngreso) {
        this.fechaIngreso = fechaIngreso;
    }

    public Boolean getActivo() {
        return activo;
    }

    public void setActivo(Boolean activo) {
        this.activo = activo;
    }

    public Area getArea() {
        return area;
    }

    public void setArea(Area area) {
        this.area = area;
    }

    public Horario getHorario() {
        return horario;
    }

    public void setHorario(Horario horario) {
        this.horario = horario;
    }
}