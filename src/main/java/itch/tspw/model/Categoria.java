package itch.tspw.model;

import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/*
 * Borrado lógico (estatus 1 = activo, 0 = inactivo):
 *  - @SQLDelete: al eliminar NO se borra el registro, solo se cambia su estatus a 0.
 *  - @SQLRestriction: todas las consultas traen solo los registros con estatus = 1.
 */
@SQLDelete(sql = "UPDATE categorias SET estatus = 0 WHERE id_categoria = ?")
@SQLRestriction("estatus = 1")
@Entity                       // Indica que esta clase es una tabla
@Table(name = "categorias")   // Nombre de la tabla en MySQL
public class Categoria {

    @Id                                                  // Llave primaria
    @GeneratedValue(strategy = GenerationType.IDENTITY)  // Autoincremento
    private Integer idCategoria;

    @Column(nullable = false, length = 100)
    private String nombre;               // Ej. Académico, Deportivo, Cultural

    @Column(length = 255)
    private String descripcion;

    @Column(length = 7)
    private String colorIdentificador = "#0d6efd"; // Color en hexadecimal, ej. #0d6efd

    // 1 = activo, 0 = inactivo (eliminado). Se maneja solo al eliminar o reactivar
    private Integer estatus = 1;

    // Getters y setters
    public Integer getIdCategoria() { return idCategoria; }
    public void setIdCategoria(Integer idCategoria) { this.idCategoria = idCategoria; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getColorIdentificador() { return colorIdentificador; }
    public void setColorIdentificador(String colorIdentificador) { this.colorIdentificador = colorIdentificador; }

    public Integer getEstatus() { return estatus; }
    public void setEstatus(Integer estatus) { this.estatus = estatus; }

    @Override
    public String toString() {
        return "Categoria [idCategoria=" + idCategoria + ", nombre=" + nombre + ", estatus=" + estatus + "]";
    }
}
