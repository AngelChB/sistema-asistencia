package com.asistencia.sistema.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Entity
@Table(
        name = "usuarios",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_usuario_nombre",
                        columnNames = "nombre_usuario"
                )
        }
)
public class Usuario {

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
    @Column(name = "id_usuario")
    private Long idUsuario;

    @NotBlank(message = "El nombre de usuario es obligatorio")
    @Size(
            max = 50,
            message = "El nombre de usuario no puede superar 50 caracteres"
    )
    @Column(
            name = "nombre_usuario",
            nullable = false,
            unique = true,
            length = 50
    )
    private String nombreUsuario;

    @NotBlank(message = "La contraseña es obligatoria")
    @Column(
            name = "contrasena",
            nullable = false,
            length = 255
    )
    private String contrasena;

    @NotBlank(message = "El rol es obligatorio")
    @Column(
            name = "rol",
            nullable = false,
            length = 30
    )
    private String rol = "ADMIN";

    @Column(
            name = "activo",
            nullable = false
    )
    private Boolean activo = true;

    @Transient
    public boolean isAdministrador() {
        return rol != null && (rol.trim().equalsIgnoreCase("ADMIN") || rol.trim().equalsIgnoreCase("ROLE_ADMIN"));
    }

    public Usuario() {
    }

    public Long getIdUsuario() {
        return idUsuario;
    }

    public void setIdUsuario(Long idUsuario) {
        this.idUsuario = idUsuario;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public void setNombreUsuario(String nombreUsuario) {
        this.nombreUsuario = nombreUsuario;
    }

    public String getContrasena() {
        return contrasena;
    }

    public void setContrasena(String contrasena) {
        this.contrasena = contrasena;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    public Boolean getActivo() {
        return activo;
    }

    public void setActivo(Boolean activo) {
        this.activo = activo;
    }
}