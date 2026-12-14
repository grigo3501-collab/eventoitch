package itch.tspw.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/*
 * Persona que usa el sistema: estudiante, docente, invitado, organizador o administrador.
 * Es quien se inscribe a los eventos, a quien se le registra la asistencia,
 * a quien le llegan las notificaciones y quien recibe la constancia.
 *  - Estudiante: se identifica con su número de control.
 *  - Invitado y docente: se identifican con su RFC.
 * estado: 1 = ACTIVO (puede iniciar sesión), 0 = INACTIVO (no puede entrar).
 */
@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idUsuario;

    @Column(nullable = false, length = 80)
    private String nombre;

    @Column(nullable = false, length = 100)
    private String apellidos;

    @Column(unique = true, length = 20)
    private String numeroControl;       // Ej. 21520123 (estudiantes)

    @Column(unique = true, length = 13)
    private String rfc;                 // Ej. GOLJ800101AB1 (invitados y docentes)

    @Column(length = 100)
    private String carrera;             // Ej. Ingeniería en Sistemas (aparece en la constancia)

    @Column(length = 150)
    private String email;               // Para las notificaciones por EMAIL

    @Column(length = 15)
    private String telefono;

    private String fotografia = "no-image.png";  // Nombre del archivo de la foto

    // Muchos usuarios tienen un mismo tipo de usuario
    @ManyToOne
    @JoinColumn(name = "idTipoUsuario")
    private TipoUsuario tipoUsuario;

    // 1 = ACTIVO, 0 = INACTIVO
    private Integer estado = 1;

    // ----- Métodos de ayuda para las vistas -----

    // Ej. "María Fernanda Ramírez Núñez"
    public String getNombreCompleto() {
        return (nombre == null ? "" : nombre) + (apellidos == null || apellidos.isBlank() ? "" : " " + apellidos);
    }

    // Número de control o RFC (el que tenga)
    public String getIdentificador() {
        if (numeroControl != null && !numeroControl.isBlank()) return numeroControl;
        return rfc != null ? rfc : "";
    }

    // Nombre del tipo, ej. "ESTUDIANTE" (o "" si no tiene)
    public String getRol() {
        return tipoUsuario != null ? tipoUsuario.getNombre() : "";
    }

    public boolean esDeTipo(String tipo) { return tipo.equals(getRol()); }

    // Getters y setters
    public Integer getIdUsuario() { return idUsuario; }
    public void setIdUsuario(Integer idUsuario) { this.idUsuario = idUsuario; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getApellidos() { return apellidos; }
    public void setApellidos(String apellidos) { this.apellidos = apellidos; }
    public String getNumeroControl() { return numeroControl; }
    public void setNumeroControl(String numeroControl) { this.numeroControl = numeroControl; }
    public String getRfc() { return rfc; }
    public void setRfc(String rfc) { this.rfc = rfc; }
    public String getCarrera() { return carrera; }
    public void setCarrera(String carrera) { this.carrera = carrera; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getFotografia() { return fotografia; }
    public void setFotografia(String fotografia) { this.fotografia = fotografia; }
    public TipoUsuario getTipoUsuario() { return tipoUsuario; }
    public void setTipoUsuario(TipoUsuario tipoUsuario) { this.tipoUsuario = tipoUsuario; }
    public Integer getEstado() { return estado; }
    public void setEstado(Integer estado) { this.estado = estado; }

    @Override
    public String toString() {
        return "Usuario [idUsuario=" + idUsuario + ", nombre=" + getNombreCompleto() + ", rol=" + getRol() + "]";
    }
}
