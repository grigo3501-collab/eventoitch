package itch.tspw.model;

import java.time.LocalDateTime;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/*
 * Credenciales para iniciar sesión. Cada usuario tiene una autenticación.
 *  - username: con lo que entra (número de control, RFC o un nombre como "admin").
 *  - passwordHash: la contraseña ENCRIPTADA con BCrypt (nunca se guarda en texto plano).
 *  - rol: el tipo de usuario (ESTUDIANTE, DOCENTE, ...). Spring Security lo usa para los permisos.
 *  - ultimoAcceso: fecha y hora del último inicio de sesión.
 */
@Entity
@Table(name = "autenticaciones")
public class Autenticacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idAutenticacion;

    @OneToOne
    @JoinColumn(name = "usuarioId", unique = true, nullable = false)
    private Usuario usuario;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false, length = 100)
    private String passwordHash;

    @Column(nullable = false, length = 20)
    private String rol;

    private LocalDateTime ultimoAcceso;

    // Getters y setters
    public Integer getIdAutenticacion() { return idAutenticacion; }
    public void setIdAutenticacion(Integer idAutenticacion) { this.idAutenticacion = idAutenticacion; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getRol() { return rol; }
    public void setRol(String rol) { this.rol = rol; }
    public LocalDateTime getUltimoAcceso() { return ultimoAcceso; }
    public void setUltimoAcceso(LocalDateTime ultimoAcceso) { this.ultimoAcceso = ultimoAcceso; }

    @Override
    public String toString() {
        return "Autenticacion [idAutenticacion=" + idAutenticacion + ", username=" + username + ", rol=" + rol + "]";
    }
}
