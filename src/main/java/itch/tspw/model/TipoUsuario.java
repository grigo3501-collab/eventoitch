package itch.tspw.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/*
 * Tipo de usuario (rol): ESTUDIANTE, DOCENTE, ADMINISTRADOR, ORGANIZADOR o INVITADO.
 * Un tipo de usuario puede tener muchos usuarios, y cada usuario tiene un solo tipo.
 * Los 5 tipos se crean solos al arrancar la aplicación (ver security/DatosIniciales).
 */
@Entity
@Table(name = "tipos_usuario")
public class TipoUsuario {

    // Nombres de los tipos (se usan también como roles de Spring Security)
    public static final String ESTUDIANTE = "ESTUDIANTE";
    public static final String DOCENTE = "DOCENTE";
    public static final String ADMINISTRADOR = "ADMINISTRADOR";
    public static final String ORGANIZADOR = "ORGANIZADOR";
    public static final String INVITADO = "INVITADO";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idTipoUsuario;

    @Column(nullable = false, unique = true, length = 20)
    private String nombre;          // Ej. ESTUDIANTE

    @Column(length = 200)
    private String descripcion;     // Qué puede hacer ese tipo de usuario

    public TipoUsuario() { }

    public TipoUsuario(String nombre, String descripcion) {
        this.nombre = nombre;
        this.descripcion = descripcion;
    }

    // Getters y setters
    public Integer getIdTipoUsuario() { return idTipoUsuario; }
    public void setIdTipoUsuario(Integer idTipoUsuario) { this.idTipoUsuario = idTipoUsuario; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    @Override
    public String toString() {
        return "TipoUsuario [idTipoUsuario=" + idTipoUsuario + ", nombre=" + nombre + "]";
    }
}
